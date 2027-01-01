# 01 — Product Requirements Document (PRD)

**Product Name:** Fire8 (Fire8 Esports Arena)  
**Platform:** Android (`minSdk 24` / Android 7.0+, `targetSdk 36`)  
**Current Release:** `v1.6` (Build `#7`)  
**Application ID:** `com.aistudio.ligaarena.k7m2px`  
**Support / Operator Email:** `fireandwin8@gmail.com`  
**Public Website:** `https://abhijit-ml-ai.github.io/e.g.-fire8-app/`

---

## 1. Product Vision
Fire8 is a mobile-first esports tournament platform built for competitive Free Fire custom rooms, synchronized to **Nepal Time (NPT, UTC+5:45)**. It focuses on transparent prize pools, automated slot tracking, protected Room ID/Password delivery, verifiable payment proofs, and role-separated moderation.

## 2. Target Users & Roles
| Role | Who | Capabilities |
| :--- | :--- | :--- |
| **Player (`user`)** | Registered 18+ gamers | Sign up via Google, join Full Map & Clash Squad matches, host 1v1 Clash Squad rooms, deposit/withdraw, refer friends, submit proofs/disputes |
| **Staff (`staff`)** | Whitelisted moderators | Create/manage tournaments, reveal Room ID/Password, settle kills/winners, review pending deposits/withdrawals, handle disputes, issue bans/penalties |
| **Admin (`admin`)** | Platform owner | Full Staff access + edit platform config/fees/policies/QR codes, manage staff Gmail whitelist, view Staff Action Alerts, publish in-app APK updates, view daily finance report |

## 3. Core Features (Every Feature)

### 3.1 Onboarding, Compliance & Authentication
- Mandatory **Terms & Policies** review (Fair Play, Room Rules, Commission, Wallet, Refund, Privacy, Legal Disclosures).
- Unchecked-by-default **18+ Age Confirmation checkbox** required before continuing.
- **Digital Signature** (drawn or typed) stored with policy version and acceptance timestamp.
- **Google Sign-In** via Android Credential Manager (no anonymous or email/password fallback).
- Profile setup requiring exact **Free Fire IGN** and numeric **FF UID**.

### 3.2 Arena Home & Tournament Modes
- **Live Nepal Time (NPT)** header sync and announcement banner.
- **Full Map Custom Rooms:** Solo (48 slots), Duo (24 places), 3v3 (16 teams) with automatic numbered slot sheet, per-kill rewards, and Staff/Admin settlement.
- **Clash Squad (1v1) Custom Rooms:** Locked to 2 players (creator vs. challenger). Players can also host custom CS rooms with compulsory 20% platform fee, configurable rounds (`7/11/13/15`), default coins, limited ammo, character skill, gun attributes, headshot-only, and allowed guns list.
- Transparent **Platform fee** displayed under Winner Prize inside the Clash Squad creation dialog.
- **10-minute auto-refund safeguard** if a Clash Squad room fails to fill or credentials are not revealed.
- **Protected Room ID & Password:** Visible only to joined participants, room creator, and Staff/Admin.

### 3.3 Match Results, Proofs & Disputes
- CS players submit **`WON`** (with **2 proof screenshots**: victory + history) or **`LOST`**.
- **Unanimous auto-close:** If one player claims `WON` with 2 proofs and the opponent claims `LOST`, the match settles automatically.
- **Conflicting claims:** Both claim `WON` → flagged `resultDisputed = true` for Staff/Admin review.
- Anti-cheat strike system: temporary (24h) or permanent bans with reason and expiry timestamp.

### 3.4 Wallet & Payments
- Dual balance system: **`walletBalance`** (Play Cash / deposits, non-withdrawable) and **`winningBalance`** (withdrawable winnings).
- **Deposits:** **eSewa QR** and **Bank Transfer QR** (deposit-only), requiring screenshot proof + UTR/reference review.
- **Withdrawals:** **eSewa-only**, enforcing configured min/max limits, ban checks, and transaction ledger tracking.
- Complete in-app transaction ledger (`DEPOSIT`, `WITHDRAWAL`, `ENTRY_FEE`, `WINNING`, `REFUND`, `PENALTY`, `REFERRAL_BONUS`).

### 3.5 Refer & Earn
- Unique referral code generated per player (`referral_codes/{code}`).
- One-time redemption (`referrals/{referredUid}`) credits both referrer and referred player atomically using the admin-configured bonus.
- Built-in **Copy** and **Share** buttons sending referral code + official website download URL.

### 3.6 Alerts, Reminders, Audio & Updates
- **Automatic 5-minute match reminders** always ON in background (`MatchReminderHelper`, `BackgroundAlertMonitor`, `JobService`, `ForegroundService`, `BootReceiver`).
- **In-app notification banner** & **Notification Center** inbox for Room ID/Pass reveals and app updates.
- **Background music player** looping bundled soundtrack (`res/raw/bg_music.m4a`) with audio focus ducking, pause on background/calls, and mute toggle inside Profile.
- **In-app APK updater** supporting direct HTTPS download, Google Drive/Dropbox link normalization, streaming progress bar, APK archive verification, and `FileProvider` install handoff.

### 3.7 Support, Legal & Data Rights
- In-app **Disputes & Support** ticket system (`MATCH_RESULT`, `ROOM_ISSUE`, `WALLET_DEPOSIT`, `WITHDRAWAL`, `BAN_APPEAL`, `REFERRAL`, `OTHER`) with proof screenshot upload.
- **Request Account & Data Deletion** button + confirmation dialog submitting a private deletion request ticket to Admin.
- Explicit **Garena / Free Fire non-affiliation**, no cookies/ad trackers, and no guaranteed-earnings disclosures.

### 3.8 Admin & Staff Panels
- **Staff Panel:** Tournament creation/management, Room ID/Pass publishing, Full Map kill/payout settlement sheet, wallet deposit/withdrawal queue, dispute review, manual penalty/ban dialog.
- **Admin Panel:** All Staff tools + App Config editor (fees, limits, referral bonus, policies, eSewa/Bank QR uploads), Staff Gmail whitelist management, Admin-only Staff Action Alerts, Daily Finance Calculator/Report, Signed Agreement viewer, and **Publish Update & Notify All**.

### 3.9 Companion Public Website (`/docs/`)
- Static SEO-ready GitHub Pages site (`index.html`, `download.html`, `how-to-install.html`, `about.html`, `contact.html`, `privacy.html`, `sitemap.xml`, `robots.txt`, `config.json`, PNG favicons, JSON-LD schema).

## 4. Non-Functional Requirements
- **Security:** Default-deny Firestore Security Rules with row-level user isolation and atomic balance validation.
- **Reliability:** Crash-safe screenshot decoding (`ImageDecoder` + OOM guards), offline-safe UI error states, cancellation-safe coroutines.
- **Accessibility:** Material 3 dark contrast meeting WCAG AA (`>= 4.5:1`), `48.dp` minimum touch targets, semantic `contentDescription` labels, and `testTag` identifiers on interactive controls.
