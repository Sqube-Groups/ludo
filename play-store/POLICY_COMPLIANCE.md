# Ludo: Google Play policies

Checked on 26 December 2026 against Google's pages. PASS is our own reading. Only Google's review can approve the app.

| Policy | Status | Notes |
|---|---|---|
| Target API | PASS | [Target API level](https://support.google.com/googleplay/android-developer/answer/11926878) |
| Payments | PASS | Only Google Play Billing. No other payment links. Called optional support, not a donation. [Payments policy](https://support.google.com/googleplay/android-developer/answer/9858738) |
| Privacy policy | PENDING | In the app and ready for https://sqube.in/privacy/ludo/ |
| User data | PASS | matches DATA_SAFETY_DECLARATION.md |
| Ads | NOT APPLICABLE | none |
| Accounts and account deletion | NOT APPLICABLE | no accounts |
| Families | NOT APPLICABLE | if you choose ages 13 and over |
| Intellectual property | PASS | own icons and sounds; open fonts and libraries with their licences |
| Health, finance, news, government, AI content | NOT APPLICABLE | none |
| Gambling | NOT APPLICABLE | no stakes or prizes |

## Risks

| Risk | What can happen | What to do |
|---|---|---|
| Low | Dice games can be mistaken for gambling. | There are no stakes, prizes or paid chances. The listing says so. |
| Low | A board game can appeal to children, which would bring in the Families policy. | Choose ages 13 and over, and do not use childish pictures in the listing. |
| Low | The game used to have no internet permission. Google Billing now adds it. | Said in the privacy policy. Without the support page, it could be removed again. |
| Medium | Selling anything, also the support payments, makes Google show your full address on Google Play. | Decide before you create the payments profile. You can publish without the four products; the support page then says it is not available. |
| Low | Google now asks for verified developers and registered app IDs also for apps shared outside Google Play. It began in four countries on 30 September 2026 and becomes worldwide during 2027. | After your identity check, register the app ID and the signing key you use for APKs on GitHub, when Play Console offers it. |

## Rules that changed or will change

- 31 August 2026: new apps must target API 36. [Target API level](https://support.google.com/googleplay/android-developer/answer/11926878)
- 1 February 2027: updates without 16 KB page support are blocked. [16 KB page sizes](https://developer.android.com/guide/practices/page-sizes)
- 15 February 2027: memory limits, and code shrinking for large apps. [Quality requirements from 15 February 2027](https://support.google.com/googleplay/android-developer/answer/19029379)
- 31 August 2028: Billing Library 9 must be replaced by then. [Billing Library versions](https://developer.android.com/google/play/billing/deprecation-faq)
