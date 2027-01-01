package com.example.ai

import com.example.data.model.AiCeoPayroll
import com.example.data.model.AiEmployee
import com.example.data.model.AppConfig
import com.example.data.model.DisputeCategory
import com.example.data.model.DisputeStatus
import com.example.data.model.DisputeTicket
import com.example.data.model.Tournament
import com.example.data.model.TournamentStatus
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.util.DailyFinanceCalculator

enum class HealthSeverity { CRITICAL, WARNING, GROWTH }

enum class HealthJumpTarget { PROOFS, ISSUES, WALLET, USERS, SETUP }

data class HealthFinding(
    val id: String,
    val severity: HealthSeverity,
    val title: String,
    val detail: String,
    val actionLabel: String,
    val target: HealthJumpTarget
)

data class Fire8HealthSnapshot(
    val localScore: Int,
    val findings: List<HealthFinding>,
    val promptSummary: String,
    val todayKey: String,
    val monthKey: String,
    val todayDeposits: Long,
    val todayWithdrawals: Long,
    val todayProfit: Long,
    val yesterdayProfit: Long,
    val allTimeProfit: Long,
    val monthlyPayrollBudget: Long,
    val totalPayrollPaid: Long,
    val netProfitAfterPayroll: Long
)

object Fire8HealthScanner {

    fun isDeletionTicket(ticket: DisputeTicket): Boolean =
        ticket.subject.contains("Deletion", ignoreCase = true) ||
            ticket.description.contains("permanently delete", ignoreCase = true)

