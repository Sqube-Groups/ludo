# Ludo: security audit

26 December 2026. Source and release build checked against the OWASP MASVS areas that apply. This was a review by an AI assistant, not an independent penetration test.

| Area | Result | Notes |
|---|---|---|
| Parts open to other apps | PASS | MainActivity only (launcher). |
| Input from other apps | NOT APPLICABLE | The game accepts none. |
| Web pages inside the app | NOT APPLICABLE | none |
| Network | PASS | The game has no internet permission. |
| Storage | PASS | App-private settings, player names and the saved game. Excluded from backup. |
| Secrets in the code | PASS | None found. |
| Signing files | PASS | Outside the project. Git ignores key files. |
| Logs | PASS | The game writes none. |
| Debugging | PASS | off in the release |
| Pending intents | NOT APPLICABLE | none |
| Library holes | PASS | no libraries from others |
| Payments | NOT APPLICABLE | left out of this version |

## Remaining risks

| Risk | Severity | Note |
|---|---|---|
| Someone changes the game on their own phone | Low | harmless; there is nothing to win or buy |
