package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val key: String, val label: String) {
    USER("user", "Player"),
    STAFF("staff", "Staff"),
    ADMIN("admin", "Admin");

    companion object {
        fun from(raw: String?): UserRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: USER
    }
}

enum class TournamentMode(val key: String, val displayName: String) {
    FULL_MAP("FULL_MAP", "Full Map"),
    CLASH_SQUAD("CLASH_SQUAD", "Clash Squad");

    companion object {
        fun from(raw: String?): TournamentMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: FULL_MAP
    }
}

enum class TournamentStatus(val key: String, val displayName: String) {
    UPCOMING("UPCOMING", "Upcoming"),
    LIVE("LIVE", "Live"),
    COMPLETED("COMPLETED", "Completed"),
    CANCELLED("CANCELLED", "Cancelled");

    companion object {
        fun from(raw: String?): TournamentStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: UPCOMING
    }
}

enum class TransactionType(val key: String, val label: String) {
    DEPOSIT("DEPOSIT", "Deposit"),
    WITHDRAWAL("WITHDRAWAL", "Withdrawal"),
    ENTRY_FEE("ENTRY_FEE", "Entry Fee"),
    WINNING("WINNING", "Match Winning"),
    REFUND("REFUND", "Match Refund"),
    PENALTY("PENALTY", "Penalty Deduction"),
    REFERRAL_BONUS("REFERRAL_BONUS", "Referral Bonus");

    companion object {
        fun from(raw: String?): TransactionType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: DEPOSIT
    }
}

enum class TransactionStatus(val key: String, val label: String) {
    PENDING("PENDING", "Pending"),
    APPROVED("APPROVED", "Approved"),
    REJECTED("REJECTED", "Rejected"),
    COMPLETED("COMPLETED", "Completed");

