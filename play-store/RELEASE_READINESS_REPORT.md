# Ludo 1.5: release readiness

26 December 2026. **The app file is ready for internal testing. It is not ready for production.**

9 of 16 requirements that apply are done (56%). The rest need your Play Console account, your website or real testers.

| Requirement | Status | Evidence or next step |
|---|---|---|
| Target API 36 | PASS | release.py |
| 64-bit code | NOT APPLICABLE | no native code |
| 16 KB pages | PASS | release.py and the emulator |
| Signed app bundle | PASS | artifacts/release.aab |
| Edge to edge and Back on Android 16 | PASS | TEST_REPORT.md |
| Known security holes in libraries | PASS | osv.dev, by release.py |
| Billing Library 8 or newer | PASS | 9.2.1 |
| Payment handling | PASS | 16 unit tests |
| Payments with Google Play | PENDING | needs the products in Play Console |
| Privacy policy text | PASS | legal/ |
| Privacy policy online | PENDING | https://sqube.in/privacy/ludo/ |
| Working support email | PENDING | hello@sqube.in is on the Sqube website, but the domain had no mail server on 26 December 2026. Set up mail and send a test message first, or use another address. |
| Store texts and graphics | PASS | STORE_LISTING.md, assets/ |
| Play licence key in the app | PENDING | SUPPORT_PAYMENTS.md, step 4 |
| Console forms | PENDING | PLAY_CONSOLE_DECLARATIONS.md |
| Closed test, 12 people for 14 days | PENDING | CLOSED_TESTING_PLAN.md |
| Memory limits from 15 February 2027 | PENDING | measured by Google on real users' phones; own figures in TEST_REPORT.md |
| 25% code shrinking from 15 February 2027 | NOT APPLICABLE | applies above 50 MB of code; this app has 0.5 MB |

## What you need to do, in order

1. Finish identity verification in Play Console.
2. Put the website with the privacy pages online, so that https://sqube.in/privacy/ludo/ opens without a login.
3. Make a support email address that works.
4. Create the app in Play Console (name, free, app or game). Upload `artifacts/release.aab` to **Internal testing**.
5. Set up payments and the four products (SUPPORT_PAYMENTS.md), then build again with the licence key.
6. Fill in the forms (PLAY_CONSOLE_DECLARATIONS.md) and the listing (STORE_LISTING.md).
7. Run the closed test: at least 12 people for 14 days in a row.
8. Apply for production access (PRODUCTION_ACCESS_GUIDE.md).

## Main risks

- **Medium:** Selling anything, also the support payments, makes Google show your full address on Google Play. Decide before you create the payments profile. You can publish without the four products; the support page then says it is not available.

## Files

- `artifacts/release.aab`: upload this to Google Play
- `artifacts/release.apk`: install it directly for testing
- `artifacts/mapping.txt`: keep it; it makes crash reports readable (the bundle already contains it)
- `artifacts/checksums.sha256`

The app files stay on your computer. Git ignores them.

## Please confirm

- The app ID `com.sqube.ludo`. It can never change after the first upload.
- The support email address.
- Ages 13 and over as the audience.
- All countries, or only some.

## How long it takes

| Step | Time |
|---|---|
| Identity check, website, email | depends on Google and your host |
| Internal testing | can start the day the app is created |
| Forms, listing | about a day of your time |
| Closed test | at least 14 days with 12 people |
| Production access review | Google decides; plan for a week or more |
