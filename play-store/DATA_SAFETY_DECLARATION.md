# Ludo: Data safety answers

For **App content > Data safety**. Rules: [Data safety form](https://support.google.com/googleplay/android-developer/answer/10787469).

| Data | Leaves the phone? | Evidence |
|---|---|---|
| Any personal data | No | Names, settings and the saved game stay on the phone (`Store.java`) |
| Purchase history | No | Google Play handles it. The app keeps a fingerprint on the phone only. |

## Answers

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | No, except if Google's own guidance for the Billing Library says otherwise. See below. |
| Is all data encrypted in transit? | Yes, HTTPS only |

## Google's Billing Library

It contains Google's own logging parts (`com.google.android.datatransport`), which can send technical information to Google. Before you send the form, look up `com.android.billingclient:billing` in the [Google Play SDK Index](https://play.google.com/sdks) and add what Google lists there, for example diagnostics. I could not confirm that list.

Everything else in the app was checked in the source: no analytics, no ads, no advertising ID, no contacts, files, camera or microphone.
