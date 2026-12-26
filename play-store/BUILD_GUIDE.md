# Ludo: building

Needs JDK 17, Python 3, the Android SDK (platform 36, build tools 36.0.0) and [bundletool](https://github.com/google/bundletool/releases) saved as `~/.android/bundletool.jar`.

```
python3 release.py
```

This runs the unit tests and lint, builds the signed bundle and APK, checks them and puts them in `play-store/artifacts`. It checks the ID, version, target, signature, 64-bit code, 16 KB pages, the bundle, and known security holes in libraries. It uploads nothing.

`python3 release.py --check` checks the files that are already there.

## Next version

1. In `build.gradle`, raise `versionCode` by one every time you upload, and change `versionName`.
2. Update RELEASE_NOTES.md.
3. Run `python3 release.py`.
4. Upload `play-store/artifacts/release.aab` in Play Console.

## Test copy

`./gradlew assembleDebug` builds `com.sqube.ludo.dev`, which installs next to the real app.
