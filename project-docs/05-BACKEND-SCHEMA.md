# 05 — Backend Schema & Security Rules

**Backend Engine:** Firebase Authentication (Google Sign-In) + Cloud Firestore (named database)  
**Database ID:** `ai-studio-android-liga1are-b7ec8ef9-d388-4095-b268-b675da8883cf`  
**Security Rules:** `/firestore.rules` (Firestore equivalent of Postgres RLS — default-deny enabled)

---

## 1. Auth & Role Hierarchy
- **Default Rule:** `match /{document=**} { allow read, write: if false; }`
- **Bootstrapped Admin:** Verified email matching `fireandwin8@gmail.com` **or** UID document inside `/admins/{uid}`.
- **Staff:** UID document inside `/staff/{uid}` **or** verified email inside `/staff_emails/{email}`.
- **Player (`user`):** Any authenticated Google Sign-In user.

## 2. Collection Schema Summary

### 2.1 `users/{userId}`
- **Purpose:** Player/Staff/Admin profile, agreement record, referral metadata, bans, and wallet balances.
- **Key Fields:** `userId`, `email`, `displayName`, `inGameName`, `ffUid`, `role` (`user|staff|admin`), `walletBalance`, `winningBalance`, `totalKills`, `matchesPlayed`, `totalEarnings`, `banned`, `banStrikes`, `banType`, `banUntil`, `banReason`, `agreementAccepted`, `agreementVersion`, `agreementSignatureType`, `agreementSignatureName`, `agreementSignatureData`, `agreementAcceptedAt`, `referralCode`, `referredByUid`, `referredByCode`, `referralCount`, `referralEarnings`, `lastRefundTourId`, `lastWinTourId`, `createdAt`, `updatedAt`.
- **Access:** `get` = owner or Staff/Admin (`"apni row"`); `list` = Staff/Admin only; `delete` = `false`.
- **Write Guards:** Cannot escalate `role`, cannot forge wallet credits, self-refund & win payout validated atomically via `getAfter(...)`.

### 2.2 `admins/{uid}`, `staff/{uid}`, `staff_emails/{emailId}`
- **Purpose:** Explicit role-grant documents and editable Staff Gmail whitelist.
- **Fields:** `userId`/`email`, `label` (staff_emails), `grantedBy`, `createdAt`/`updatedAt`.
- **Access:** Owner (or verified email match) can `get`; only Admin can `list`, `create`, `update`, or `delete`.

### 2.3 `app_config/settings`
- **Purpose:** Global economics, payment QR details, policies, announcement, and in-app APK updater config.
- **Key Fields:** `perKillReward`, `commissionPercent`, `minDeposit`, `maxDeposit`, `minWithdrawal`, `maxWithdrawal`, `dailyWithdrawalLimit`, `referralBonus`, `upiId`, `upiDisplayName`, `esewaId`, `esewaAccountName`, `esewaQrBase64`, `bankName`, `bankAccountName`, `bankAccountNumber`, `bankBranch`, `bankQrBase64`, `supportEmail`, `announcement`, policy strings, `updateEnabled`, `latestVersionCode`, `latestVersionName`, `updateForceRequired`, `updateDownloadUrl`, `updateMessage`, `updatedBy`, `updatedAt`.
- **Access:** `get` allowed pre-login so older devices receive compulsory update prompts; `list`/`delete` blocked; write = Admin only.
- **Security Note:** Currently `bank*` and `esewa*` deposit fields share this pre-login doc. Optionally split into a signed-in-only payment config doc later if stricter isolation is desired.

