package com.example.ai

import com.example.data.model.AppConfig
import com.example.data.model.DisputeTicket
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserDeviceInfo
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.components.NewCustomRoomParams

data class AutoPilotDecision(
    val summaryText: String,
    val suggestedConfig: AppConfig? = null,
    val suggestedRoom: NewCustomRoomParams? = null,
    val multiAccountDeviceCount: Int = 0
)

/**
 * Deterministic autonomous growth engine driven by live Firestore metrics.
 * Works immediately even when cloud AI / App Check is temporarily unavailable.
 */
object AiCeoAutoPilot {
    fun evaluate(
        snapshot: Fire8HealthSnapshot,
        appConfig: AppConfig,
        users: List<UserProfile>,
        devices: List<UserDeviceInfo>,
        tournaments: List<Tournament>,
        transactions: List<WalletTransaction>,
        disputes: List<DisputeTicket>,
        preferNepali: Boolean
    ): AutoPilotDecision {
        val deviceClusters = devices
            .filter { it.deviceHash.isNotBlank() }
            .groupBy { it.deviceHash }
            .filter { it.value.size > 1 }
        val flaggedAccounts = deviceClusters.values.sumOf { it.size }

        val openFullMap = tournaments.count {
            it.parsedMode == TournamentMode.FULL_MAP &&
                it.parsedStatus != TournamentStatus.CANCELLED &&
                it.parsedStatus != TournamentStatus.COMPLETED
        }
        val missingRoomCreds = tournaments.count {
            it.parsedStatus == TournamentStatus.UPCOMING &&
                !it.roomRevealed &&
                it.joinedCount >= 2L
        }
        val pendingDeposits = transactions.count {
            it.parsedType == TransactionType.DEPOSIT && it.parsedStatus == TransactionStatus.PENDING
        }
        val pendingWithdrawals = transactions.count {
            it.parsedType == TransactionType.WITHDRAWAL && it.parsedStatus == TransactionStatus.PENDING
        }

        val actions = mutableListOf<String>()
        var nextConfig: AppConfig? = null
        var roomToCreate: NewCustomRoomParams? = null

        // 1. Safe referral growth nudge when active players are small and referral bonus is very low
        if (users.size < 100 && appConfig.referralBonus in 0L..9L && snapshot.allTimeProfit >= 0L) {
            nextConfig = appConfig.copy(referralBonus = 10L)
            actions.add(
                if (preferNepali) "रेफरल बोनस ₹${appConfig.referralBonus} बाट सुरक्षित रूपमा ₹10 बढाउने प्रस्ताव लागू गरियो।"
                else "Recommended/applied safe referral bonus bump from ₹${appConfig.referralBonus} to ₹10."
            )
        }

        // 2. Auto-prepare peak-time custom room when no Full Map room is open
        if (openFullMap == 0) {
            roomToCreate = NewCustomRoomParams(
                title = "Auto Peak Bermuda",
                mode = TournamentMode.FULL_MAP,
                mapName = "Bermuda",
                teamType = "SOLO",
                entryFee = 30L,
                perKillReward = 10L,
                commissionPercent = 20L,
                winningPrize = 400L,
                maxSlots = 48L,
                scheduledTimeText = "Today 8:00 PM NPT",
                rulesSummary = "Mobile only. No hacks/teaming. Join with registered IGN & UID."
            )
            actions.add(
                if (preferNepali) "कुनै Full Map कोठा खुला नभएकोले साँझ ८ बजेको 'Auto Peak Bermuda' (₹30) कोठा बनाउने निर्णय।"
                else "No open Full Map room detected — auto-drafted 'Auto Peak Bermuda' (₹30, 8:00 PM NPT)."
            )
        }

        if (missingRoomCreds > 0) {
            actions.add(
                if (preferNepali) "$missingRoomCreds कोठामा खेलाडी जोडिए पनि Room ID/Password हाल्न बाँकी छ।"
                else "$missingRoomCreds match(es) have players joined but still need Room ID/Password."
            )
        }

        if (deviceClusters.isNotEmpty()) {
            actions.add(
                if (preferNepali) "चेतावनी: ${deviceClusters.size} फोनमा एकभन्दा बढी ID ($flaggedAccounts खाता) भेटिए — Users ट्याबमा जाँच गर्नुहोस्।"
                else "Fraud Alert: ${deviceClusters.size} device(s) have multiple accounts ($flaggedAccounts total IDs) — review in Users tab."
            )
        }

        if (pendingDeposits > 0 || pendingWithdrawals > 0) {
            actions.add(
                if (preferNepali) "छिटो ग्रोथका लागि $pendingDeposits डिपोजिट र $pendingWithdrawals विथड्रअल छिटो स्वीकृत गर्नुहोस्।"
                else "Approve $pendingDeposits pending deposit(s) & $pendingWithdrawals withdrawal(s) to keep trust high."
            )
        }

        if (actions.isEmpty()) {
            actions.add(
                if (preferNepali) "एपको अवस्था स्थिर छ। आज साँझ प्रिमियम Clash Squad म्याच थप्दा नाफा बढ्छ।"
                else "Operations look healthy. Add an evening Clash Squad lobby to boost daily margin."
            )
        }

        val header = if (preferNepali) {
            "Auto-Pilot रिपोर्ट (${snapshot.todayKey}): आजको नाफा/घाटा ₹${snapshot.todayProfit}, कुल नाफा ₹${snapshot.allTimeProfit}, तलबपछि ₹${snapshot.netProfitAfterPayroll}।"
        } else {
            "Auto-Pilot (${snapshot.todayKey}): Today P&L ₹${snapshot.todayProfit}, All-time ₹${snapshot.allTimeProfit}, Net after payroll ₹${snapshot.netProfitAfterPayroll}."
        }

        val summary = buildString {
            appendLine(header)
            actions.forEachIndexed { idx, line ->
                appendLine("${idx + 1}. $line")
            }
        }.trim()

        return AutoPilotDecision(
            summaryText = summary,
            suggestedConfig = nextConfig,
            suggestedRoom = roomToCreate,
            multiAccountDeviceCount = deviceClusters.size
        )
    }
}
