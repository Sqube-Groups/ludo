#!/usr/bin/env python3
"""Test, build, sign and check a release, and collect the files in play-store/artifacts. It never uploads anything.

    python3 release.py            everything
    python3 release.py --check    only check the files already built

Needs JDK 17, the Android SDK (platform 36, build tools 36.0.0) and bundletool.jar (set BUNDLETOOL to its path).
The signing files are described in play-store/SIGNING_GUIDE.md.
"""
import hashlib
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
GRADLE = ROOT / "android" if (ROOT / "android").is_dir() else ROOT
APP = GRADLE / "app" if (GRADLE / "app").is_dir() else GRADLE
OUT = ROOT / "play-store/artifacts"
SDK = Path(os.environ.get("ANDROID_HOME", Path.home() / "Android/Sdk"))
TOOLS = SDK / "build-tools/36.0.0"
BUNDLETOOL = Path(os.environ.get("BUNDLETOOL", Path.home() / ".android/bundletool.jar"))
TARGET = 36  # Google Play asks for this from 31 August 2026
problems = []


def out(*command):
    return subprocess.run([str(c) for c in command], check=True, capture_output=True, text=True).stdout


def check(ok, what):
    print(("  ok    " if ok else "  FAIL  ") + what)
    if not ok:
        problems.append(what)


def setting(name):
    return re.search(rf"\b{name} ['\"]?([\w.]+)", (APP / "build.gradle").read_text())[1]


def build():
    subprocess.run([GRADLE / "gradlew", "testReleaseUnitTest", "lintRelease", "bundleRelease", "assembleRelease",
                    "--console=plain", "-q"], cwd=GRADLE, check=True)
    OUT.mkdir(parents=True, exist_ok=True)
    made = APP / "build/outputs"
    apk = next((made / "apk/release").glob("*.apk"))
    if "unsigned" in apk.name:
        sys.exit("No signing key found, so nothing was collected. See play-store/SIGNING_GUIDE.md.")
    shutil.copy(next((made / "bundle/release").glob("*.aab")), OUT / "release.aab")
    shutil.copy(apk, OUT / "release.apk")
    shutil.copy(made / "mapping/release/mapping.txt", OUT / "mapping.txt")
    symbols = made / "native-debug-symbols/release/native-debug-symbols.zip"
    if symbols.exists():
        shutil.copy(symbols, OUT / "native-symbols.zip")


def page_size(data):
    """Smallest alignment of the parts of a native library that are loaded into memory."""
    big = data[4] == 2
    start, size, count = (struct.unpack_from("<Q", data, 32)[0], *struct.unpack_from("<HH", data, 54)) if big else \
        (struct.unpack_from("<I", data, 28)[0], *struct.unpack_from("<HH", data, 42))
    found = []
    for i in range(count):
        at = start + i * size
        if struct.unpack_from("<I", data, at)[0] == 1:
            found.append(struct.unpack_from("<Q", data, at + 48)[0] if big else struct.unpack_from("<I", data, at + 28)[0])
    return min(found)


