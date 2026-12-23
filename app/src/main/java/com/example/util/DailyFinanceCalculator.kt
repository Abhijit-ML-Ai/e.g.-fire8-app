package com.example.util

import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.WalletTransaction
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyFinanceSummary(
    val dayKey: String,
    val displayDate: String,
    val isToday: Boolean,
    val isYesterday: Boolean,
    val approvedDeposits: Long,
    val approvedWithdrawals: Long,
    val pendingDeposits: Long,
    val pendingWithdrawals: Long,
    val depositCount: Int,
    val withdrawalCount: Int,
    val transactions: List<WalletTransaction> = emptyList()
) {
    /** Net daily profit = approved deposits minus approved withdrawals. */
    val profit: Long get() = approvedDeposits - approvedWithdrawals
}

data class DailyFinanceTotals(
    val totalApprovedDeposits: Long = 0L,
    val totalApprovedWithdrawals: Long = 0L,
    val totalPendingDeposits: Long = 0L,
    val totalPendingWithdrawals: Long = 0L,
    val totalDepositCount: Int = 0,
    val totalWithdrawalCount: Int = 0
) {
    /** Net all-time profit = total approved deposits minus total approved withdrawals. */
    val totalProfit: Long get() = totalApprovedDeposits - totalApprovedWithdrawals
}

object DailyFinanceCalculator {
    private fun keyFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = NepalTimeHelper.nepalTimeZone
    }

    private fun labelFormat() = SimpleDateFormat("MMM d, yyyy", Locale.US).apply {
        timeZone = NepalTimeHelper.nepalTimeZone
    }

    fun dayKeyForMillis(millis: Long): String = keyFormat().format(Date(millis))

    fun computeTotals(transactions: List<WalletTransaction>): DailyFinanceTotals {
        var approvedDep = 0L
        var approvedWdr = 0L
        var pendingDep = 0L
        var pendingWdr = 0L
        var depCount = 0
        var wdrCount = 0

        transactions.forEach { tx ->
            val type = tx.parsedType
            if (type != TransactionType.DEPOSIT && type != TransactionType.WITHDRAWAL) return@forEach
            val status = tx.parsedStatus
            if (status == TransactionStatus.REJECTED) return@forEach

            when (type) {
                TransactionType.DEPOSIT -> {
                    if (status == TransactionStatus.APPROVED || status == TransactionStatus.COMPLETED) {
                        approvedDep += tx.amount
                        depCount += 1
                    } else if (status == TransactionStatus.PENDING) {
                        pendingDep += tx.amount
                    }
                }
                TransactionType.WITHDRAWAL -> {
                    if (status == TransactionStatus.APPROVED || status == TransactionStatus.COMPLETED) {
                        approvedWdr += tx.amount
                        wdrCount += 1
                    } else if (status == TransactionStatus.PENDING) {
                        pendingWdr += tx.amount
                    }
                }
                else -> Unit
            }
        }

        return DailyFinanceTotals(
            totalApprovedDeposits = approvedDep,
            totalApprovedWithdrawals = approvedWdr,
            totalPendingDeposits = pendingDep,
            totalPendingWithdrawals = pendingWdr,
            totalDepositCount = depCount,
            totalWithdrawalCount = wdrCount
        )
    }

    private fun displayLabelFor(dayKey: String, todayKey: String, yesterdayKey: String, sampleMillis: Long): String {
        val dateStr = labelFormat().format(Date(sampleMillis))
        return when (dayKey) {
            todayKey -> "Today • $dateStr"
            yesterdayKey -> "Yesterday • $dateStr"
            else -> dateStr
        }
    }

    /**
     * Groups all DEPOSIT and WITHDRAWAL transactions by calendar day in Nepal Time
     * (`Asia/Kathmandu`). Always includes Today at index 0 so Today's Profit rolls
     * over cleanly every single day at midnight NPT.
     */
    fun computeDailySummaries(
        transactions: List<WalletTransaction>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DailyFinanceSummary> {
        val todayKey = dayKeyForMillis(nowMillis)
        val cal = Calendar.getInstance(NepalTimeHelper.nepalTimeZone).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayMillis = cal.timeInMillis
        val yesterdayKey = dayKeyForMillis(yesterdayMillis)

        data class DayBucket(
            var sampleMillis: Long,
            var approvedDeposits: Long = 0L,
            var approvedWithdrawals: Long = 0L,
            var pendingDeposits: Long = 0L,
            var pendingWithdrawals: Long = 0L,
            var depositCount: Int = 0,
            var withdrawalCount: Int = 0,
            val txList: MutableList<WalletTransaction> = mutableListOf()
        )

        val buckets = mutableMapOf<String, DayBucket>()
        buckets[todayKey] = DayBucket(sampleMillis = nowMillis)

        transactions.forEach { tx ->
            val type = tx.parsedType
            if (type != TransactionType.DEPOSIT && type != TransactionType.WITHDRAWAL) return@forEach
            val status = tx.parsedStatus
            if (status == TransactionStatus.REJECTED) return@forEach

            val txMillis = tx.createdAt?.toDate()?.time
                ?: tx.updatedAt?.toDate()?.time
                ?: nowMillis
            val key = dayKeyForMillis(txMillis)
            val bucket = buckets.getOrPut(key) { DayBucket(sampleMillis = txMillis) }
            bucket.txList.add(tx)

            when (type) {
                TransactionType.DEPOSIT -> {
                    if (status == TransactionStatus.APPROVED || status == TransactionStatus.COMPLETED) {
                        bucket.approvedDeposits += tx.amount
                        bucket.depositCount += 1
                    } else if (status == TransactionStatus.PENDING) {
                        bucket.pendingDeposits += tx.amount
                    }
                }
                TransactionType.WITHDRAWAL -> {
                    if (status == TransactionStatus.APPROVED || status == TransactionStatus.COMPLETED) {
                        bucket.approvedWithdrawals += tx.amount
                        bucket.withdrawalCount += 1
                    } else if (status == TransactionStatus.PENDING) {
                        bucket.pendingWithdrawals += tx.amount
                    }
                }
                else -> Unit
            }
        }

        return buckets.entries
            .sortedByDescending { it.key }
            .map { (key, b) ->
                DailyFinanceSummary(
                    dayKey = key,
                    displayDate = displayLabelFor(key, todayKey, yesterdayKey, b.sampleMillis),
                    isToday = key == todayKey,
                    isYesterday = key == yesterdayKey,
                    approvedDeposits = b.approvedDeposits,
                    approvedWithdrawals = b.approvedWithdrawals,
                    pendingDeposits = b.pendingDeposits,
                    pendingWithdrawals = b.pendingWithdrawals,
                    depositCount = b.depositCount,
                    withdrawalCount = b.withdrawalCount,
                    transactions = b.txList.sortedByDescending {
                        (it.createdAt ?: it.updatedAt)?.toDate()?.time ?: 0L
                    }
                )
            }
    }
}
