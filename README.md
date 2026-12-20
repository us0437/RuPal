# RuPal

A private, fully offline expense tracker for Android. No bank logins, no cloud, no internet permission.

## Install
Download the latest `RuPal-vX.Y.Z.apk` from **Releases** on your phone and open it.
Every version is signed with the same key, so updates install over the old version and keep your data.

## Privacy
- The app has **no INTERNET permission**. CI fails any build that requests one (`scripts/verify-no-internet.sh`).
- Data is stored in a SQLCipher-encrypted database. The key is protected by the Android Keystore.
- Fingerprint or PIN lock, screenshots blocked, cloud backup and device transfer disabled.
- OTP and PIN messages are never stored.

## Build
Requires the Android SDK (compileSdk 37.2) and JDK 17 or newer.
```
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

## Releasing
Push a tag such as `v0.2.0`. The Release workflow runs the tests, builds and signs the APK, checks it has
no network permissions, and publishes a GitHub Release with the APK and its SHA-256.
Optional release notes go in `docs/release-notes/vX.Y.Z.md`.

Signing needs these repository secrets: `RUPAL_KEYSTORE_BASE64`, `RUPAL_KEYSTORE_PASSWORD`,
`RUPAL_KEY_ALIAS`, `RUPAL_KEY_PASSWORD`. The keystore itself is never committed.

## Fonts
Fraunces and Manrope are bundled under the SIL Open Font License (`app/src/main/assets/licenses`).
