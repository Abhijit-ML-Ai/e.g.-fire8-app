package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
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

private enum class VerificationHistoryFilter(val label: String) {
    ALL("All"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    DEPOSITS("Deposits"),
    WITHDRAWALS("Withdrawals"),
    OTHER("Other")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletApprovalQueueContent(
    allTransactions: List<WalletTransaction>,
    isBusy: Boolean,
    onApproveDeposit: (WalletTransaction) -> Unit,
    onRejectDeposit: (WalletTransaction, String) -> Unit,
    onApproveWithdrawal: (WalletTransaction, String) -> Unit,
    onRejectWithdrawal: (WalletTransaction, String) -> Unit,
    allUsers: List<UserProfile> = emptyList(),
    isAdminView: Boolean = false
) {
    var subTab by remember { mutableIntStateOf(0) }
    var historyFilter by remember { mutableStateOf(VerificationHistoryFilter.ALL) }
    var useTableView by remember { mutableStateOf(true) }
    var selectedVerifierKey by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var zoomedProof by remember { mutableStateOf<Pair<WalletTransaction, ImageBitmap>?>(null) }

    val usersById = remember(allUsers) { allUsers.associateBy { it.userId } }
    val pendingTxs = remember(allTransactions) {
        allTransactions.filter { it.parsedStatus == TransactionStatus.PENDING }
    }
    val processedHistory = remember(allTransactions) {
        allTransactions
            .filter { it.parsedStatus != TransactionStatus.PENDING }
            .sortedByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
    }
    val approvedTxs = remember(processedHistory) {
        processedHistory.filter { it.parsedStatus == TransactionStatus.APPROVED }
    }
    val rejectedTxs = remember(processedHistory) {
        processedHistory.filter { it.parsedStatus == TransactionStatus.REJECTED }
    }
    val approvedCount = approvedTxs.size
    val rejectedCount = rejectedTxs.size
    val approvedAmount = remember(approvedTxs) { approvedTxs.sumOf { it.amount } }
    val rejectedAmount = remember(rejectedTxs) { rejectedTxs.sumOf { it.amount } }
    val verifierSummaries = remember(processedHistory, usersById) {
        buildVerifierSummaries(processedHistory, usersById)
    }

    val filteredHistory = remember(processedHistory, historyFilter, selectedVerifierKey, searchQuery, usersById) {
        val q = searchQuery.trim().lowercase()
        processedHistory.filter { tx ->
            if (selectedVerifierKey != null && resolveVerifierKey(tx.processedBy) != selectedVerifierKey) {
                return@filter false
            }
            val matchFilter = when (historyFilter) {
                VerificationHistoryFilter.ALL -> true
                VerificationHistoryFilter.APPROVED -> tx.parsedStatus == TransactionStatus.APPROVED
                VerificationHistoryFilter.REJECTED -> tx.parsedStatus == TransactionStatus.REJECTED
                VerificationHistoryFilter.DEPOSITS -> tx.parsedType == TransactionType.DEPOSIT
                VerificationHistoryFilter.WITHDRAWALS -> tx.parsedType == TransactionType.WITHDRAWAL
                VerificationHistoryFilter.OTHER -> tx.parsedType != TransactionType.DEPOSIT && tx.parsedType != TransactionType.WITHDRAWAL
            }
            if (!matchFilter) return@filter false
            if (q.isEmpty()) return@filter true
            val verifier = resolveVerifierLabel(tx.processedBy, usersById).lowercase()
            tx.inGameName.lowercase().contains(q) ||
                tx.userEmail.lowercase().contains(q) ||
                tx.ffUid.lowercase().contains(q) ||
                (tx.utrNumber?.lowercase()?.contains(q) == true) ||
                (tx.effectiveEsewaId?.lowercase()?.contains(q) == true) ||
                tx.note.lowercase().contains(q) ||
                tx.parsedType.label.lowercase().contains(q) ||
                tx.parsedStatus.label.lowercase().contains(q) ||
                verifier.contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("Pending (${pendingTxs.size})") },
                modifier = Modifier.testTag("wallet_subtab_pending")
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                leadingIcon = { Icon(Icons.Default.History, null, modifier = Modifier.size(16.dp)) },
                label = {
                    Text(
                        if (isAdminView) "Verification History (${processedHistory.size})"
                        else "History (${processedHistory.size})"
                    )
                },
                modifier = Modifier.testTag("wallet_subtab_history")
            )
        }

        if (subTab == 0) {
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
                            onRejectWithdrawal = { reason -> onRejectWithdrawal(tx, reason) },
                            onZoomProof = { bmp -> zoomedProof = tx to bmp }
                        )
                    }
                }

                if (processedHistory.isNotEmpty()) {
                    val preview = processedHistory.filter {
                        it.parsedType == TransactionType.DEPOSIT || it.parsedType == TransactionType.WITHDRAWAL
                    }.take(5)
                    if (preview.isNotEmpty()) {
                        item {
                            Text(
                                text = "RECENT VERIFIED (${preview.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = TacticalCyan,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(preview, key = { "preview_${it.id}" }) { tx ->
                            VerificationHistoryCard(
                                tx = tx,
                                verifierLabel = resolveVerifierLabel(tx.processedBy, usersById),
                                onZoomProof = { bmp -> zoomedProof = tx to bmp }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSteel),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            HistoryStatPill("Total", processedHistory.size.toString(), TacticalCyan)
                            HistoryStatPill("Approved (₹$approvedAmount)", approvedCount.toString(), EmeraldWin)
                            HistoryStatPill("Rejected (₹$rejectedAmount)", rejectedCount.toString(), CrimsonFire)
                        }
                    }
                }

                if (verifierSummaries.isNotEmpty()) {
                    item(key = "verifier_summary_table") {
                        VerificationHistorySummaryTable(
                            rows = verifierSummaries,
                            selectedVerifierKey = selectedVerifierKey,
                            onSelectVerifier = { selectedVerifierKey = it }
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search IGN, Gmail, Ref, Verifier, or Note") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_history_search_input")
                    )
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = useTableView,
                            onClick = { useTableView = true },
                            leadingIcon = { Icon(Icons.Default.TableChart, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Table") },
                            modifier = Modifier.testTag("history_view_table")
                        )
                        FilterChip(
                            selected = !useTableView,
                            onClick = { useTableView = false },
                            leadingIcon = { Icon(Icons.Default.ViewAgenda, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Cards") },
                            modifier = Modifier.testTag("history_view_cards")
                        )
                        selectedVerifierKey?.let { activeKey ->
                            val activeName = verifierSummaries.firstOrNull { it.key == activeKey }?.name ?: "Verifier"
                            FilterChip(
                                selected = true,
                                onClick = { selectedVerifierKey = null },
                                label = { Text("Verifier: $activeName") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Clear verifier filter", modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("history_clear_verifier_filter")
                            )
                        }
                    }
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        VerificationHistoryFilter.entries.forEach { f ->
                            FilterChip(
                                selected = historyFilter == f,
                                onClick = { historyFilter = f },
                                label = { Text(f.label) },
                                modifier = Modifier.testTag("history_filter_${f.name.lowercase()}")
                            )
                        }
                    }
                }

                if (filteredHistory.isEmpty()) {
                    item {
                        EmptyArenaBox(
                            icon = { Icon(Icons.Default.History, null, tint = TacticalCyan, modifier = Modifier.size(36.dp)) },
                            title = "No matching records",
                            subtitle = "Approved, rejected, and completed wallet records with verifier details appear here."
                        )
                    }
                } else if (useTableView) {
                    item(key = "history_data_table") {
                        VerificationHistoryDataTable(
                            transactions = filteredHistory,
                            usersById = usersById,
                            onZoomProof = { tx, bmp -> zoomedProof = tx to bmp }
                        )
                    }
                } else {
                    items(filteredHistory, key = { "history_${it.id}" }) { tx ->
                        VerificationHistoryCard(
                            tx = tx,
                            verifierLabel = resolveVerifierLabel(tx.processedBy, usersById),
                            onZoomProof = { bmp -> zoomedProof = tx to bmp }
                        )
                    }
                }
            }
        }
    }

    zoomedProof?.let { (tx, bmp) ->
        ZoomableProofDialog(
            title = "${tx.parsedType.label} Proof • ₹${tx.amount}",
            subtitle = "${tx.inGameName.ifBlank { tx.userEmail }} • Ref: ${tx.utrNumber ?: "-"}",
            bitmap = bmp,
            onDismiss = { zoomedProof = null }
        )
    }
}