### 2.4 `tournaments/{tournamentId}`
- **Purpose:** Full Map and Clash Squad match definitions.
- **Key Fields:** `title`, `mode` (`FULL_MAP|CLASH_SQUAD`), `mapName`, `teamType`, `entryFee`, `perKillReward`, `commissionPercent`, `winningPrize`, `maxSlots`, `joinedCount`, `status` (`UPCOMING|LIVE|COMPLETED|CANCELLED`), `scheduledTimeText`, `roomRevealed`, `rulesSummary`, `createdBy`, `creatorRole`, CS options (`csRounds`, `csDefaultCoin`, `csLimitedAmmo`, `csCharacterSkill`, `csGunAttributes`, `csFallDamage`, `csAirdrop`, `csHeadshotOnly`, `csAllGuns`, `csAllowedGuns`), `winnerUserId`, `loserUserId`, `resultDisputed`, `slotSheet`, `opponentJoinedAt`, `cancelledAt`, `createdAt`, `updatedAt`.
- **Access:** Read = signed-in users; Create = Staff/Admin **or** users creating `CLASH_SQUAD` with fixed `commissionPercent == 20`; Update = strictly scoped state transitions.

### 2.5 `tournaments/{tournamentId}/room_credentials/access`
- **Purpose:** Protected Room ID, password, and host note.
- **Access:** `get` = Staff/Admin, room creator, or joined participants only; `list` = `false`.

### 2.6 `tournaments/{tournamentId}/registrations/{userId}`
- **Purpose:** Match entries, slot assignments, proof screenshots, and payout settlements.
- **Key Fields:** `tournamentId`, `tournamentTitle`, `mode`, `userId`, `inGameName`, `ffUid`, `slotNumber`, `entryPaid`, `kills`, `killReward`, `placementBonus`, `totalPayout`, `settled`, `matchResultClaim` (`""|WON|LOST`), `winningScreenshotBase64`, `historyScreenshotBase64`, `screenshotNote`, `screenshotSubmittedAt`, `joinedAt`, `updatedAt`.
- **Access:** Read = Staff/Admin, owner, or players registered in the same tournament; `collectionGroup` query restricted to `userId == request.auth.uid || isStaffOrAdmin()`.

### 2.7 `transactions/{txId}`
- **Purpose:** Immutable financial ledger (`DEPOSIT`, `WITHDRAWAL`, `ENTRY_FEE`, `WINNING`, `REFUND`, `PENALTY`, `REFERRAL_BONUS`).
- **Key Fields:** `userId`, `userEmail`, `inGameName`, `ffUid`, `type`, `amount`, `status` (`PENDING|APPROVED|REJECTED|COMPLETED`), `paymentMethod` (`ESEWA|BANK`), `esewaId`, `esewaName`, `utrNumber`, `proofScreenshotBase64`, `tournamentId`, `note`, `processedBy`, `createdAt`, `updatedAt`.
- **Access:** Read = owner or Staff/Admin; `delete` = `false`; withdrawals restricted to `ESEWA` and non-banned accounts; deposits require proof screenshot and min/max bounds.

### 2.8 `completed_matches/{matchId}`
- **Purpose:** Archived match outcomes for history & audits.
- **Access:** Read = Staff/Admin or match participants (`participantIds`, `winnerUserId`, `loserUserId`); `delete` = Admin only.

### 2.9 `referral_codes/{code}` & `referrals/{referredUid}`
- **Purpose:** Unique code → UID lookup (`referral_codes`) and one-time redemption audit (`referrals`).
- **Access:** `referral_codes` `get` by exact valid code (`list` = Staff/Admin); `referrals` readable only by referrer, referred user, or Staff/Admin (`update`/`delete` = `false`).

### 2.10 `disputes/{disputeId}`
- **Purpose:** Support tickets, match/wallet disputes, ban appeals, and account deletion requests.
- **Access:** Read = owner or Staff/Admin; Create = owner (`status == OPEN`); Update = Staff/Admin; Delete = Admin only.

### 2.11 `admin_alerts/{alertId}`
- **Purpose:** Private notifications logged whenever Staff approves/rejects a deposit or withdrawal.
- **Access:** Staff/Admin can create (`readByAdmin == false`); **Admin only** can `get`, `list`, mark `readByAdmin`, or `delete`.

## 3. Data Privacy & Compliance
- No ad/analytics tracking SDKs or cookies.
- Users can request full account/data deletion in-app (`DisputeCategory.OTHER` ticket) or via `fireandwin8@gmail.com`.
- Rules tested with `firestore.test.js` on Firestore Emulator port `8085`.
