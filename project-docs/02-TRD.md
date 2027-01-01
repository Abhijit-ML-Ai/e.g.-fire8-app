# 02 — Technical Requirements Document (TRD)

## 1. Platform & Build Configuration
| Setting | Value |
| :--- | :--- |
| Language | Kotlin `2.4.21` |
| Android Gradle Plugin | `9.1.1` |
| Compose Compiler / UI | Jetpack Compose BOM `2024.09.00` + Material 3 |
| `namespace` | `com.example` |
| `applicationId` | `com.aistudio.ligaarena.k7m2px` |
| `compileSdk` / `targetSdk` | `36` |
| `minSdk` | `24` (Android 7.0+) |
| `versionName` / `versionCode` | `"1.6"` / `7` |
| Java Compatibility | Java 11 |
| Build Features | `compose = true`, `buildConfig = true` |

## 2. Active Dependencies (`app/build.gradle.kts` & `gradle/libs.versions.toml`)
- **UI & Architecture:**
  - `androidx.core:core-ktx` (`1.18.0`)
  - `androidx.activity:activity-compose` (`1.10.1`)
  - `androidx.lifecycle:*` (`2.8.7` — `runtime-ktx`, `runtime-compose`, `viewmodel-compose`)
  - `androidx.navigation:navigation-compose` (`2.8.9`)
  - `androidx.compose.material3`, `material-icons-core`, `material-icons-extended`
  - `kotlinx-coroutines-core` / `kotlinx-coroutines-android` (`1.10.2`)
- **Backend & Auth (Firebase BoM `35.1.0`):**
  - `firebase-auth` (Google Sign-In identity provider)
  - `firebase-firestore` (Named database — **never** `(default)`)
  - `androidx.credentials` + `credentials-play-services-auth` (`1.5.0`)
  - `com.google.android.libraries.identity.googleid:googleid` (`1.1.1`)
- **Testing:**
  - `junit` (`4.13.2`), `robolectric` (`4.16.1`), `kotlinx-coroutines-test` (`1.10.2`), `androidx.compose.ui:ui-test-junit4`
  - Local Firestore Rules tests: `firestore.test.js` (`@firebase/rules-unit-testing` + `node:test`)

> **Unused / Commented Dependencies:** Room, Retrofit, OkHttp, Moshi, Coil, DataStore, CameraX, and Firebase AI are commented out to keep APK size and build times small.

## 3. Firebase Configuration
- **Project ID:** `gen-lang-client-0588868877`
- **Named Firestore Database ID:** `ai-studio-android-liga1are-b7ec8ef9-d388-4095-b268-b675da8883cf` (loaded via `R.string.firestore_database_id`).
- **Authentication:** Google Sign-In exclusively via `CredentialManager` + `GetSignInWithGoogleOption` (`R.string.default_web_client_id`). No anonymous auth, no email/password auth.
- **Security Rules:** `/firestore.rules` (deployed to named database; default-deny catch-all).

## 4. Architecture & Project Structure
MVVM + Repository pattern with manual dependency passing:

```text
app/src/main/java/com/example/
├── Fire8Application.kt          # App-level startup initialization
├── MainActivity.kt              # Edge-to-edge host, auth gate, update check, music lifecycle
├── data/
│   ├── model/Models.kt          # Data classes, enums, defaults, URL normalizers
│   └── repository/
│       ├── ArenaRepository.kt       # Users, tournaments, room creds, wallet, admin config
│       └── ArenaExtraRepository.kt  # Referrals, disputes, completed matches, admin alerts
├── ui/
│   ├── theme/                   # Color.kt, Type.kt, Theme.kt
│   ├── screens/                 # Auth, ArenaHome, MyMatches, Wallet, Profile, Staff, Admin
│   └── components/              # 26 modular composables (dialogs, cards, sheets, queues)
└── util/
    ├── ApkDownloadHelper.kt     # Link normalization, HTTP fallback download, APK inspection
    ├── BackgroundAlertMonitor.kt # Real-time alert monitoring (room reveals & app updates)
    ├── BackgroundAlertJobService.kt
    ├── AlertSyncForegroundService.kt
    ├── BootReceiver.kt
    ├── MatchReminderHelper.kt   # Always-ON 5-minute pre-match reminder scheduler
    ├── MatchReminderReceiver.kt
    ├── BackgroundMusicPlayer.kt # Looping AAC soundtrack + AudioFocus ducking
    ├── DailyFinanceCalculator.kt
    ├── LoginAgreementStore.kt
    ├── NepalTimeHelper.kt       # Asia/Kathmandu (UTC+5:45) helper
    ├── NotificationInboxStore.kt
    └── RoomNotificationHelper.kt
```

## 5. Android Permissions & Components (`AndroidManifest.xml`)
- **Permissions:**
  - `INTERNET`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`
  - `POST_NOTIFICATIONS` (runtime on Android 13+)
  - `REQUEST_INSTALL_PACKAGES` (in-app APK updater install handoff)
  - `CAMERA`, `READ_CONTACTS`, `ACCESS_COARSE_LOCATION` (declared optional; `hardware.camera required="false"`)
- **Security Flags:** `allowBackup="false"`, `usesCleartextTraffic="false"`, custom `@xml/network_security_config`.
- **Services & Receivers:** `MatchReminderReceiver`, `BootReceiver`, `BackgroundAlertJobService` (`BIND_JOB_SERVICE`), `AlertSyncForegroundService` (`dataSync`), and `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`).

## 6. External Integrations & Tooling
- **In-App APK Downloader:** Uses `HttpURLConnection` fallback (handles up to 10 redirects including cross-protocol & Google Drive virus-scan confirmation forms), verifies package archive via `PackageManager.getPackageArchiveInfo`, and grants URI permissions explicitly to installer activities.
- **Image Uploads:** Base64-compressed images stored directly in Firestore documents (size-bounded in `firestore.rules`: QR codes `<= 350 KB`, proof screenshots `<= 720 KB`, match result proofs `<= 460 KB`).
- **Static Website Hosting:** `/docs/` served via GitHub Pages (`amplify.yml` also available for AWS Amplify with security headers).
- **CI/CD:** `.github/workflows/build-apk.yml` builds APK artifacts; `gradle/libs.versions.toml` pins all versions.
- **Secrets Management:** Secrets Gradle Plugin reads `.env` (never hardcoded keys; `.env.example` documents keys if ever added).

## 7. Verification & Testing
- **Compilation:** `compile_applet` / `./gradlew :app:compileDebugKotlin`
- **Unit & Compose Regression Tests:** `./gradlew :app:testDebugUnitTest --tests "com.example.ArenaCrashRegressionTest"` (Robolectric + Compose UI Test).
- **Rules Verification:** `firestore.test.js` targeting Firestore Emulator on port `8085`.
