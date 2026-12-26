# Ludo 1.5: test report

26 December 2026. Only what was really run is marked PASS or FAIL.

| Test | Result | Notes |
|---|---|---|
| Unit tests | PASS | rules, computer players, saved game and Support tests |
| Lint (code check) | PASS | release.py |
| Release bundle and APK build, signature, 16 KB alignment | PASS | release.py |
| Release APK opens and closes with Back | PASS | Android 16 emulator, 16 KB pages |
| Settings, privacy policy, Support page | PASS | Android 16 emulator, 16 KB pages |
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

| Case | Result | How |
|---|---|---|
| Successful payment | PASS | unit test with a pretend Google Play |
| Cancelled | PASS | unit test with a pretend Google Play |
| Waiting for the bank, then approved | PASS | unit test with a pretend Google Play |
| Waiting, then declined | PASS | unit test with a pretend Google Play |
| Failed | PASS | unit test with a pretend Google Play |
| Same amount paid again | PASS | unit test with a pretend Google Play |
| Network lost while finishing | PASS | unit test with a pretend Google Play |
| App closed during payment | PASS | unit test with a pretend Google Play |
| Same payment reported twice | PASS | unit test with a pretend Google Play |
| Refunded before it was finished | PASS | unit test with a pretend Google Play |
| Fake or foreign payment | PASS | unit test with a pretend Google Play |
| Google Play missing, or no products | PASS | unit test with a pretend Google Play |
| Support page without products | PASS | emulator |
| Real test purchases of all four amounts | PENDING | needs products and a licence tester |
| Refund after the payment was finished | PENDING | the badge stays, see SECURITY_AUDIT.md |

## Still to do by people

- Play a full game against the computer at each level
- Play with 2, 3 and 4 people on one phone
- Leave in the middle, close the app and continue
- Press Back on every page
- Change every setting
- Take a phone call during a game
- Play in airplane mode
- Try a very small and a very large phone
