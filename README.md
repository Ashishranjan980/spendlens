# SpendLens

**An on-device expense tracker for India that reads your bank SMS alerts and UPI app notifications, then shows you where your money actually goes.**

SpendLens was built to answer one question: *why does my monthly spending keep rising?* It turns the bank alerts already sitting on your phone into a clean monthly picture — with a fair same-days comparison against last month — and keeps everything private on the device.

- **No account, no sign-up, no cloud.**
- **No `INTERNET` permission** — the app literally cannot upload your messages or payments anywhere.
- **No bank credentials** — it only reads alert SMS and optional payment notifications.
- `allowBackup="false"` — nothing is backed up to Google Drive or any cloud.

---

## Features

### Automatic capture
- **Bank SMS alerts in real time** via a `SMS_RECEIVED` receiver. Handles HDFC, SBI, ICICI, Axis, credit-card and NEFT/credit alerts, UPI debits/credits, refunds and cashback.
- **Payment notifications** (optional) from Google Pay, PhonePe, Paytm, CRED, BHIM, Navi, Amazon Pay, FamPay, MobiKwik and Freecharge — notification text usually has a cleaner merchant name, which SpendLens uses to enrich the matching SMS record.
- **Cross-source dedupe**: the same payment seen over SMS and a notification is stored once (same direction + amount within 5 minutes, or identical fingerprint). Notifications enrich the merchant name/VPA instead of duplicating.
- **Inbox scan**: import past payments from bank SMS already on your phone, with live progress. Safe to re-run — duplicates are skipped.
- **Noise rejection**: OTPs, promos, payment requests, pending/failed/"will be debited" messages and personal mobile-number senders are ignored.
- **Manual entry**: add cash (or anything else) by hand from Activity → **Add cash**.

### Categorisation engine
Every payment is classified in a clear priority order:

1. **Your rules** — every confirm/change you make while reviewing is remembered (merchant name key and/or UPI VPA) and applied to future payments and similar pending ones.
2. **Merchant / VPA dictionary** — a built-in list of Indian merchants, brands, billers, wallets, brokerages and common VPA handles (Swiggy, Zomato, Blinkit, Zepto, BigBasket, Amazon, Flipkart, Uber, Ola, IRCTC, Airtel, Jio, BESCOM, Zerodha, Groww, CRED, etc.).
3. **Recurring detection** — repeating monthly amounts from the same counterparty (rent, household help, subscriptions, SIPs) are recognised and flagged as monthly guesses.
4. **Behaviour guesses** — weak signals such as time of day, amount and message wording; always flagged for review.
5. **Flag for review** — anything uncertain lands in the **Review inbox** instead of being silently filed.

It also separates **what counts as spending** from what doesn't:

| Movement | In monthly spend? | Examples |
|---|---|---|
| Expense | ✅ Yes | Food, groceries, transport, bills, shopping, health |
| One-time & setup | ❌ No | Security deposit, furniture, shifting, laptop |
| Investments | ❌ No | SIPs, stocks, mutual funds |
| Transfers | ❌ No | Money to people, credit-card bill payments, wallet loads |
| Refunds | ❌ No | Money returned to you (shown as money in) |
| Income | ❌ No | Salary, credits from others |

### Dashboard
- Month selector with "Back to this month".
- Hero card with **spent this month**, **same-days comparison** with last month (so the 12th is compared with the 1st–12th of last month, not a full month), daily average, projected month-end and one-time costs.
- **Budget card** (current month): remaining or over-budget amount, usage bar, and **safe-to-spend per day** for the rest of the month. Regular spending only.
- "Not counted as spending" breakdown for the month.
- Category breakdown bars, top merchants, 6-month trend bars, and detected **recurring commitments**.
- For past months: full-month totals, top category and month-over-month change.

### Review inbox
- Only uncertain payments appear here; everything else is filed automatically.
- One-tap **Confirm**, quick **"Or mark as"** alternative chips (e.g. Transfer, Family & Friends, Food & Dining, Setup cost, Other), or **Change** for the full category picker.
- Your choice is saved as a rule and applied to similar pending payments from the same counterparty.
- Expand **Show original message** to see the raw SMS, VPA and reference number.