@Composable
private fun HistoryStatPill(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun VerificationHistoryCard(
    tx: WalletTransaction,
    verifierLabel: String,
    onZoomProof: (ImageBitmap) -> Unit
) {
    val badgeColor = when (tx.parsedStatus) {
        TransactionStatus.APPROVED, TransactionStatus.COMPLETED -> EmeraldWin
        TransactionStatus.REJECTED -> CrimsonFire
        TransactionStatus.PENDING -> WarningYellow
    }
    val actionWord = when (tx.parsedStatus) {
        TransactionStatus.APPROVED -> "Approved by"
        TransactionStatus.REJECTED -> "Rejected by"
        else -> "Processed by"
    }
    val proofBmp = remember(tx.proofScreenshotBase64) { decodeQrBase64(tx.proofScreenshotBase64) }
    val submittedAt = formatNptDateTime(tx.createdAt?.toDate())
    val processedAt = formatNptDateTime((tx.updatedAt ?: tx.createdAt)?.toDate())

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_tx_card_${tx.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(tx.parsedType.label.uppercase(), TacticalCyan)
                    if (tx.parsedType == TransactionType.DEPOSIT) {
                        StatusBadge(
                            if (tx.isBankTransfer) "BANK" else "ESEWA",
                            if (tx.isBankTransfer) SolarGold else TacticalCyan
                        )
                    }
                    StatusBadge(tx.parsedStatus.label.uppercase(), badgeColor)
                }
                Text(
                    "₹${tx.amount}",
                    style = MaterialTheme.typography.titleMedium,
                    color = badgeColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                "Player: ${tx.inGameName.ifBlank { "Player" }} • FF UID: ${tx.ffUid.ifBlank { "-" }}",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            if (tx.userEmail.isNotBlank()) {
                Text("Gmail: ${tx.userEmail}", style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
            }
            if (!tx.utrNumber.isNullOrBlank()) {
                val refLabel = if (tx.isBankTransfer) "Bank Ref" else "eSewa Ref / UTR"
                Text("$refLabel: ${tx.utrNumber}", style = MaterialTheme.typography.labelSmall, color = SolarGold)
            }
            val displayEsewaId = tx.effectiveEsewaId
            if (!displayEsewaId.isNullOrBlank()) {
                val namePart = tx.esewaName?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                val idLabel = if (tx.isBankTransfer) "Sender A/C" else "eSewa ID"
                Text("$idLabel: $displayEsewaId$namePart", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Text("Note: ${tx.note}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderSteel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.VerifiedUser, null, tint = badgeColor, modifier = Modifier.size(14.dp))
                        Text(
                            text = "$actionWord: $verifierLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text("Submitted: $submittedAt", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    if (processedAt != submittedAt) {
                        Text("Updated: $processedAt", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }

            proofBmp?.let { bmp ->
                ZoomableProofThumbnail(
                    bitmap = bmp,
                    label = "Payment Proof",
                    contentDescription = "Tap to zoom deposit proof from ${tx.inGameName}",
                    onClick = { onZoomProof(bmp) },
                    modifier = Modifier.fillMaxWidth()
                )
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
    onRejectWithdrawal: (String) -> Unit,
    onZoomProof: (ImageBitmap) -> Unit = {}
) {
    var refOrReason by remember(tx.id) { mutableStateOf("") }
    val isDeposit = tx.parsedType == TransactionType.DEPOSIT
    val proofBmp = remember(tx.proofScreenshotBase64) { decodeQrBase64(tx.proofScreenshotBase64) }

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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(tx.parsedType.label.uppercase(), if (isDeposit) SolarAmber else TacticalCyan)
                    if (isDeposit) {
                        StatusBadge(
                            if (tx.isBankTransfer) "BANK" else "ESEWA",
                            if (tx.isBankTransfer) SolarGold else TacticalCyan
                        )
                    }
                }
                Text("₹${tx.amount}", style = MaterialTheme.typography.headlineSmall, color = EmeraldWin, fontWeight = FontWeight.Bold)
            }
            Text("IGN: ${tx.inGameName.ifBlank { "Player" }} • FF UID: ${tx.ffUid.ifBlank { "-" }}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text("Gmail: ${tx.userEmail}", style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
            if (!tx.utrNumber.isNullOrBlank()) {
                val refLabel = if (tx.isBankTransfer) "Bank Ref" else "eSewa Ref"
                Text("$refLabel: ${tx.utrNumber}", style = MaterialTheme.typography.labelMedium, color = SolarGold)
            }
            val displayEsewaId = tx.effectiveEsewaId
            if (!displayEsewaId.isNullOrBlank()) {
                val idLabel = if (tx.isBankTransfer) "Sender A/C" else "eSewa ID"
                Text("$idLabel: $displayEsewaId", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            if (!tx.esewaName.isNullOrBlank()) {
                val nameLabel = if (tx.isBankTransfer) "Sender Name" else "eSewa Name"
                Text("$nameLabel: ${tx.esewaName}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            Text(
                "Submitted: ${formatNptDateTime(tx.createdAt?.toDate())}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )

            if (proofBmp != null) {
                ZoomableProofThumbnail(
                    bitmap = proofBmp,
                    label = "Tap to Zoom Proof",
                    contentDescription = "Payment proof screenshot from ${tx.inGameName}",
                    onClick = { onZoomProof(proofBmp) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (isDeposit) {
                Text(
                    "Warning: No payment proof screenshot attached.",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonFire
                )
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
