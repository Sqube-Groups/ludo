# Ludo: optional support payments

All features are free for everyone. A payment only adds a small badge. Payments go through Google Play only.

| Product ID | Name | Suggested price |
|---|---|---|
| support_small | Small | ₹49 |
| support_medium | Medium | ₹99 |
| support_large | Big | ₹249 |
| support_max | Very big | ₹499 |

**Payments are off in this version.** The app has no payment library, no payment permission and no support page. Everything below is for later.

The app shows the prices that Google Play sends, in each person's currency. No price is written in the app.

## Set it up in Play Console

1. **Payments profile:** Settings > Payments profile. Add your legal name, address, bank account and tax details. Only you can do this. **Google then shows your full address on Google Play.** Without payments it shows only your legal name, country and developer email. [Google's page](https://support.google.com/googleplay/android-developer/answer/13628312)
2. **Turn it on:** in Monetize with Play > Monetization setup > Licensing, copy the long Base64 text into `~/.android/ludo-signing/play-key.txt`. Raise `versionCode`, run `python3 release.py`, and upload the new bundle to Internal testing. This adds the payment library, permission and support page by itself.
3. **Products:** Monetize with Play > Products > One-time products. Create the four IDs exactly as above. Set the price in India, let Google work out other countries, then look them over. Activate each one.
   - Name: "Small support", "Medium support", "Big support", "Very big support"
   - Description: "Optional one-time support for Sqube. Adds a small badge. All features stay free."
4. **Licence testers:** Settings > License testing. Add your testers' Gmail addresses. They see test cards and pay nothing.

5. **Change the texts first**, or the app breaks Google's rules:
   - Privacy policy (app, website, `legal/`): payments go through Google Play; Google handles card and bank details; its payment software may send Google technical information; the app keeps a short code for each payment on the phone. Also say that the game now has internet access, only for payments.
   - Content rating: digital purchases, yes. Data safety: check `com.android.billingclient:billing` in the [Google Play SDK Index](https://play.google.com/sdks).
   - Listing: mention the optional payment. Remove "asks for no permissions".

## Test before release

Run the payment tests with `./gradlew testReleaseUnitTest -Ppayments`. Then, with a licence tester, on a build installed from Google Play:

- [ ] All four amounts, with prices in rupees
- [ ] "Test card, always approves": thanks message, badge
- [ ] The same amount a second time
- [ ] "Test card, always declines": message, no badge
- [ ] "Slow test card, approves after a few minutes": waiting message; close the app; the badge appears after opening it again
- [ ] "Slow test card, declines after a few minutes": no badge
- [ ] Close the payment page: "Cancelled"
- [ ] Airplane mode: "not available", and the app still works
- [ ] Force-stop the app right after paying, open it again: finished once
- [ ] Refund in Order management: the money returns; the badge stays

## How payments are kept safe

- Google Play shows the payment page. The app never sees card or bank details.
- Every payment is checked with Google's signature before the badge is given. Without the licence key, the app offers no payments at all.
- Each payment is counted once. Only a SHA-256 fingerprint of it is kept.
- Payments that are waiting, cancelled or failed give nothing.

**Why there is no server:** Google recommends checking payments on a server. Here a payment only unlocks a badge, so someone who tricks the app on their own phone gains nothing of value. A server would add cost, a login and personal data. If payments ever unlock something real, add a server that uses `purchases.productsv2.getproductpurchasev2` and `purchases.products.consume` first.

## Later

- **Refunds:** Order management. Google also refunds by itself when a payment is not finished within 3 days.
- **Money:** Google keeps a service fee and pays out monthly. See Download reports > Financial.
- **Wording:** never call it a donation, charity or tax-free. Never link to UPI, PayPal or other ways to pay in the app or the listing.
