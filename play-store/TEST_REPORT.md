# Ludo 1.5.1: test report

26 December 2026. Only what was really run is marked PASS or FAIL.

| Test | Result | Notes |
|---|---|---|
| Unit tests | PASS | rules, computer players and saved game |
| Lint (code check) | PASS | release.py |
| Release bundle and APK build, signature, 16 KB alignment | PASS | release.py |
| Release APK opens and closes with Back | PASS | Android 16 emulator, 16 KB pages |
| Settings and privacy policy | PASS | Android 16 emulator, 16 KB pages |
| Play against the computer | PASS | part of a four-player game |
| Game continues after the app is stopped | PASS | "Continue game" is offered |
| 150% text | PASS | home and settings |
| Sideways phone | PASS | the game stays upright |
| Complete game by hand | NOT RUN | whole games are played in the unit tests |
| Real phone | NOT RUN | this version was not installed on a phone |
| Tablets, foldables, small phones | NOT RUN |  |
| Android 8 to 15 | NOT RUN | only Android 16 was used |
| Update from the older GitHub version | NOT APPLICABLE | the app ID and key are new, so both can be installed |

## Memory

24 MB (total PSS) on the home page, measured once with `dumpsys meminfo` on the emulator. Google measures its own figures on real phones, so treat this as a rough guide.

## Payments

Payments are left out of this version. The payment code is kept for later. With payments turned on, its 16 unit tests passed on 26 December 2026. No real payment was made.

## Still to do by people

- Play a full game against the computer at each level
- Play with 2, 3 and 4 people on one phone
- Leave in the middle, close the app and continue
- Press Back on every page
- Change every setting
- Take a phone call during a game
- Play in airplane mode
- Try a very small and a very large phone

## Version 1.5.1

Only the credits line on the home screen changed. Unit tests, lint and the release checks were run again and passed. Updated from 1.5 to 1.5.1 on a Samsung phone and on the emulator, and the home screen opened without errors.
