# Ludo

An offline Ludo game for Android 8.0 and newer. It has no ads, accounts, purchases or tracking, and uses no third-party code.

- **Play vs computer:** 1 to 3 computer players at Easy, Normal or Hard.
- **Play with friends:** 2 to 4 people sharing one phone.
- The game saves after every roll and move, so it can be continued later.

## Privacy and security

- The app requests no Android permissions. Without the internet permission, Android blocks it from using the network.
- Settings, names and the saved game stay in the app's private storage and are excluded from backups.
- A saved game is checked in full when loaded. A damaged or edited save is ignored.
- Dice use `SecureRandom`. The same roll code serves people and the computer, and each roll is saved before it is shown, so closing the app cannot undo it.

## Install

```sh
adb install -r Ludo.apk
```

## Build

You need JDK 17 or newer, Python 3 and Android SDK 35 (`platforms/android-35` and `build-tools/35.0.0`) in `~/Android/Sdk` or `$ANDROID_HOME`.

```sh
python3 build.py
```

This runs the rules tests, then writes a signed `Ludo.apk`. The signing key is created once in `~/.android/ludo-signing`. Back it up: Android only accepts updates signed with the same key.

## Code

| File | Purpose |
| --- | --- |
| `Engine.java` | Rules, game state and save format |
| `Bot.java` | Computer players |
| `GameScreen.java` | Turn loop and table layout |
| `BoardView.java`, `DiceView.java`, `SeatView.java` | Board, dice and player corners: drawing, animation and touch |
| `Backdrop.java`, `ConfettiView.java` | Background and winner effects |
| `MainActivity.java` | Home, setup, results, settings and rules |
| `make_sounds.py` | Generates the sound effects |

The font is Baloo 2, under the SIL Open Font License (`assets/baloo2-OFL.txt`).