    companion object {
        fun from(raw: String?): TransactionStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val inGameName: String = "",
    val ffUid: String = "",
    val role: String = "user",
    val walletBalance: Long = 0L,
    val winningBalance: Long = 0L,
    val totalKills: Long = 0L,
    val matchesPlayed: Long = 0L,
    val totalEarnings: Long = 0L,
    val banned: Boolean = false,
    val banStrikes: Long = 0L,
    val banType: String = "",
    val banUntil: Timestamp? = null,
    val banReason: String = "",
    val lastRefundTourId: String = "",
    val lastWinTourId: String = "",
    val agreementAccepted: Boolean = false,
    val agreementVersion: String = "",
    val agreementSignatureType: String = "",
    val agreementSignatureName: String = "",
    val agreementSignatureData: String = "",
    val agreementAcceptedAt: Timestamp? = null,
    val referralCode: String = "",
    val referredByUid: String = "",
    val referredByCode: String = "",
    val referralCount: Long = 0L,
    val referralEarnings: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalCombinedBalance: Long get() = walletBalance + winningBalance
    val parsedRole: UserRole get() = UserRole.from(role)
    val hasCompleteGameIdentity: Boolean get() = inGameName.trim().length >= 2 && ffUid.trim().length >= 4
    val effectiveReferralCode: String
        get() = referralCode.trim().uppercase().takeIf { it.length >= 6 }
            ?: generateReferralCode(userId.ifBlank { id })
    val hasRedeemedReferral: Boolean
        get() = referredByUid.isNotBlank() || referredByCode.isNotBlank()

    val isTemporaryBan: Boolean
        get() = banned && banType.equals("TEMPORARY", ignoreCase = true)

    val isPermanentBan: Boolean
        get() = banned && !isTemporaryBan

    fun isTemporaryBanActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!isTemporaryBan) return false
        val untilMs = banUntil?.toDate()?.time ?: return true
        return nowMillis < untilMs
    }

    fun isEffectivelyBanned(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!banned) return false
        return if (isTemporaryBan) isTemporaryBanActive(nowMillis) else true
    }

    fun remainingBanMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        if (!isTemporaryBanActive(nowMillis)) return 0L
        val untilMs = banUntil?.toDate()?.time ?: return 0L
        return (untilMs - nowMillis).coerceAtLeast(0L)
    }

    companion object {
        const val TEMP_BAN_DURATION_MILLIS: Long = 24L * 60L * 60L * 1000L
        const val CURRENT_AGREEMENT_VERSION: String = "1.1"

        fun generateReferralCode(uid: String): String {
            val cleaned = uid.filter { it.isLetterOrDigit() }.uppercase()
            if (cleaned.isEmpty()) return "F8-000000"
            var hash = 7L
            cleaned.forEach { ch -> hash = hash * 31L + ch.code }
            val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val sb = StringBuilder("F8-")
            var v = kotlin.math.abs(hash)
            repeat(6) {
                sb.append(alphabet[(v % alphabet.length).toInt()])
                v = v / alphabet.length + (cleaned[it % cleaned.length].code)
            }
            return sb.toString()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    val perKillReward: Long = 25L,
    val commissionPercent: Long = 20L,
    val minDeposit: Long = 30L,
    val maxDeposit: Long = 10000L,
    val minWithdrawal: Long = 200L,
    val maxWithdrawal: Long = 10000L,
    val dailyWithdrawalLimit: Long = 2L,
    val referralBonus: Long = 5L,
    val upiId: String = "9800000000",
    val upiDisplayName: String = "Fire8 Esports",
    val esewaId: String = "9800000000",
    val esewaAccountName: String = "Fire8 Esports",
    val esewaQrBase64: String = "",
    val bankName: String = "",
    val bankAccountName: String = "",
    val bankAccountNumber: String = "",
    val bankBranch: String = "",
    val bankQrBase64: String = "",
    val supportEmail: String = DEFAULT_SUPPORT_EMAIL,
    val announcement: String = "Fire8 Full Map & Clash Squad Custom Rooms • Fast eSewa Payouts",
    val fairPlayPolicy: String = DefaultPolicies.FAIR_PLAY,
    val roomRulesPolicy: String = DefaultPolicies.ROOM_RULES,
    val commissionPolicy: String = DefaultPolicies.COMMISSION,
    val walletPolicy: String = DefaultPolicies.WALLET,
    val refundPolicy: String = DefaultPolicies.REFUND,
    val privacyPolicy: String = DefaultPolicies.PRIVACY,
    val updateEnabled: Boolean = false,
    val latestVersionCode: Long = 7L,
    val latestVersionName: String = "1.6",
    val updateForceRequired: Boolean = true,
    val updateDownloadUrl: String = "",
    val updateMessage: String = "In-app APK updates with live progress, HD proof screenshot uploads, native startup permissions, and Staff/Admin panel fixes.",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveEsewaId: String get() = esewaId.ifBlank { upiId }
    val effectiveEsewaName: String get() = esewaAccountName.ifBlank { upiDisplayName }
    val effectiveMaxDeposit: Long get() = maxOf(minDeposit, maxDeposit.takeIf { it > 0L } ?: 10000L)
    val effectiveMaxWithdrawal: Long get() = maxOf(minWithdrawal, maxWithdrawal.takeIf { it > 0L } ?: 10000L)
    val effectiveDailyWithdrawalLimit: Long get() = dailyWithdrawalLimit.coerceIn(1L, 20L)
    val hasBankDepositConfigured: Boolean
        get() = (bankName.isNotBlank() && bankAccountNumber.isNotBlank()) || bankQrBase64.isNotBlank()

    val notificationVersionKey: String
        get() = "${latestVersionCode}_${latestVersionName.trim()}_${normalizedUpdateDownloadUrl.hashCode()}_${updatedAt?.seconds ?: 0L}"

    val normalizedUpdateDownloadUrl: String
        get() {
            val cleaned = updateDownloadUrl.trim().trim('"', '\'')
            if (cleaned.isEmpty()) return ""
            val lower = cleaned.lowercase()
            val withScheme = if (lower.startsWith("https://") || lower.startsWith("http://")) {
                cleaned
            } else if (cleaned.contains(".") && !cleaned.contains(" ")) {
                "https://$cleaned"
            } else {
                cleaned
            }
            // Rewrite common sharing links into direct APK download links
            val gDriveMatch = Regex("drive\\.google\\.com/file/d/([a-zA-Z0-9_-]+)").find(withScheme)
            if (gDriveMatch != null) {
                val fileId = gDriveMatch.groupValues[1]
                return "https://drive.google.com/uc?export=download&confirm=t&id=$fileId"
            }
            if (withScheme.contains("dropbox.com", ignoreCase = true) && withScheme.contains("dl=0")) {
                return withScheme.replace("dl=0", "dl=1")
            }
            return withScheme
        }

    val hasValidUpdateUrl: Boolean
        get() {
            val u = normalizedUpdateDownloadUrl.lowercase()
            return (u.startsWith("https://") || u.startsWith("http://")) && u.contains(".")
        }

    fun isUpdateAvailableFor(installedVersionCode: Long, installedVersionName: String): Boolean {
        if (!updateEnabled || !hasValidUpdateUrl) return false
        if (latestVersionCode > installedVersionCode) return true
        return compareVersionNames(latestVersionName, installedVersionName) > 0
    }

    companion object {
        const val OFFICIAL_APK_URL = "https://github.com/Abhijit-ML-Ai/e.g.-fire8-app/releases/download/latest/Fire8.apk"
        const val DEFAULT_SUPPORT_EMAIL = "fireandwin8@gmail.com"
        const val WELCOME_BONUS_AMOUNT = 5L
        const val DEFAULT_REFERRAL_BONUS_AMOUNT = 5L

        fun compareVersionNames(remote: String, local: String): Int {
            fun parseSegments(raw: String): List<Long> {
                val stripped = raw.trim().removePrefix("v").removePrefix("V")
                if (stripped.isEmpty()) return emptyList()
                return stripped.split('.', '-', '_')
                    .mapNotNull { part -> part.takeWhile { it.isDigit() }.toLongOrNull() }
            }
            val r = parseSegments(remote)
            val l = parseSegments(local)
            if (r.isEmpty() || l.isEmpty()) return 0
            val maxLen = maxOf(r.size, l.size)
            for (i in 0 until maxLen) {
                val rv = r.getOrElse(i) { 0L }
                val lv = l.getOrElse(i) { 0L }
                if (rv != lv) return rv.compareTo(lv)
            }
            return 0
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = "FULL_MAP",
    val mapName: String = "Bermuda",
    val teamType: String = "SOLO",
    val entryFee: Long = 50L,
    val perKillReward: Long = 25L,
    val commissionPercent: Long = 20L,
    val winningPrize: Long = 400L,
    val maxSlots: Long = 48L,
    val joinedCount: Long = 0L,
    val status: String = "UPCOMING",
    val scheduledTimeText: String = "",
    val roomRevealed: Boolean = false,
    val rulesSummary: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    val creatorRole: String = "staff",
    val csRounds: Long = 13L,
    val csDefaultCoin: Long = 1500L,
    val csLimitedAmmo: Boolean = false,
    val csCharacterSkill: Boolean = true,
    val csGunAttributes: Boolean = true,
    val csFallDamage: Boolean = true,
    val csAirdrop: Boolean = false,
    val csHeadshotOnly: Boolean = false,
    val csAllGuns: Boolean = true,
    val csAllowedGuns: List<String> = FreeFireWeapons.ALL_GUNS,
    val winnerUserId: String = "",
    val loserUserId: String = "",
    val resultDisputed: Boolean = false,
    val slotSheet: Map<String, String> = emptyMap(),
    val opponentJoinedAt: Timestamp? = null,
    val cancelledAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun bookedIgnForSlot(slot: Int): String? =
        slotSheet[slot.toString()]?.trim()?.takeIf { it.isNotBlank() }
    val parsedMode: TournamentMode get() = TournamentMode.from(mode)
    val parsedStatus: TournamentStatus get() = TournamentStatus.from(status)
    val grossMaxPool: Long get() = entryFee * maxSlots
    val grossCurrentPool: Long get() = entryFee * joinedCount
    val baseCommissionAmount: Long get() = computeClashSquadCommission(entryFee, commissionPercent)
    val baseWinnerPrizeAfterCommission: Long get() = computeClashSquadWinnerPrize(entryFee, commissionPercent)
    val platformCommissionFromMax: Long get() = (grossMaxPool * commissionPercent) / 100L
    val netPoolFromMax: Long get() = grossMaxPool - platformCommissionFromMax
    val seatsLeft: Long get() = (maxSlots - joinedCount).coerceAtLeast(0L)
    val isUserCreated: Boolean get() = creatorRole == "user"
    val supportsSelfResultSubmission: Boolean
        get() = parsedMode == TournamentMode.CLASH_SQUAD
    val effectiveAllowedGuns: List<String>
        get() = if (csAllGuns || csAllowedGuns.isEmpty()) FreeFireWeapons.ALL_GUNS else csAllowedGuns

    val hasParticipantAndCredentials: Boolean
        get() = joinedCount >= 2L && roomRevealed

    val isWaitingForJoiner: Boolean
        get() = isUserCreated &&
            parsedMode == TournamentMode.CLASH_SQUAD &&
            parsedStatus == TournamentStatus.UPCOMING &&
            joinedCount < 2L

    val isWaitingForHostCredentials: Boolean
        get() = isUserCreated &&
            parsedMode == TournamentMode.CLASH_SQUAD &&
            parsedStatus == TournamentStatus.UPCOMING &&
            joinedCount >= 2L &&
            !roomRevealed

    val isTimerStopped: Boolean
        get() = !isUserCreated ||
            parsedMode != TournamentMode.CLASH_SQUAD ||
            parsedStatus != TournamentStatus.UPCOMING ||
            hasParticipantAndCredentials

    private fun timerAnchorMillis(): Long? = if (joinedCount >= 2L) {
        (opponentJoinedAt ?: updatedAt ?: createdAt)?.toDate()?.time
    } else {
        createdAt?.toDate()?.time
    }

    fun remainingAutoCloseMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        if (isTimerStopped) return -1L
        val anchorMs = timerAnchorMillis() ?: return CS_AUTO_CLOSE_MILLIS
        return (CS_AUTO_CLOSE_MILLIS - (nowMillis - anchorMs)).coerceAtLeast(0L)
    }

    fun isAutoCloseExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isTimerStopped) return false
        val anchorMs = timerAnchorMillis() ?: return false
        return (nowMillis - anchorMs) >= CS_AUTO_CLOSE_MILLIS
    }

    fun isCancelledExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (parsedStatus != TournamentStatus.CANCELLED) return false
        val refTimeMs = cancelledAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: return false
        return (nowMillis - refTimeMs) >= 120_000L
    }

    companion object {
        const val CS_AUTO_CLOSE_MILLIS = 600_000L // 10 minutes

        fun recommendedFullMapSlots(teamType: String): Long = when (teamType.trim().uppercase()) {
            "SOLO", "1V1" -> 48L
            "DUO", "2V2" -> 24L
            "TRIO", "3V3" -> 16L
            "SQUAD", "4V4" -> 12L
            else -> 48L
        }

        fun fullMapUnitLabel(teamType: String): String = when (teamType.trim().uppercase()) {
            "DUO", "2V2" -> "Place"
            "TRIO", "3V3", "SQUAD", "4V4" -> "Team"
            else -> "Slot"
        }

        fun fullMapFormatDescription(teamType: String): String = when (teamType.trim().uppercase()) {
            "DUO", "2V2" -> "24 Places (24 Duo teams × 2 = 48 players)"
            "TRIO", "3V3" -> "16 Teams (16 Trio teams × 3 = 48 players)"
            "SQUAD", "4V4" -> "12 Teams (12 Squad teams × 4 = 48 players)"
            else -> "48 Places (48 Solo players, Free Fire standard)"
        }

        fun computeClashSquadCommission(entryFee: Long, commissionPercent: Long = 20L): Long =
            (entryFee.coerceAtLeast(0L) * commissionPercent.coerceIn(0L, 50L)) / 100L

        fun computeClashSquadWinnerPrize(entryFee: Long, commissionPercent: Long = 20L): Long {
            val cleanEntry = entryFee.coerceAtLeast(0L)
            if (cleanEntry <= 0L) return 0L
            val twoSidePool = cleanEntry * 2L
            val comm = computeClashSquadCommission(cleanEntry, commissionPercent)
            return (twoSidePool - comm).coerceAtLeast(0L)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class StaffEmailGrant(
    @DocumentId val id: String = "",
    val email: String = "",
    val label: String = "",
    val grantedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object FreeFireWeapons {
    val ALL_GUNS: List<String> = listOf(
        // Shotguns
        "M1887", "M1014", "MAG-7", "SPAS12", "Trogon", "Charge Buster",
        // SMGs
        "MP40", "UMP", "MP5", "P90", "Vector", "Thompson", "MAC10", "Bizon",
        // Assault Rifles
        "AK47", "M4A1", "SCAR", "Groza", "XM8", "FAMAS", "AUG", "G36", "PARAFAL", "Kingfisher",
        // Marksman & Snipers
        "Woodpecker", "AC80", "SKS", "SVD", "AWM", "M82B", "Kar98k", "M24",
        // Pistols & Support
        "Desert Eagle", "M500", "USP", "G18", "M1873", "Mini Uzi",
        // Utility & Throwables
        "Gloo Wall", "Grenade", "Flashbang", "Smoke"
    )

    val ONE_TAP_PRESET: List<String> = listOf(
        "M1887", "Desert Eagle", "Woodpecker", "AC80", "AWM", "Gloo Wall"
    )

    val SMG_SHOTGUN_PRESET: List<String> = listOf(
        "M1887", "M1014", "MP40", "UMP", "Thompson", "Desert Eagle", "Gloo Wall"
    )

    val AR_GUNS: List<String> = listOf(
        "AK47", "M4A1", "SCAR", "Groza", "XM8", "FAMAS", "AUG", "G36", "PARAFAL", "Kingfisher"
    )
    val SMG_GUNS: List<String> = listOf(
        "MP40", "UMP", "MP5", "P90", "Vector", "Thompson", "MAC10", "Bizon"
    )
    val SHOTGUN_GUNS: List<String> = listOf(
        "M1887", "M1014", "MAG-7", "SPAS12", "Trogon", "Charge Buster"
    )
    val SNIPER_GUNS: List<String> = listOf(
        "Woodpecker", "AC80", "SKS", "SVD", "AWM", "M82B", "Kar98k", "M24"
    )
    val PISTOL_GUNS: List<String> = listOf(
        "Desert Eagle", "M500", "USP", "G18", "M1873", "Mini Uzi"
    )
    val MELEE_UTILITY: List<String> = listOf(
        "Gloo Wall", "Grenade", "Flashbang", "Smoke"
    )

    val CATEGORY_MAP: Map<String, List<String>> = linkedMapOf(
        "AR" to AR_GUNS,
        "SMG" to SMG_GUNS,
        "Shotgun" to SHOTGUN_GUNS,
        "Sniper" to SNIPER_GUNS,
        "Pistol" to PISTOL_GUNS,
        "Melee" to MELEE_UTILITY
    )
}

@Keep
@IgnoreExtraProperties
data class RoomCredentials(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val note: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Registration(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = "FULL_MAP",
    val userId: String = "",
    val inGameName: String = "",
    val ffUid: String = "",
    val slotNumber: Long = 1L,
    val entryPaid: Long = 0L,
    val kills: Long = 0L,
    val killReward: Long = 0L,
    val placementBonus: Long = 0L,
    val totalPayout: Long = 0L,
    val settled: Boolean = false,
    val matchResultClaim: String = "",
    val winningScreenshotBase64: String = "",
    val historyScreenshotBase64: String = "",
    val screenshotNote: String = "",
    val screenshotSubmittedAt: Timestamp? = null,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedMode: TournamentMode get() = TournamentMode.from(mode)
    val hasAnyProof: Boolean get() = winningScreenshotBase64.isNotBlank() || historyScreenshotBase64.isNotBlank()
    val hasWinningScreenshot: Boolean get() = winningScreenshotBase64.isNotBlank() && historyScreenshotBase64.isNotBlank()
    val hasWonClaim: Boolean get() = matchResultClaim == "WON" && hasWinningScreenshot
    val hasLostClaim: Boolean get() = matchResultClaim == "LOST"
    val hasSubmittedResult: Boolean get() = hasLostClaim || hasWinningScreenshot
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val inGameName: String = "",
    val ffUid: String = "",
    val type: String = "DEPOSIT",
    val amount: Long = 0L,
    val status: String = "PENDING",
    val upiId: String? = null,
    val esewaId: String? = null,
    val esewaName: String? = null,
    val paymentMethod: String = "ESEWA",
    val utrNumber: String? = null,
    val proofScreenshotBase64: String = "",
    val tournamentId: String? = null,
    val note: String = "",
    val processedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: TransactionType get() = TransactionType.from(type)
    val parsedStatus: TransactionStatus get() = TransactionStatus.from(status)
    val effectiveEsewaId: String? get() = esewaId?.takeIf { it.isNotBlank() } ?: upiId?.takeIf { it.isNotBlank() }
    val isBankTransfer: Boolean get() = paymentMethod.equals("BANK", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class CompletedMatch(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = "FULL_MAP",
    val mapName: String = "Bermuda",
    val teamType: String = "SOLO",
    val entryFee: Long = 0L,
    val winningPrize: Long = 0L,
    val totalDistributed: Long = 0L,
    val joinedCount: Long = 0L,
    val winnerUserId: String = "",
    val winnerName: String = "",
    val loserUserId: String = "",
    val winnersSummary: String = "",
    val participantIds: List<String> = emptyList(),
    val playerPaid: Map<String, Long> = emptyMap(),
    val playerPayouts: Map<String, Long> = emptyMap(),
    @ServerTimestamp val completedAt: Timestamp? = null
) {
    val parsedMode: TournamentMode get() = TournamentMode.from(mode)

    fun paidAmountFor(userId: String): Long =
        (playerPaid[userId] ?: entryFee).coerceAtLeast(0L)

    fun wonAmountFor(userId: String): Long =
        (playerPayouts[userId] ?: if (winnerUserId == userId) winningPrize else 0L).coerceAtLeast(0L)
}

object DefaultPolicies {
    const val FAIR_PLAY =
        "1. Zero tolerance for hacks, scripts, panel tools, GFX aim assists, or modified APKs.\n" +
        "2. Teaming in Solo/Duo or stream-sniping results in instant disqualification and prize forfeiture.\n" +
        "3. Mobile players only unless a match explicitly allows emulators.\n" +
        "4. Fake Screenshot Penalty (2-Strike Ban): Clash Squad winners must submit 2 genuine screenshots (Victory scoreboard + Game History). 1st fake claim = 24-Hour Temporary Ban + Wallet Deduction; 2nd fake claim = Permanent BAN + Wallet Deduction."

    const val ROOM_RULES =
        "1. Full Map rooms are created by Admin/Staff and verified/paid manually (no I Won/I Lost buttons). User-created Clash Squad (1v1/2v2/3v3/4v4) uses compulsory 'I Won' / 'I Lost' verification.\n" +
        "2. Two-Phase 10-Min CS Timer: Timer 1 (10m) waits for an opponent to join. Once joined, Room ID/Password sharing unlocks for the Host and Timer 2 (10m) restarts for sharing credentials. If either 10-min phase expires, the room closes and refunds automatically. Once ID/Password is public, the timer stops and the room goes LIVE.\n" +
        "3. Players must join using the exact Free Fire IGN & UID registered in their Fire8 profile.\n" +
        "4. Once all winner coins are distributed, the active room is deleted from the app and saved permanently in Completed Matches."

    const val COMMISSION =
        "1. Full Map matches are checked manually by Staff/Admin to distribute kill rewards and Booyah winner prizes before archiving to Completed.\n" +
        "2. Clash Squad winner prizes combine both players' entry pool minus platform fees automatically (e.g. ₹50 entry -> ₹90 Winner Prize).\n" +
        "3. In Clash Squad, after Room ID & Password is public: Winner taps 'I Won' + uploads 2 proofs and Loser taps 'I Lost' -> prize credits automatically and the match moves to Completed.\n" +
        "4. If BOTH players choose 'I Won', Staff checks proofs within 10 minutes, credits the true winner, issues a 1st-strike Temp Ban or 2nd-strike Permanent Ban + wallet penalty to the fake claimant, and archives the match to Completed."

    const val WALLET =
        "1. Deposits require scanning the Admin's eSewa QR code and submitting your eSewa transaction reference.\n" +
        "2. Submitting fake deposit references or fake winning screenshots leads to wallet deduction and temporary (1st strike) or permanent (2nd strike) account ban.\n" +
        "3. Withdrawals are processed exclusively from Winning Cash to your verified eSewa ID & Account Name.\n" +
        "4. Play Cash (Deposits) can only be used for tournament entry fees; Winnings are withdrawable."

    const val REFUND =
        "1. If a user Clash Squad room fails to find an opponent in 10 mins, or the Host fails to share Room ID/Password within 10 mins after an opponent joins, 100% of entry coins are refunded and removed under 2 minutes.\n" +
        "2. No refunds are issued once a player joins and Room ID/Password are shared before start.\n" +
        "3. Fake winning proof forfeits prize claims and incurs wallet deduction + Temp Ban (1st) / Permanent Ban (2nd)."

    const val PRIVACY =
        "1. Fire8 authenticates securely using Google Sign-In (Gmail) via Jetpack Credential Manager after accepting and signing our Terms & Privacy Policy.\n" +
        "2. Data Minimization: We collect only what is needed to run tournaments — your Free Fire IGN, FF UID, Gmail, referral code, wallet records, and optional match/dispute screenshots.\n" +
        "3. Local Storage (No Cookies): Fire8 is a native Android app and does not use browser cookies. Device storage is used only for essential app state (signed agreement copy, music mute preference, notification de-duplication, and cleared history view).\n" +
        "4. No Tracking Analytics or Ads: Fire8 does not run advertising SDKs or behavioral analytics tracking.\n" +
        "5. Third-Party Services: Fire8 uses Google Sign-In, Firebase Authentication, and Cloud Firestore. Payments are manually verified via eSewa / bank transfer.\n" +
        "6. Referral & Dispute Terms: Each player receives a unique referral code; self-referrals or fake accounts result in bonus reversal and suspension. Disputes may be submitted inside Profile or Matches.\n" +
        "7. Only one account per player and device is permitted."

    const val LEGAL_DISCLOSURES =
        "1. Operator Contact & Data Requests: For account deletion, data export, or legal inquiries, email our official operator address (fireandwin8@gmail.com) from your linked Gmail.\n" +
        "2. Eligibility & Local Laws (18+): Players must be at least 18 years old (or the age of majority in their jurisdiction) and confirm that participating in skill-based entry-fee tournaments is permitted under local laws.\n" +
        "3. Independent Platform Notice: Fire8 is an independent esports tournament app and is not affiliated with, endorsed by, or sponsored by Garena International or Free Fire.\n" +
        "4. No Guaranteed Earnings: Match outcomes depend on player skill and fair play. Fire8 makes no guarantee of winnings or income.\n" +
        "5. Asset & Trademark Rights: All third-party game names and trademarks belong to their respective owners. Players may only upload screenshots and payment proofs they own."
}

enum class DisputeCategory(val key: String, val label: String) {
    MATCH_RESULT("MATCH_RESULT", "Match Result / Cheat"),
    ROOM_ISSUE("ROOM_ISSUE", "Room ID / Host Issue"),
    WALLET_DEPOSIT("WALLET_DEPOSIT", "Deposit / eSewa"),
    WITHDRAWAL("WITHDRAWAL", "Withdrawal Delay"),
    BAN_APPEAL("BAN_APPEAL", "Ban Appeal"),
    REFERRAL("REFERRAL", "Referral Bonus"),
    OTHER("OTHER", "Other Issue");

    companion object {
        fun from(raw: String?): DisputeCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MATCH_RESULT
    }
}

enum class DisputeStatus(val key: String, val label: String) {
    OPEN("OPEN", "Open"),
    IN_REVIEW("IN_REVIEW", "In Review"),
    RESOLVED("RESOLVED", "Resolved"),
    REJECTED("REJECTED", "Rejected");

    companion object {
        fun from(raw: String?): DisputeStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class DisputeTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val inGameName: String = "",
    val ffUid: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val category: String = DisputeCategory.MATCH_RESULT.key,
    val subject: String = "",
    val description: String = "",
    val proofScreenshotBase64: String = "",
    val status: String = DisputeStatus.OPEN.key,
    val adminResponse: String = "",
    val resolvedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: DisputeCategory get() = DisputeCategory.from(category)
    val parsedStatus: DisputeStatus get() = DisputeStatus.from(status)
    val hasProof: Boolean get() = proofScreenshotBase64.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referrerCode: String = "",
    val referredUid: String = "",
    val referredName: String = "",
    val bonusAmount: Long = 0L,
    val status: String = "CREDITED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralCodeLookup(
    @DocumentId val id: String = "",
    val code: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAlert(
    @DocumentId val id: String = "",
    val txId: String = "",
    val action: String = "",
    val txType: String = "",
    val amount: Long = 0L,
    val playerName: String = "",
    val playerEmail: String = "",
    val staffUid: String = "",
    val staffName: String = "",
    val staffEmail: String = "",
    val note: String = "",
    val readByAdmin: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class AiEmployeeSpecialty(val key: String, val label: String) {
    ROOM_MANAGER("ROOM_MANAGER", "Custom Room Staff"),
    GROWTH("GROWTH", "Growth & Virality"),
    BUG_FIX("BUG_FIX", "Bug & QA Fixer"),
    PROOF_AUDIT("PROOF_AUDIT", "Proof Auditor"),
    SUPPORT("SUPPORT", "Support Lead"),
    FINANCE("FINANCE", "Revenue & Wallet"),
    RETENTION("RETENTION", "Player Retention"),
    CUSTOM("CUSTOM", "Custom Role");

    companion object {
        fun from(raw: String?): AiEmployeeSpecialty =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: CUSTOM
    }
}

@Keep
@IgnoreExtraProperties
data class AiEmployee(
    @DocumentId val id: String = "",
    val name: String = "",
    val roleTitle: String = "",
    val specialty: String = AiEmployeeSpecialty.GROWTH.key,
    val instructions: String = "",
    val lastReport: String = "",
    val status: String = "ACTIVE",
    val monthlySalary: Long = 0L,
    val totalPaid: Long = 0L,
    val lastPaidMonth: String = "",
    val lastPaidAt: Timestamp? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedSpecialty: AiEmployeeSpecialty get() = AiEmployeeSpecialty.from(specialty)
    val isActive: Boolean get() = status.equals("ACTIVE", ignoreCase = true)
    fun isPaidForMonth(monthKey: String): Boolean = lastPaidMonth == monthKey && monthlySalary > 0L
}

@Keep
@IgnoreExtraProperties
data class AiCeoPayroll(
    @DocumentId val id: String = "ceo",
    val ceoMonthlySalary: Long = 15000L,
    val totalCeoPaid: Long = 0L,
    val lastCeoPaidMonth: String = "",
    val lastCeoPaidAt: Timestamp? = null,
    val dailyBriefingEnabled: Boolean = true,
    val lastBriefingDate: String = "",
    val lastBriefingText: String = "",
    val preferredLanguage: String = "ne",
    val autoPilotEnabled: Boolean = true,
    val lastAutoPilotDate: String = "",
    val lastAutoPilotSummary: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isNepali: Boolean get() = !preferredLanguage.equals("en", ignoreCase = true)
    fun isCeoPaidForMonth(monthKey: String): Boolean = lastCeoPaidMonth == monthKey && ceoMonthlySalary > 0L
}

@Keep
@IgnoreExtraProperties
data class UserDeviceInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceHash: String = "",
    val deviceBrand: String = "",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val countryCode: String = "",
    val countryName: String = "",
    val timezone: String = "",
    val localeTag: String = "",
    val appVersion: String = "",
    @ServerTimestamp val lastSeenAt: Timestamp? = null
) {
    val deviceSummary: String
        get() = listOf(deviceBrand, deviceModel).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Unknown Device" } +
            if (androidVersion.isNotBlank()) " • Android $androidVersion" else ""

    val locationSummary: String
        get() {
            val country = when {
                countryName.isNotBlank() && countryCode.isNotBlank() -> "$countryName ($countryCode)"
                countryName.isNotBlank() -> countryName
                countryCode.isNotBlank() -> countryCode
                else -> "Unknown"
            }
            return if (timezone.isNotBlank()) "$country • $timezone" else country
        }
}



