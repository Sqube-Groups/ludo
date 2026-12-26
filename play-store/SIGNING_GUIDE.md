# Ludo: signing

The signing files are on your computer, outside the project:

    ~/.android/ludo-signing/ludo.p12     the key
    ~/.android/ludo-signing/password      its password
    ~/.android/ludo-signing/play-key.txt  Google's public licence key, added later

- Certificate SHA-256: `b424aab8f2b1db42e92007256f2db61732380b5290328bec52f4d4c7cab98b6c`
- Never send these files to anyone, and never put them in Git.
- Copy the folder to a second safe place, such as an encrypted USB drive.

## How Google signs the app

Google Play App Signing is used for every new app. You sign the bundle with the key above (the **upload key**). Google checks it, then signs what people download with its own **app signing key**.

If you lose the upload key, you can ask for a new one under **Test and release > App integrity**. The app signing key stays with Google.

The app from Google Play and an APK you share yourself will then have different signatures. One can't update the other. If you want both to match, choose **Use a different key** when you create the first release and give Google this key. That choice can't be changed later.

## Build on another computer or on GitHub

Set `LUDO_KEYS` to a folder with the same files. On GitHub, keep the files as encrypted secrets and write them to a temporary folder during the build. Without the files, Gradle makes an unsigned release and `release.py` stops.