### Activity
- Search by merchant, VPA, category, message text or reference.
- Filters: **This month**, **All time**, **Needs review**.
- Payments grouped by day with daily spend totals.
- Tap any payment to edit its category, see movement/VPA/reference/capture source/raw message, or delete it.
- Floating **Add cash** button.

### Settings
- Privacy explanation and live status of SMS and notification access.
- Scan SMS inbox with progress and last-scan summary.
- Monthly budget.
- List of learned rules with delete (removes the rule; existing payments keep their category).
- Clear all data (payments + rules; budget and permissions stay).
- Plain-language limitations (see below).

---

## Install on your phone

**Download:** grab `SpendLens-1.0-debug.apk` from the [latest release](https://github.com/Ashishranjan980/spendlens/releases/latest).

Requirements: **Android 8.0 (API 26) or newer.**

### Option A — install on the phone directly
1. Copy `SpendLens-1.0-debug.apk` to your phone (or download it from the GitHub release).
2. Tap the APK. Android will ask to allow **"Install unknown apps"** for the app you opened it from (Files / Chrome). Allow it, then tap **Install**.
3. **If Play Protect blocks the install** with *"App blocked to protect your device"* / *"This app can request access to sensitive data…"* — this is expected. It happens because the APK comes from outside Google Play and asks for SMS access, not because anything is wrong with the build (the app has no `INTERNET` permission). If an option is offered, tap **More details → Install anyway** (or **Install without scanning**), or scan the app and continue. You do **not** need to turn Play Protect off globally.
4. If your phone hard-blocks it with no *Install anyway* option (e.g. **Advanced Protection** mode), use Option B or install on a phone without that mode. Installing a different APK signature or renaming the app will not remove the block.

> Why this happens: Android's Play Protect financial-fraud protection blocks unverified apps from browsers/messaging apps that request SMS or notification access. Only a Google Play-signed listing (or an accepted Play Protect appeal) removes that for ordinary users. A Play release is planned for later; v1.0 is sideload-only.

### Option B — with adb from a computer
```bash
adb install -r SpendLens-1.0-debug.apk
```
ADB installs are not subject to the Play Protect browser/messaging block.

### First run
1. **Onboarding** explains what SpendLens reads, then tap **Allow SMS access** and accept the SMS permission. Optionally tap **Enable** for notification access (Settings → Notification access → turn on SpendLens) for cleaner merchant names — bank SMS alone is enough to start.
2. Open **Settings → Scan SMS inbox** (or the Home prompt) to import past payments. This can take a few seconds; progress is shown.
3. Go to **Inbox** and confirm or fix the few uncertain payments. Each fix teaches SpendLens.
4. Optional: set a **monthly budget** from Home or Settings.
5. Add cash payments by hand from **Activity → Add cash**.

> The APK is a debug build signed with the Android debug keystore. That's fine for personal sideloading; it is not intended for the Play Store.

---

## Build from source

Requirements:
- **JDK 21** (Gradle 9.5; JDK 17+ should work, JDK 25 currently fails because it ships without `javac` here)
- **Android SDK** with platform `android-37` and build-tools `37.0.0` (the SDK path goes in `local.properties` as `sdk.dir=...`, or set `ANDROID_HOME`)
- Internet access on first build for Gradle dependencies

```bash
export JAVA_HOME=/path/to/jdk-21
export ANDROID_HOME=/path/to/Android/Sdk
./gradlew testDebugUnitTest assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

To produce a signed release build for yourself, add a signing config in `app/build.gradle.kts` (or use Android Studio → *Generate Signed App Bundle / APK*).

### Tests
```bash
./gradlew testDebugUnitTest
```
59 JVM unit tests cover:
- `SmsParser` — HDFC/SBI/ICICI/Axis alerts, credit-card spends, NEFT credits, INR commas, noise rejection (OTP, future debits, promos, failures, requests, personal numbers).
- `NotificationParser` — Google Pay, PhonePe, Paytm paid/received/cashback parsing and rejection rules.
- `Categorizer` — layer priority, rule learning, dictionary matches, recurring/behaviour fallbacks, one-time vs expense boundaries.
- `Analytics` — monthly summary, same-days comparison, projections, budget status, categories, merchants, 6-month series.
- `Recurring` — monthly pattern detection and pending guesses.

### Tech stack
Kotlin 2.3.20 · Jetpack Compose (BOM 2026.06.01) · Material 3 · AGP 9.2.1 · Gradle 9.5.0 · compileSdk 37 · targetSdk 36 · minSdk 26. Plain `SQLiteOpenHelper` (no Room/KSP) and simple tab state (no Navigation Compose) to keep the dependency surface tiny.

### Project layout
```
app/src/main/java/com/ashishranjan/spendlens/
├── MainActivity.kt              # Compose entry point
├── SpendLensApp.kt              # Application: DB + repository singletons
├── model/                       # Txn, Rule, categories & movements
├── engine/                      # Pure Kotlin, unit-tested
│   ├── SmsParser.kt / NotificationParser.kt
│   ├── MerchantDictionary.kt
│   ├── Categorizer.kt           # rules → dictionary → recurring → behaviour → review
│   ├── Recurring.kt
│   ├── Analytics.kt
│   └── Format.kt / Text.kt
├── data/
│   ├── SpendLensDb.kt           # SQLite: txns + rules
│   └── SpendLensRepository.kt   # ingest, dedupe, rules, inbox scan, prefs
├── sms/SmsReceiver.kt           # SMS_RECEIVED receiver
├── notif/PaymentNotificationListener.kt
└── ui/
    ├── theme/Theme.kt           # warm cream + forest green, light & dark
    ├── MainViewModel.kt
    ├── SpendLensRoot.kt         # onboarding gate, tabs, sheets, dialogs
    ├── OnboardingScreen.kt / HomeScreen.kt / InboxScreen.kt
    ├── ActivityScreen.kt / SettingsScreen.kt / Sheets.kt / Components.kt
app/src/test/java/.../engine/    # 59 JVM tests
```

---

## Privacy

SpendLens stores payments and learned rules in a private SQLite database inside the app's sandbox. The only permissions it declares are `RECEIVE_SMS` and `READ_SMS`. Notification access is optional and granted through Android's system settings. There are no analytics, ads, tracking or third-party SDKs, and no code path that performs network I/O.

Uninstalling the app deletes all data, and because `allowBackup="false"` is set, nothing is restorable from a cloud backup.

**Categorisation and parsers never leave the JVM/Kotlin process you run them in** — the same engine code is exercised by the unit tests.

---

## Limitations (good to know)

- **Sideload only for now.** Play Protect can block sideloaded APKs that request SMS (`READ_SMS`/`RECEIVE_SMS`). Google Play policy does allow SMS access for **"SMS-based money management"** (budget apps) through the Permissions Declaration Form, so a Play Store listing is the planned route to warning-free installs for ordinary users.
- **Android developer verification (from 2027).** Unregistered apps may no longer install normally on certified Android phones as verification rolls out globally; this package is not yet registered. Until then, sideloading works as described above.
- **The parsers are pattern-based.** They cover common Indian bank alert formats and major UPI apps, but a bank that words alerts very differently may be missed. If a payment is missing, check that the original SMS has an amount and a debit/credit word and came from a bank sender.
- **Cash is invisible.** SpendLens only sees SMS/notifications, so add cash expenses by hand.
- **Notification access is optional and best-effort.** Android may stop or delay notification listeners in the background; bank SMS remains the primary capture path. Dedupe keeps both sources from double-counting.
- **P2P and QR payments are ambiguous.** Money sent to a person could be a transfer, family support or a purchase — these are flagged for Review instead of guessed. Once you confirm or categorise, the rule sticks.
- **Merchant names can be imperfect.** Bank SMS often has only a VPA or a name like "UPI/123456/PAYTM"; SpendLens cleans common cases and uses notifications to improve names, but you can always check the raw message in the edit sheet.
- **No location-based guesses.** The app deliberately avoids location permission; category guesses use merchant, VPA, text, amount, time and repetition only.
- **Single-device data.** No sync, no export yet. Uninstalling or clearing data removes history.
- **Debug build** is slightly larger and less optimised than a release build.

---

## License
Personal project — use it, read it, adapt it for yourself.
