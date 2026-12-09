# HOMEVERSE AI — automatic household expense tracker (Android MVP)

Kotlin + Jetpack Compose + Room. Fully offline: the app declares **no INTERNET permission**.

## Get the APK
**Option A – GitHub Actions (no Android Studio needed):** push this branch, open the repo's
*Actions → Build HOMEVERSE AI APK → Run workflow*, then download the `homeverse-ai-debug-apk` artifact
and install `app-debug.apk` on your phone (allow "install unknown apps").

**Option B – Android Studio:** install Android Studio (it bundles the SDK), open this `homeverse-ai`
folder, let Gradle sync, plug in the phone with USB debugging and press Run.
Or: *Build → Build APK(s)*; the file is in `app/build/outputs/apk/debug/`.

## First run on the phone
1. Settings (gear on Home) → **Enable access** → turn on HOMEVERSE AI in *Notification access*.
2. Tick the apps to monitor (Easypaisa, JazzCash, your SMS app for bank alerts, …). Nothing is read until you tick it.
3. Tap **Allow popups**. On Android 14+ also allow "full-screen notifications" for the app if you want the confirmation screen to open by itself; otherwise you get a heads-up notification you tap.
4. Use the **Simulator** at the bottom of Settings to test ATM / online / ignored messages before relying on real alerts.

## How money is counted
- **Online payment / cash spend** = expense, counted in category and monthly totals once confirmed.
- **ATM withdrawal** = cash in hand, *not* an expense. You earmark it per category (plus an explicit "Unallocated" part; pieces must equal the withdrawal). Cash you spend later is recorded as a cash expense and deducted from that category's earmark. Withdrawal and later spending are never both counted.
- Cash figures (withdrawn / spent / remaining / unallocated) are derived from confirmed rows each time, so deleting a record can never leave stale numbers.
- Detections are stored as PENDING and excluded from every total until you confirm. "Not an expense" keeps a DISMISSED marker only so the same alert isn't asked again. Raw notification text is never stored.

## Layout
- `core/` – pure Kotlin (parser, dedupe, allocation validator, cash ledger, report engine) with unit tests: `gradle :core:test`
- `app/` – Android UI, Room (Transactions, Categories, CashWithdrawals, CashAllocations, MerchantRules), NotificationListenerService.

## Known limits (honest)
- Detection only works if the source app posts a readable notification. Many Pakistani banks only send SMS — tick your SMS app. Apps that hide amounts on the lock screen or send no notification cannot be detected; use manual entry.
- Message formats differ per bank; the built-in rules are generic. Add custom rules in Settings if yours is missed, and verify against your own alerts.
- Android restricts apps from opening screens from the background, so the "popup" is a heads-up notification + full-screen intent where the OS allows it.