def verify():
    apk, aab = OUT / "release.apk", OUT / "release.aab"
    app, code, name = setting("applicationId"), setting("versionCode"), setting("versionName")
    print(f"{app} {name} ({code})")
    badge = out(TOOLS / "aapt2", "dump", "badging", apk)
    check(f"package: name='{app}' versionCode='{code}' versionName='{name}'" in badge, "APK has the right ID and version")
    check(f"targetSdkVersion:'{TARGET}'" in badge, f"APK targets Android API {TARGET}")
    check("application-debuggable" not in badge, "APK can't be debugged")
    signer = out(TOOLS / "apksigner", "verify", "--print-certs", "-v", apk)
    check("CN=Android Debug" not in signer and "v2 scheme (APK Signature Scheme v2): true" in signer, "APK is signed with a real key")
    print("        certificate SHA-256", re.search(r"certificate SHA-256 digest: (\w+)", signer)[1])
    pays = (Path(os.environ.get(re.search(r"getenv\('(\w+)'\)", (APP / "build.gradle").read_text())[1], Path.home() / ".android" / (re.search(r"\.android/([\w-]+)", (APP / "build.gradle").read_text())[1]))) / "play-key.txt").exists()
    check(("com.android.vending.BILLING" in badge) == pays, "payments are " + ("on" if pays else "off: no payment permission"))
    print("        permissions", ", ".join(sorted(p.split(".")[-1] for p in re.findall(r"uses-permission: name='([^']+)'", badge))))
    check(subprocess.run([TOOLS / "zipalign", "-c", "-P", "16", "4", apk], capture_output=True).returncode == 0, "APK is aligned for 16 KB pages")
    with zipfile.ZipFile(apk) as z:
        check(z.testzip() is None, "APK is not damaged")
        libs = [n for n in z.namelist() if n.endswith(".so")]
        kinds = sorted({n.split("/")[1] for n in libs})
        check(not libs or "arm64-v8a" in kinds, "64-bit: " + (", ".join(kinds) if libs else "no native code, runs everywhere"))
        for n in libs:
            if "64" in n.split("/")[1]:
                check(page_size(z.read(n)) >= 16384, f"{n} works with 16 KB pages")
        dex = sum(i.file_size for i in z.infolist() if i.filename.endswith(".dex"))
        print(f"        code {dex / 1e6:.1f} MB, APK {apk.stat().st_size / 1e6:.1f} MB, bundle {aab.stat().st_size / 1e6:.1f} MB")

    if not BUNDLETOOL.exists():
        check(False, f"bundletool.jar is missing at {BUNDLETOOL}, so the bundle was not checked")
    else:
        tool = ("java", "-jar", BUNDLETOOL)
        out(*tool, "validate", "--bundle", aab)
        dump = out(*tool, "dump", "manifest", "--bundle", aab)
        check(f'package="{app}"' in dump and f'versionCode="{code}"' in dump and f'targetSdkVersion="{TARGET}"' in dump,
              "bundle is valid, with the right ID, version and target")
        signed = subprocess.run(["jarsigner", "-verify", str(aab)], capture_output=True, text=True).stdout
        check("jar verified" in signed, "bundle is signed")
        with tempfile.TemporaryDirectory() as tmp:
            out(*tool, "build-apks", "--bundle", aab, "--output", Path(tmp) / "a.apks")  # as Google Play will do
            sizes = out(*tool, "get-size", "total", "--apks", Path(tmp) / "a.apks").split()[-1].split(",")
            print(f"        download from Google Play about {int(sizes[1]) / 1e6:.1f} MB")

    known_holes()
    lines = [f"{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}" for p in (aab, apk)]
    (OUT / "checksums.sha256").write_text("\n".join(lines) + "\n")


def known_holes():
    """Asks osv.dev whether a library in the app has a published security hole. Only library names are sent."""
    listed = out(GRADLE / "gradlew", "-p", GRADLE, *([] if APP == GRADLE else [":app:dependencies"]), *(["dependencies"] if APP == GRADLE else []),
                 "--configuration", "releaseRuntimeClasspath", "--console=plain", "-q")
    libs = set()
    for group, lib, asked, got in re.findall(r"--- ([\w.-]+):([\w.-]+):?([\w.-]*)(?: -> (?:[\w.-]+:[\w.-]+:)?([\w.-]+))?", listed):
        libs.add((f"{group}:{lib}", got or asked))
    libs = sorted(l for l in libs if l[1])
    if not libs:
        check(True, "no libraries from others")
        return
    query = {"queries": [{"package": {"ecosystem": "Maven", "name": n}, "version": v} for n, v in libs]}
    try:
        ask = urllib.request.Request("https://api.osv.dev/v1/querybatch", json.dumps(query).encode(), {"Content-Type": "application/json"})
        answers = json.load(urllib.request.urlopen(ask, timeout=30))["results"]
    except OSError as e:
        print("  skip  known security holes: osv.dev can't be reached,", e)
        return
    bad = [f"{n} {v}: " + ", ".join(x["id"] for x in a["vulns"]) for (n, v), a in zip(libs, answers) if a.get("vulns")]
    check(not bad, f"no known security holes in {len(libs)} libraries" if not bad else "; ".join(bad))


if "--check" not in sys.argv:
    build()
verify()
sys.exit(f"{len(problems)} problem(s)" if problems else 0)
