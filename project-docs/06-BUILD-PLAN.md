# 06 — Build & Launch Plan

Step-by-step build order used to ship and scale **Fire8** (current status: **v1.6 / Build #7**).

---

## Phase 1 — Project Foundation & Design System ✅
- Configure Android Gradle (`compileSdk 36`, `targetSdk 36`, `minSdk 24`), `applicationId` (`com.aistudio.ligaarena.k7m2px`), and adaptive launcher icon.
- Set up `LigaArenaTheme` (`Color.kt`, `Type.kt`, `Theme.kt`) with bundled `Rajdhani`, `Plus Jakarta Sans`, and `JetBrains Mono` fonts.
- Configure `AndroidManifest.xml` (`allowBackup="false"`, `usesCleartextTraffic="false"`, network security config, `FileProvider`).

## Phase 2 — Firebase Backend, Auth & Security Rules ✅
- Provision Firebase Auth (Google Sign-In) and named Cloud Firestore database.
- Build `CredentialManager` Google Sign-In flow + pre-login policy review, **18+ checkbox**, and digital signature capture.
- Author `firebase-blueprint.json` and zero-trust `firestore.rules` (default-deny, own-row isolation, atomic referral/refund/win guards).
- Validate rules with `firestore.test.js` and deploy via `deploy_firebase`.

## Phase 3 — Core Tournament Engine ✅
- Implement `ArenaRepository` and `ArenaHomeScreen` / `MyMatchesScreen`.
- Build **Full Map** (48 Solo / 24 Duo / 16 3v3) with automatic slot sheet and per-kill reward display.
- Build **Clash Squad 1v1** (host dialog with 20% fee display, 2-player lock, Room ID/Pass isolation, WON/LOST proofs, unanimous auto-close, conflict disputes, 10-minute auto-refund).
- Integrate `NepalTimeHelper` (`Asia/Kathmandu`, UTC+5:45) across all schedules and timers.

## Phase 4 — Wallet, Payments & Referrals ✅
- Build `WalletScreen` with dual balances (`walletBalance` vs. `winningBalance`).
- Add **eSewa QR** and **Bank Transfer QR** deposit flows with HD proof screenshot compression & OOM safety.
- Keep withdrawals **eSewa-only** with min/max validation and full ledger history.
- Build **Refer & Earn** (`referral_codes`, atomic `referrals` bonus, Copy/Share buttons).

## Phase 5 — Alerts, Background Services, Music & In-App Updater ✅
- Implement permanently ON **5-minute auto-reminders** (`MatchReminderHelper`, `MatchReminderReceiver`, `BootReceiver`, `BackgroundAlertJobService`, `AlertSyncForegroundService`).
- Implement `BackgroundAlertMonitor` for Room ID reveals & update broadcasts.
- Add looping bundled soundtrack (`BackgroundMusicPlayer`, `res/raw/bg_music.m4a`) with audio focus ducking and Profile mute toggle.
- Build `ApkDownloadHelper` + `AppUpdateDialog` (direct download, Google Drive/Dropbox normalization, APK verification, `FileProvider` install handoff).

## Phase 6 — Moderation, Finance & Admin Tools ✅
- Build `StaffPanelScreen` (tournaments, settlements, deposit/withdrawal queues, disputes, bans/penalties).
- Build `AdminPanelScreen` (App Config, QR uploads, Staff Gmail whitelist, Staff Action Alerts, signed agreements, Daily Finance Report, **Publish Update & Notify All**).
- Add Support & **Request Account & Data Deletion** ticket flow in Profile.

## Phase 7 — Accessibility, Legal Compliance & Regression Testing ✅
- Upgrade `TextMuted` and `CrimsonFire` for WCAG AA contrast on dark surfaces.
- Enforce `48.dp` touch targets, content descriptions, and `testTag` identifiers.
- Add 18+ eligibility, Garena non-affiliation, no-cookies, no-guaranteed-earnings, and data deletion disclosures in-app and in `privacy.html`.
- Run `compile_applet` and Robolectric/Compose regression suite (`ArenaCrashRegressionTest`).

## Phase 8 — Public Website, SEO & Launch 🚀
- Build multi-page GitHub Pages site in `/docs/` (`index.html`, `download.html`, `how-to-install.html`, `about.html`, `contact.html`, `privacy.html`).
- Add `WebSite` + `SoftwareApplication` + `FAQPage` + `BreadcrumbList` JSON-LD, PNG favicons (`48/96/192`), `robots.txt`, and `sitemap.xml`.
- Publish `/docs/` via GitHub Pages, submit `sitemap.xml`, and request indexing in Google Search Console.
- **Next Milestones:**
  1. Connect a brand custom domain (e.g., `fire8.fun` / `fire8app.com`) — update canonicals, `robots.txt`, and `sitemap.xml`.
  2. Grow real backlinks (YouTube launch tutorial, Facebook page, TikTok/Instagram bio, Discord, WhatsApp guild groups).
  3. Optionally split `app_config/settings` into public update config vs. signed-in-only payment QR config.
  4. Verify Google Search Console indexing and monitor sitelinks appearance over 2–4+ weeks.
