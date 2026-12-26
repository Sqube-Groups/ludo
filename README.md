# Ludo

An offline Ludo game for Android 8.0 and newer. It has no ads, accounts or tracking. Optional support payments go through Google Play. They unlock nothing except a small star on the home page.

- **Play vs computer:** 1 to 3 computer players at Easy, Normal or Hard.
- **Play with friends:** 2 to 4 people sharing one phone.
- The game saves after every roll and move, so it can be continued later.

## Privacy and security

- The game never asks for a permission and works offline. Google's payment library adds the billing and internet permissions; the app contacts Google Play only for the support page and to finish a support payment.
- Settings, names and the saved game stay in the app's private storage and are excluded from backups.
- A saved game is checked in full when loaded. A damaged or edited save is ignored.
- Dice use `SecureRandom`. The same roll code serves people and the computer, and each roll is saved before it is shown, so closing the app cannot undo it.

## Install

Download the APK from [Releases](https://github.com/Sqube-Groups/ludo/releases/latest), open it on an Android 8.0 or newer phone, and allow installing from that source when asked.

Or, after building it yourself:

```sh
adb install -r play-store/artifacts/release.apk
```

## Build

You need JDK 17, Python 3 and Android SDK 36 (`platforms/android-36` and `build-tools/36.0.0`).

```sh
./gradlew assembleDebug
```

`python3 release.py` runs the tests and checks, then writes the signed bundle for Google Play and an APK to `play-store/artifacts`. It never uploads anything.

The signing key and its password stay outside the project, in `~/.android/ludo-signing`. Back them up and never share them: updates need the same key.

## Code

| File | Purpose |
| --- | --- |
| `Engine.java` | Rules, game state and save format |
| `Bot.java` | Computer players |
| `GameScreen.java` | Turn loop and table layout |
| `BoardView.java`, `DiceView.java`, `SeatView.java` | Board, dice and player corners: drawing, animation and touch |
| `Backdrop.java`, `ConfettiView.java` | Background and winner effects |
| `MainActivity.java` | Home, setup, results, settings and rules |
| `Support.java`, `SupportScreen.java` | Optional support payment through Google Play |
| `make_sounds.py` | Generates the sound effects |

The font is Baloo 2, under the SIL Open Font License (`assets/baloo2-OFL.txt`).

## Credits

Developed by [Sqube Groups](https://github.com/Sqube-Groups).

Contributor: Shreenidhi H D ([@ShreenidhiHD](https://github.com/ShreenidhiHD))
