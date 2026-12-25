"""Test, build and sign the game without Gradle. Needs JDK 17+, Python 3 and Android SDK 35."""
import os
import secrets
import subprocess
import tempfile
import zipfile
from pathlib import Path

root = Path(__file__).resolve().parent
sdk = Path(os.environ.get("ANDROID_HOME", Path.home() / "Android/Sdk"))
android = sdk / "platforms/android-35/android.jar"
tools = sdk / "build-tools/35.0.0"
keys = Path.home() / ".android/ludo-signing"
apk = root / "Ludo.apk"
sources = sorted((root / "src").rglob("*.java"))


def run(*command):
    subprocess.run([str(c) for c in command], check=True)


# The signing key stays outside the project. Keep it: updates must use the same key.
key, password = keys / "ludo.p12", keys / "password"
if not key.exists():
    old = os.umask(0o077)
    try:
        keys.mkdir(parents=True, exist_ok=True)
        password.write_text(secrets.token_urlsafe(32))
        run("keytool", "-genkeypair", "-alias", "ludo", "-keystore", key, "-storetype", "PKCS12",
            "-storepass:file", password, "-keyalg", "RSA", "-keysize", "3072", "-validity", "10950", "-dname", "CN=Ludo")
    finally:
        os.umask(old)

with tempfile.TemporaryDirectory() as folder:
    tmp = Path(folder)
    rules = [s for s in sources if s.name in ("Engine.java", "Bot.java")]
    run("javac", "-d", tmp / "test", *rules, root / "test/EngineTest.java")
    run("java", "-cp", tmp / "test", "app.ludo.offline.EngineTest")

    run("javac", "-proc:none", "-encoding", "UTF-8", "--release", "17", "-Xlint:all,-options,-serial,-deprecation",
        "-cp", android, "-d", tmp / "classes", *sources)
    run("java", "-cp", tools / "lib/d8.jar", "com.android.tools.r8.D8", "--release", "--min-api", "26",
        "--lib", android, "--output", tmp, *sorted((tmp / "classes").rglob("*.class")))
    run(tools / "aapt2", "compile", "--dir", root / "res", "-o", tmp / "res.zip")
    run(tools / "aapt2", "link", "-I", android, "--manifest", root / "AndroidManifest.xml", "-A", root / "assets",
        "-0", "wav", "-0", "ttf", "-o", tmp / "raw.apk", tmp / "res.zip")
    with zipfile.ZipFile(tmp / "raw.apk", "a", zipfile.ZIP_DEFLATED) as z:
        z.write(tmp / "classes.dex", "classes.dex")
    run(tools / "zipalign", "-f", "4", tmp / "raw.apk", tmp / "aligned.apk")
    signer = ("java", "-jar", tools / "lib/apksigner.jar")
    run(*signer, "sign", "--ks", key, "--ks-pass", f"file:{password}", "--v4-signing-enabled", "false",
        "--out", apk, tmp / "aligned.apk")
    run(*signer, "verify", apk)
print(apk, apk.stat().st_size // 1024, "KB")
