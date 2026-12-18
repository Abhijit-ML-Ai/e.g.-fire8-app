package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningYellow

@Composable
fun WalletApprovalQueueContent(
    allTransactions: List<WalletTransaction>,
    isBusy: Boolean,
    onApproveDeposit: (WalletTransaction) -> Unit,
    onRejectDeposit: (WalletTransaction, String) -> Unit,
    onApproveWithdrawal: (WalletTransaction, String) -> Unit,
    onRejectWithdrawal: (WalletTransaction, String) -> Unit
) {
    val pendingTxs = remember(allTransactions) {
        allTransactions.filter { it.parsedStatus == TransactionStatus.PENDING }
    }
    val recentProcessed = remember(allTransactions) {
        allTransactions.filter {
            it.parsedStatus != TransactionStatus.PENDING &&
                (it.parsedType == TransactionType.DEPOSIT || it.parsedType == TransactionType.WITHDRAWAL)
        }.take(20)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "PENDING DEPOSITS & WITHDRAWALS (${pendingTxs.size})",
                style = MaterialTheme.typography.labelLarge,
                color = SolarAmber
            )
        }
        if (pendingTxs.isEmpty()) {
            item {
                EmptyArenaBox(
                    icon = { Icon(Icons.Default.Check, null, tint = EmeraldWin, modifier = Modifier.size(36.dp)) },
                    title = "All caught up!",
                    subtitle = "No pending deposit or withdrawal requests right now."
                )
            }
        } else {
            items(pendingTxs, key = { "pending_${it.id}" }) { tx ->
                PendingTransactionApprovalCard(
                    tx = tx,
                    isBusy = isBusy,
                    onApproveDeposit = { onApproveDeposit(tx) },
                    onRejectDeposit = { reason -> onRejectDeposit(tx, reason) },
                    onApproveWithdrawal = { ref -> onApproveWithdrawal(tx, ref) },
                    onRejectWithdrawal = { reason -> onRejectWithdrawal(tx, reason) }
                )
            }
        }

        if (recentProcessed.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT PROCESSED (${recentProcessed.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = TacticalCyan,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(recentProcessed, key = { "processed_${it.id}" }) { tx ->
                val isApproved = tx.parsedStatus == TransactionStatus.APPROVED
                val badgeColor = if (isApproved) EmeraldWin else CrimsonFire
                Surface(
                    color = SlateCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${tx.parsedType.label} • ${tx.inGameName.ifBlank { tx.userEmail }}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(tx.note, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (!tx.utrNumber.isNullOrBlank()) {
                                Text("Ref: ${tx.utrNumber}", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "₹${tx.amount}",
                                style = MaterialTheme.typography.titleMedium,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold
                            )
                            StatusBadge(tx.parsedStatus.label.uppercase(), badgeColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PendingTransactionApprovalCard(
    tx: WalletTransaction,
    isBusy: Boolean,
    onApproveDeposit: () -> Unit,
    onRejectDeposit: (String) -> Unit,
    onApproveWithdrawal: (String) -> Unit,
    onRejectWithdrawal: (String) -> Unit
) {
    var refOrReason by remember(tx.id) { mutableStateOf("") }
    val isDeposit = tx.parsedType == TransactionType.DEPOSIT

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, WarningYellow.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_tx_card_${tx.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(tx.parsedType.label.uppercase(), if (isDeposit) SolarAmber else TacticalCyan)
                Text("₹${tx.amount}", style = MaterialTheme.typography.headlineSmall, color = EmeraldWin, fontWeight = FontWeight.Bold)
            }
            Text("IGN: ${tx.inGameName.ifBlank { "Player" }} • FF UID: ${tx.ffUid.ifBlank { "-" }}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text("Gmail: ${tx.userEmail}", style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
            if (!tx.utrNumber.isNullOrBlank()) {
                Text("eSewa Ref: ${tx.utrNumber}", style = MaterialTheme.typography.labelMedium, color = SolarGold)
            }
            val displayEsewaId = tx.effectiveEsewaId
            if (!displayEsewaId.isNullOrBlank()) {
                Text("eSewa ID: $displayEsewaId", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            if (!tx.esewaName.isNullOrBlank()) {
                Text("eSewa Name: ${tx.esewaName}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }

            OutlinedTextField(
                value = refOrReason,
                onValueChange = { if (it.length <= 60) refOrReason = it },
                label = { Text(if (isDeposit) "Reject Reason (if rejecting)" else "eSewa Payout Ref / Reject Reason") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { if (isDeposit) onApproveDeposit() else onApproveWithdrawal(refOrReason) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("approve_tx_${tx.id}")
                ) {
                    Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isDeposit) "Approve" else "Mark Paid", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { if (isDeposit) onRejectDeposit(refOrReason) else onRejectWithdrawal(refOrReason) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire.copy(alpha = 0.2f), contentColor = CrimsonFire),
                    border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reject_tx_${tx.id}")
                ) {
                    Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isDeposit) "Reject" else "Reject & Refund")
                }
            }
        }
    }
}
