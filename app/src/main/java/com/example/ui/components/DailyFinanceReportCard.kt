package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.WalletTransaction
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningYellow
import com.example.util.DailyFinanceCalculator
import com.example.util.DailyFinanceSummary

/**
 * Admin-only report displaying:
 * 1. All-time Total Deposit, Total Withdrawal, and Total Profit
 * 2. Today's Deposit, Withdrawal, and Today Profit
 * 3. Per-day Deposit, Withdrawal & Profit history list (tap any day to inspect entries)
 */
@Composable
fun DailyFinanceReportCard(
    allTransactions: List<WalletTransaction>,
    modifier: Modifier = Modifier,
    maxHistoryDays: Int = 30
) {
    val totals = remember(allTransactions) {
        DailyFinanceCalculator.computeTotals(allTransactions)
    }
    val dailySummaries = remember(allTransactions) {
        DailyFinanceCalculator.computeDailySummaries(allTransactions)
    }
    val today = dailySummaries.firstOrNull()
    val historyDays = dailySummaries.take(maxHistoryDays)
    var expandedDayKey by remember { mutableStateOf<String?>(today?.dayKey) }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_finance_report_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = "Admin Daily Finance Report",
                        tint = SolarAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "DEPOSIT, WITHDRAW & PROFIT",
                            style = MaterialTheme.typography.titleSmall,
                            color = SolarGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Per-day list, totals & profit • Admin only (NPT)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                StatusBadge("ADMIN ONLY", CrimsonFire)
            }

            // 1. All-Time Total Deposit, Total Withdrawal & Total Profit
            val totalProfitPositive = totals.totalProfit >= 0L
            val totalProfitColor = if (totalProfitPositive) EmeraldWin else CrimsonFire
            val totalProfitText = formatSignedRupees(totals.totalProfit)

            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_total_finance_summary")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = "All-time totals",
                                tint = TacticalCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "TOTAL DEPOSIT, WITHDRAW & PROFIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = totalProfitText,
                            style = MaterialTheme.typography.titleMedium,
                            color = totalProfitColor,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("admin_total_profit_value")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DailyMetricBox(
                            label = "TOTAL DEPOSIT",
                            value = "₹${totals.totalApprovedDeposits}",
                            subtext = "${totals.totalDepositCount} approved" +
                                if (totals.totalPendingDeposits > 0L) " • ₹${totals.totalPendingDeposits} pending" else "",
                            color = TacticalCyan,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_total_deposit_box")
                        )
                        DailyMetricBox(
                            label = "TOTAL WITHDRAW",
                            value = "₹${totals.totalApprovedWithdrawals}",
                            subtext = "${totals.totalWithdrawalCount} paid" +
                                if (totals.totalPendingWithdrawals > 0L) " • ₹${totals.totalPendingWithdrawals} pending" else "",
                            color = SolarAmber,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_total_withdrawal_box")
                        )
                    }
                }
            }

            // 2. Prominent Today's Profit Card
            if (today != null) {
                val profitPositive = today.profit >= 0L
                val profitColor = if (profitPositive) EmeraldWin else CrimsonFire

                Surface(
                    color = profitColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, profitColor.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_profit_summary")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "TODAY PROFIT (${today.displayDate})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatSignedRupees(today.profit),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = profitColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.testTag("today_profit_value")
                                )
                            }
                            Icon(
                                imageVector = if (profitPositive) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                contentDescription = "Profit trend",
                                tint = profitColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DailyMetricBox(
                                label = "TODAY DEPOSITS",
                                value = "₹${today.approvedDeposits}",
                                subtext = "${today.depositCount} approved" +
                                    if (today.pendingDeposits > 0L) " • ₹${today.pendingDeposits} pending" else "",
                                color = TacticalCyan,
                                modifier = Modifier.weight(1f)
                            )
                            DailyMetricBox(
                                label = "TODAY WITHDRAWALS",
                                value = "₹${today.approvedWithdrawals}",
                                subtext = "${today.withdrawalCount} paid" +
                                    if (today.pendingWithdrawals > 0L) " • ₹${today.pendingWithdrawals} pending" else "",
                                color = SolarAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Per-Day Deposit, Withdrawal & Profit List (expandable per day)
            HorizontalDivider(color = BorderSteel)
            Text(
                text = "PER-DAY DEPOSIT & WITHDRAWAL LIST (${historyDays.size} DAYS)",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                historyDays.forEach { day ->
                    val isExpanded = expandedDayKey == day.dayKey
                    DailyHistoryRow(
                        summary = day,
                        expanded = isExpanded,
                        onToggle = {
                            expandedDayKey = if (isExpanded) null else day.dayKey
                        }
                    )
                }
            }
        }
    }
}

private fun formatSignedRupees(amount: Long): String = when {
    amount > 0L -> "+₹$amount"
    amount < 0L -> "-₹${-amount}"
    else -> "₹0"
}

@Composable
private fun DailyMetricBox(
    label: String,
    value: String,
    subtext: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSteel),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
            Text(subtext, style = MaterialTheme.typography.labelSmall, color = WarningYellow)
        }
    }
}

@Composable
private fun DailyHistoryRow(
    summary: DailyFinanceSummary,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val profitColor = if (summary.profit >= 0L) EmeraldWin else CrimsonFire
    val profitText = formatSignedRupees(summary.profit)

    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (expanded) SolarAmber.copy(alpha = 0.6f) else BorderSteel),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("daily_history_row_${summary.dayKey}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = summary.displayDate,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (summary.isToday) SolarAmber else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Deposit ₹${summary.approvedDeposits} (${summary.depositCount})  •  Withdraw ₹${summary.approvedWithdrawals} (${summary.withdrawalCount})",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Profit", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = profitText,
                            style = MaterialTheme.typography.titleSmall,
                            color = profitColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Hide day entries" else "Show day entries",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HorizontalDivider(color = BorderSteel)
                    if (summary.transactions.isEmpty()) {
                        Text(
                            text = "No deposits or withdrawals recorded on this day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    } else {
                        summary.transactions.forEach { tx ->
                            val isDeposit = tx.parsedType == TransactionType.DEPOSIT
                            val statusColor = when (tx.parsedStatus) {
                                TransactionStatus.APPROVED, TransactionStatus.COMPLETED -> EmeraldWin
                                TransactionStatus.PENDING -> WarningYellow
                                TransactionStatus.REJECTED -> CrimsonFire
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${if (isDeposit) "DEP" else "WDR"} • ${tx.inGameName.ifBlank { "Player" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${if (isDeposit) "+" else "-"}₹${tx.amount} (${tx.parsedStatus.label})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
