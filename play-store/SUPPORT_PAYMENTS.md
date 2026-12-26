# Ludo: optional support payments

All features are free for everyone. A payment only adds a small badge. Payments go through Google Play only.

| Product ID | Name | Suggested price |
|---|---|---|
| support_small | Small | ₹49 |
| support_medium | Medium | ₹99 |
| support_large | Big | ₹249 |
| support_max | Very big | ₹499 |

The app shows the prices that Google Play sends, in each person's currency. No price is written in the app.

## Set it up in Play Console

1. **Payments profile:** Settings > Payments profile. Add your legal name, address, bank account and tax details. Only you can do this. **Google then shows your full address on Google Play.** Without payments it shows only your legal name, country and developer email. [Google's page](https://support.google.com/googleplay/android-developer/answer/13628312)
2. **Upload first:** put `artifacts/release.aab` on Internal testing. Google lets you create products only after a build with the billing permission is uploaded.
3. **Products:** Monetize with Play > Products > One-time products. Create the four IDs exactly as above. Set the price in India, let Google work out other countries, then look them over. Activate each one.
   - Name: "Small support", "Medium support", "Big support", "Very big support"
   - Description: "Optional one-time support for Sqube. Adds a small badge. All features stay free."
4. **Licence key:** Monetize with Play > Monetization setup > Licensing. Copy the long Base64 text into `~/.android/ludo-signing/play-key.txt`. Raise `versionCode`, run `python3 release.py` and upload the new bundle. **Until you do this, the support page says it isn't available.**
5. **Licence testers:** Settings > License testing. Add your testers' Gmail addresses. They see test cards and pay nothing.

## Test before release

With a licence tester, on a build installed from Google Play:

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

## Later

- **Refunds:** Order management. Google also refunds by itself when a payment is not finished within 3 days.
- **Money:** Google keeps a service fee and pays out monthly. See Download reports > Financial.
- **Wording:** never call it a donation, charity or tax-free. Never link to UPI, PayPal or other ways to pay in the app or the listing.