    fun scan(
        appConfig: AppConfig,
        users: List<UserProfile>,
        tournaments: List<Tournament>,
        transactions: List<WalletTransaction>,
        disputes: List<DisputeTicket>,
        aiEmployees: List<AiEmployee> = emptyList(),
        ceoPayroll: AiCeoPayroll = AiCeoPayroll(),
        nowMillis: Long = System.currentTimeMillis()
    ): Fire8HealthSnapshot {
        val findings = mutableListOf<HealthFinding>()
        var score = 100

        val totals = DailyFinanceCalculator.computeTotals(transactions)
        val daily = DailyFinanceCalculator.computeDailySummaries(transactions, nowMillis)
        val todaySummary = daily.firstOrNull { it.isToday }
        val yesterdaySummary = daily.firstOrNull { it.isYesterday }
        val todayKey = todaySummary?.dayKey ?: DailyFinanceCalculator.dayKeyForMillis(nowMillis)
        val monthKey = todayKey.take(7)

        val todayDeposits = todaySummary?.approvedDeposits ?: 0L
        val todayWithdrawals = todaySummary?.approvedWithdrawals ?: 0L
        val todayProfit = todaySummary?.profit ?: 0L
        val yesterdayProfit = yesterdaySummary?.profit ?: 0L
        val allTimeProfit = totals.totalProfit

        val activeEmployeeSalarySum = aiEmployees.filter { it.isActive }.sumOf { it.monthlySalary }
        val monthlyPayrollBudget = ceoPayroll.ceoMonthlySalary + activeEmployeeSalarySum
        val totalEmployeePaid = aiEmployees.sumOf { it.totalPaid }
        val totalPayrollPaid = ceoPayroll.totalCeoPaid + totalEmployeePaid
        val netProfitAfterPayroll = allTimeProfit - totalPayrollPaid

        val proofConflicts = tournaments.count { it.resultDisputed }
        val liveRooms = tournaments.count { it.parsedStatus == TournamentStatus.LIVE }
        val expiredCsRooms = tournaments.count { it.isAutoCloseExpired() }
        val openTickets = disputes.filter { it.parsedStatus == DisputeStatus.OPEN || it.parsedStatus == DisputeStatus.IN_REVIEW }
        val openRoomIssues = openTickets.count {
            !isDeletionTicket(it) && (it.parsedCategory == DisputeCategory.ROOM_ISSUE || it.parsedCategory == DisputeCategory.MATCH_RESULT)
        }
        val openWalletIssues = openTickets.count {
            !isDeletionTicket(it) && (it.parsedCategory == DisputeCategory.WALLET_DEPOSIT || it.parsedCategory == DisputeCategory.WITHDRAWAL || it.parsedCategory == DisputeCategory.REFERRAL)
        }
        val openDeletions = openTickets.count { isDeletionTicket(it) }
        val openOtherIssues = openTickets.count {
            !isDeletionTicket(it) && (it.parsedCategory == DisputeCategory.BAN_APPEAL || it.parsedCategory == DisputeCategory.OTHER)
        }
        val pendingDeposits = transactions.count { it.parsedType == TransactionType.DEPOSIT && it.parsedStatus == TransactionStatus.PENDING }
        val pendingWithdrawals = transactions.count { it.parsedType == TransactionType.WITHDRAWAL && it.parsedStatus == TransactionStatus.PENDING }
        val bannedUsers = users.count { it.isEffectivelyBanned() }
        val staffCount = users.count { it.role.equals("staff", ignoreCase = true) }

        if (proofConflicts > 0) {
            score -= (proofConflicts * 12).coerceAtMost(30)
            findings += HealthFinding(
                id = "proof_conflicts",
                severity = HealthSeverity.CRITICAL,
                title = "$proofConflicts match proof conflict(s) pending",
                detail = "Players claimed opposite outcomes. Review 5x zoom proofs quickly to keep trust high.",
                actionLabel = "Open Proofs",
                target = HealthJumpTarget.PROOFS
            )
        }

        if (expiredCsRooms > 0) {
            score -= (expiredCsRooms * 8).coerceAtMost(20)
            findings += HealthFinding(
                id = "expired_rooms",
                severity = HealthSeverity.CRITICAL,
                title = "$expiredCsRooms Clash Squad room(s) past 10-min timer",
                detail = "Stale expired rooms look buggy to players and lock their entry coins.",
                actionLabel = "Inspect Proofs",
                target = HealthJumpTarget.PROOFS
            )
        }

        if (openDeletions > 0) {
            score -= 8
            findings += HealthFinding(
                id = "deletion_requests",
                severity = HealthSeverity.WARNING,
                title = "$openDeletions account deletion request(s)",
                detail = "Process verified deletion requests promptly for Play compliance and user trust.",
                actionLabel = "Open Issues",
                target = HealthJumpTarget.ISSUES
            )
        }

        if (pendingDeposits + pendingWithdrawals > 0) {
            score -= ((pendingDeposits + pendingWithdrawals) * 4).coerceAtMost(20)
            findings += HealthFinding(
                id = "pending_wallet",
                severity = if (pendingWithdrawals > 0) HealthSeverity.CRITICAL else HealthSeverity.WARNING,
                title = "$pendingDeposits deposit(s) & $pendingWithdrawals withdrawal(s) waiting",
                detail = "Slow payouts are the #1 reason esports players churn to competitors.",
                actionLabel = "Open Wallet",
                target = HealthJumpTarget.WALLET
            )
        }

        val otherOpenCount = openRoomIssues + openWalletIssues + openOtherIssues
        if (otherOpenCount > 0) {
            score -= (otherOpenCount * 3).coerceAtMost(15)
            findings += HealthFinding(
                id = "open_issues",
                severity = HealthSeverity.WARNING,
                title = "$otherOpenCount custom issue ticket(s) open",
                detail = "Room: $openRoomIssues • Wallet/Ref: $openWalletIssues • Account/Other: $openOtherIssues.",
                actionLabel = "Open Issues",
                target = HealthJumpTarget.ISSUES
            )
        }

        if (appConfig.minDeposit > appConfig.effectiveMaxDeposit || appConfig.minWithdrawal > appConfig.effectiveMaxWithdrawal) {
            score -= 20
            findings += HealthFinding(
                id = "config_bug_limits",
                severity = HealthSeverity.CRITICAL,
                title = "Wallet limit config bug detected",
                detail = "Minimum deposit or withdrawal exceeds the maximum limit, blocking players.",
                actionLabel = "Fix in Setup",
                target = HealthJumpTarget.SETUP
            )
        }

        if (todayProfit < 0L) {
            score -= 10
            findings += HealthFinding(
                id = "today_loss",
                severity = HealthSeverity.WARNING,
                title = "Today is at a loss (₹$todayProfit)",
                detail = "Approved withdrawals exceeded today's deposits. Review prize pool and entry volume.",
                actionLabel = "Open Wallet",
                target = HealthJumpTarget.WALLET
            )
        }

        if (appConfig.referralBonus <= 0L) {
            score -= 6
            findings += HealthFinding(
                id = "growth_referral_off",
                severity = HealthSeverity.GROWTH,
                title = "Referral bonus is ₹0",
                detail = "Enabling a small ₹5–₹10 referral bonus fuels organic player invites.",
                actionLabel = "Adjust Setup",
                target = HealthJumpTarget.SETUP
            )
        }

        if (users.size >= 10 && staffCount == 0) {
            findings += HealthFinding(
                id = "growth_no_staff",
                severity = HealthSeverity.GROWTH,
                title = "No Staff moderators assigned",
                detail = "Add at least 1 trusted Staff Gmail to speed up proof checking and wallet approvals.",
                actionLabel = "Open Users",
                target = HealthJumpTarget.USERS
            )
        }

        if (findings.isEmpty()) {
            findings += HealthFinding(
                id = "all_clear",
                severity = HealthSeverity.GROWTH,
                title = "All queues healthy & clear",
                detail = "Zero conflicts or stalled rooms. Call AI CEO for your daily Nepali growth briefing.",
                actionLabel = "Review Setup",
                target = HealthJumpTarget.SETUP
            )
        }

        val summary = buildString {
            appendLine("Date (Nepal Time): $todayKey (Payroll Month: $monthKey)")
            appendLine("Users: ${users.size} total (Staff: $staffCount, Banned: $bannedUsers)")
            appendLine("Tournaments: ${tournaments.size} active/visible (LIVE: $liveRooms, Proof Conflicts: $proofConflicts, Expired CS Rooms: $expiredCsRooms)")
            appendLine("Wallet Queue: Pending Deposits=$pendingDeposits, Pending Withdrawals=$pendingWithdrawals")
            appendLine("Today Finance (NPT): Deposits=₹$todayDeposits, Withdrawals=₹$todayWithdrawals, Today Net=${if (todayProfit >= 0) "PROFIT" else "LOSS"} ₹$todayProfit")
            appendLine("Yesterday Profit/Loss: ₹$yesterdayProfit")
            appendLine("All-Time Finance: Deposits=₹${totals.totalApprovedDeposits}, Withdrawals=₹${totals.totalApprovedWithdrawals}, Gross Profit/Loss=₹$allTimeProfit")
            appendLine("AI Payroll: CEO Salary=₹${ceoPayroll.ceoMonthlySalary}/mo (Paid=$monthKey? ${ceoPayroll.isCeoPaidForMonth(monthKey)}), Active AI Employees=${aiEmployees.count { it.isActive }} (₹$activeEmployeeSalarySum/mo), Total Monthly Payroll=₹$monthlyPayrollBudget, Total Paid All-Time=₹$totalPayrollPaid, Net Profit After AI Payroll=₹$netProfitAfterPayroll")
            appendLine("Custom Issues Open: Room=$openRoomIssues, Wallet/Ref=$openWalletIssues, Account/Other=$openOtherIssues, DeletionRequests=$openDeletions")
            appendLine("Config: Commission=${appConfig.commissionPercent}%, PerKill=₹${appConfig.perKillReward}, ReferralBonus=₹${appConfig.referralBonus}, MinDeposit=₹${appConfig.minDeposit}, MaxDeposit=₹${appConfig.effectiveMaxDeposit}, MinWithdraw=₹${appConfig.minWithdrawal}, MaxWithdraw=₹${appConfig.effectiveMaxWithdrawal}, UpdateEnabled=${appConfig.updateEnabled}, LatestVersion=v${appConfig.latestVersionName}")
            if (findings.isNotEmpty()) {
                appendLine("Scanner Alerts: " + findings.joinToString(" | ") { "${it.severity.name}: ${it.title}" })
            }
        }

        return Fire8HealthSnapshot(
            localScore = score.coerceIn(10, 100),
            findings = findings,
            promptSummary = summary,
            todayKey = todayKey,
            monthKey = monthKey,
            todayDeposits = todayDeposits,
            todayWithdrawals = todayWithdrawals,
            todayProfit = todayProfit,
            yesterdayProfit = yesterdayProfit,
            allTimeProfit = allTimeProfit,
            monthlyPayrollBudget = monthlyPayrollBudget,
            totalPayrollPaid = totalPayrollPaid,
            netProfitAfterPayroll = netProfitAfterPayroll
        )
    }
}
