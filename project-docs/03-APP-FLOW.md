# 03 — App Flow & User Journey

## 1. High-Level App Navigation
```text
App Launch
  │
  ├─► App Update Gate (checks app_config/settings before login)
  │     ├─ Optional Update ─► Dismiss or Download & Install APK
  │     └─ Force Update    ─► Must Download & Install APK
  │
  ├─► Signed Out ─► AuthScreen
  │     ├─ Step 1: Review Terms, Policies & Legal Disclosures
  │     ├─ Step 2: Check 18+ Age Confirmation (unchecked by default)
  │     ├─ Step 3: Add Digital Signature (Draw or Type)
  │     └─ Step 4: Sign in with Google (Credential Manager)
  │
  └─► Signed In ─► Main App Shell (bottom nav / adaptive rail)
        ├─ Arena (ArenaHomeScreen)
        ├─ My Matches (MyMatchesScreen)
        ├─ Wallet (WalletScreen)
        ├─ Profile & Policies (ProfileAndPoliciesScreen)
        ├─ [Staff role only] Staff Panel (StaffPanelScreen)
        └─ [Admin role only] Admin Panel (AdminPanelScreen)
```

## 2. Player Onboarding Flow
1. User opens Fire8 → pre-login check fetches `app_config/settings` to verify `latestVersionCode`.
2. User reads policies (Fair Play, Room Rules, Commission, Wallet, Refund, Privacy, Legal Disclosures).
3. User checks **18+ Age Confirmation** → button unlocks.
4. User signs (drawn path or typed name) → saved locally and synced to `users/{uid}` upon login.
5. User taps **Sign in with Google** → `CredentialManager` returns ID token → Firebase Auth creates session.
6. New user document is created in `users/{uid}` with `role = "user"`, zero balances, and unique referral code.
7. User enters exact **Free Fire IGN** and numeric **FF UID** before joining tournaments.

## 3. Tournament Match Journeys

### 3.1 Full Map (Solo 48 / Duo 24 / 3v3 16)
```text
ArenaHomeScreen ─► Select Full Map Match ─► Review Entry Fee, Per-Kill & Prize
  ─► Tap Join ─► Balance Deducted + Registration Created + Slot Sheet Updated
  ─► Always-ON 5-min Reminder Scheduled (AlarmManager + BackgroundMonitor)
  ─► Staff Publishes Room ID & Password ─► Notification Sent to Joined Players
  ─► Match Played ─► Staff Enters Kills & Placements ─► Payout Credited to winningBalance
  ─► Match Archived to completed_matches/{matchId}
```

### 3.2 Clash Squad (1v1 Custom Duel)
```text
Player Creates CS Room (20% Platform Fee Shown) OR Joins Existing Open CS Room
  │
  ├─► Entry Fee Deducted atomically (walletBalance/winningBalance)
  ├─► Room Locked to 2 Players (Creator vs. Challenger)
  │
  ├─► [No opponent or Room ID not revealed after 10 min]
  │     └─► Auto-Refund Safeguard ─► Status CANCELLED ─► Entry Refunded to walletBalance
  │
  └─► Room ID & Password Revealed
        ├─ Player A submits WON (2 screenshots) + Player B submits LOST
        │     └─► Unanimous Auto-Close ─► Winner Credited winningPrize ─► COMPLETED
        └─ Both submit WON (2 screenshots each)
              └─► Flagged resultDisputed = true ─► Staff/Admin Reviews Proof
                    ├─ Real Winner Paid
                    └─ Fake Claimer Gets Ban Strike (1 = 24h Temp, 2+ = Permanent)
```

## 4. Wallet Flow
- **Deposit (eSewa QR or Bank Transfer QR):**
  1. Player opens **Wallet → Deposit** → views active QR / account details.
  2. Sends payment externally in eSewa or Mobile Banking.
  3. Selects payment method (`ESEWA` or `BANK`), enters amount (within min/max), optional UTR, and attaches proof screenshot.
  4. Creates `transactions/{txId}` with `type = DEPOSIT`, `status = PENDING`.
  5. Staff/Admin verifies proof → **Approve** (credits `walletBalance`) or **Reject**.
  6. If Staff acts, an **`admin_alerts`** document is created exclusively for Admin visibility.
- **Withdrawal (eSewa only):**
  1. Player opens **Wallet → Withdraw** (requires non-banned account & sufficient `winningBalance`).
  2. Enters amount (within min/max), eSewa ID, and eSewa account name.
  3. Deducts `winningBalance` and creates `transactions/{txId}` with `type = WITHDRAWAL`, `status = PENDING`.
  4. Staff/Admin sends payout manually via eSewa → marks **Approved** (or **Rejected** with refund).

## 5. Referral Flow
1. Player opens **Profile → Refer & Earn** → taps **Share** (sends referral code + Fire8 website URL) or **Copy**.
2. New friend installs app, signs in, and redeems code once.
3. Firestore atomic write creates `referrals/{referredUid}`, credits both `users` documents by `expectedReferralBonus()`, and logs `REFERRAL_BONUS` transactions.

## 6. Support, Disputes & Account Deletion
1. Player opens **Profile → Disputes & Support** (or taps **Request Account & Data Deletion**).
2. Submits ticket with category, subject, description, and optional proof screenshot → stored in `disputes/{disputeId}` (`status = OPEN`).
3. Staff/Admin reviews ticket, posts `adminResponse`, and updates status (`IN_REVIEW` / `RESOLVED` / `REJECTED`).
4. Player sees live reply in-app.

## 7. Background Services & Audio Flow
- `MainActivity.onResume()` starts/resumes `BackgroundMusicPlayer` (if not muted) and checks app updates.
- `MainActivity.onPause()` pauses music cleanly.
- `BackgroundAlertMonitor` + `BackgroundAlertJobService` + `AlertSyncForegroundService` monitor Room ID reveals, 5-minute match reminders, and new app update notifications.
- `BootReceiver` reschedules active reminders after device reboot or app update.
