# Hamyon

Offline expense and income tracker for Android. Uzbek (Latin) by default, English available.
All financial data stays on the device: no accounts, no cloud, no analytics.

## Features

- Expenses and income with categories, notes, tags and receipt photos or screenshots
- Debts: money lent to people, with who, amount, date and time, partial or full returns
- Monthly balance, overall and per-category budgets (amber at 80%, red at 100%)
- Statistics: spending by category (donut) and the last 6 months
- History with search, filters and swipe-to-delete with Undo
- Home screen widgets: 2x2 (month spend + budget) and 4x2 (balance + quick add)
- CSV export, local backup and restore (.zip with receipts)
- UZS formatting: `1 250 000 so'm`
- Light and dark theme
- Optional update check against this repository's GitHub Releases

## Tech

Kotlin, Jetpack Compose (Material 3), MVVM, Hilt, Room, Kotlin Flow, DataStore, Glance widgets.
`minSdk 26`, `targetSdk 35`.

## Privacy and the INTERNET permission

The app has the INTERNET permission for one reason: to check
`https://api.github.com/repos/FirdavsAX/hamyon-android/releases/latest` and download a newer APK.
No expense data is ever sent. Automatic checks can be turned off in Settings → Updates; the manual
"Check for updates" button still works. Android cloud backup is disabled (`allowBackup=false`).

## Releasing a new version

1. Commit your changes, then change the `VERSION` file (e.g. `1.0.1`) and push to `main`.
   (Pushing a tag like `v1.0.1` works too.)
2. The **Release** workflow tests, builds a signed APK (`versionName` = tag, `versionCode` = major*10000+minor*100+patch)
   and publishes it as a GitHub Release. Installed apps will offer the update.

Required repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
Keep a backup of the keystore: Android only installs updates signed with the same key.

## Build locally

```
./gradlew testDebugUnitTest assembleDebug
```
