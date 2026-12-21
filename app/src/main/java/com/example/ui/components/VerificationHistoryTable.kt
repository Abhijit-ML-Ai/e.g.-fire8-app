package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionStatus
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
import com.example.util.NepalTimeHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class VerifierSummaryRow(
    val key: String,
    val name: String,
    val email: String,
    val role: String,
    val approvedCount: Int,
    val rejectedCount: Int,
    val completedCount: Int,
    val approvedAmount: Long,
    val rejectedAmount: Long,
    val totalCount: Int
)

internal fun formatNptDateTime(date: Date?): String {
    if (date == null) return "Just now"
    val fmt = SimpleDateFormat("dd MMM yy, h:mm a", Locale.US).apply {
        timeZone = NepalTimeHelper.nepalTimeZone
    }
    return "${fmt.format(date)} NPT"
}

internal fun resolveVerifierKey(processedByUid: String?): String =
    processedByUid?.trim().orEmpty().ifBlank { "__SYSTEM__" }

internal fun resolveVerifierName(processedByUid: String?, usersById: Map<String, UserProfile>): String {
    val uid = processedByUid?.trim().orEmpty()
    if (uid.isBlank()) return "System (Auto)"
    val user = usersById[uid] ?: return "Staff (${uid.take(8)})"
    return user.inGameName.ifBlank { user.displayName.ifBlank { user.email.ifBlank { "Staff" } } }
}

internal fun resolveVerifierRole(processedByUid: String?, usersById: Map<String, UserProfile>): String {
    val uid = processedByUid?.trim().orEmpty()
    if (uid.isBlank()) return "AUTO"
    return usersById[uid]?.role?.uppercase() ?: "STAFF"
}

internal fun resolveVerifierEmail(processedByUid: String?, usersById: Map<String, UserProfile>): String {
    val uid = processedByUid?.trim().orEmpty()
    if (uid.isBlank()) return "-"
    return usersById[uid]?.email?.ifBlank { "-" } ?: "-"
}

internal fun resolveVerifierLabel(processedByUid: String?, usersById: Map<String, UserProfile>): String {
    val uid = processedByUid?.trim().orEmpty()
    if (uid.isBlank()) return "Automatic / System"
    val name = resolveVerifierName(uid, usersById)
    val role = resolveVerifierRole(uid, usersById)
    val email = resolveVerifierEmail(uid, usersById)
    val emailPart = if (email != "-") " ($email)" else ""
    return "$role • $name$emailPart"
}

internal fun buildVerifierSummaries(
    transactions: List<WalletTransaction>,
    usersById: Map<String, UserProfile>
): List<VerifierSummaryRow> {
    return transactions
        .groupBy { resolveVerifierKey(it.processedBy) }
        .map { (key, list) ->
            val sampleUid = if (key == "__SYSTEM__") null else key
            val approved = list.filter { it.parsedStatus == TransactionStatus.APPROVED }
            val rejected = list.filter { it.parsedStatus == TransactionStatus.REJECTED }
            val completed = list.filter { it.parsedStatus == TransactionStatus.COMPLETED }
            VerifierSummaryRow(
                key = key,
                name = resolveVerifierName(sampleUid, usersById),
                email = resolveVerifierEmail(sampleUid, usersById),
                role = resolveVerifierRole(sampleUid, usersById),
                approvedCount = approved.size,
                rejectedCount = rejected.size,
                completedCount = completed.size,
                approvedAmount = approved.sumOf { it.amount },
                rejectedAmount = rejected.sumOf { it.amount },
                totalCount = list.size
            )
        }
        .sortedWith(
            compareByDescending<VerifierSummaryRow> { it.approvedCount + it.rejectedCount }
                .thenByDescending { it.totalCount }
        )
}

@Composable
internal fun VerificationHistorySummaryTable(
    rows: List<VerifierSummaryRow>,
    selectedVerifierKey: String?,
    onSelectVerifier: (String?) -> Unit
) {
    val hScroll = rememberScrollState()
    val totalApproved = rows.sumOf { it.approvedCount }
    val totalRejected = rows.sumOf { it.rejectedCount }
    val totalCompleted = rows.sumOf { it.completedCount }
    val totalApprovedAmt = rows.sumOf { it.approvedAmount }
    val totalRejectedAmt = rows.sumOf { it.rejectedAmount }
    val totalAll = rows.sumOf { it.totalCount }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verifier_summary_table")
    ) {
        Column(modifier = Modifier.padding(vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SUMMARY BY VERIFIER / APPROVER",
                    style = MaterialTheme.typography.labelLarge,
                    color = TacticalCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap row to filter • Scroll →",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .horizontalScroll(hScroll)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .background(CarbonSurface)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableHeaderCell("Verifier Name", 150.dp)
                    TableHeaderCell("Role", 66.dp, TextAlign.Center)
                    TableHeaderCell("Approved", 76.dp, TextAlign.End)
                    TableHeaderCell("Rejected", 72.dp, TextAlign.End)
                    TableHeaderCell("Other", 60.dp, TextAlign.End)
                    TableHeaderCell("Approved ₹", 98.dp, TextAlign.End)
                    TableHeaderCell("Rejected ₹", 96.dp, TextAlign.End)
                    TableHeaderCell("Total", 60.dp, TextAlign.End)
                }
                HorizontalDivider(color = BorderSteel)

                rows.forEachIndexed { idx, row ->
                    val isSelected = selectedVerifierKey == row.key
                    val bgColor = when {
                        isSelected -> TacticalCyan.copy(alpha = 0.18f)
                        idx % 2 == 0 -> SlateCard
                        else -> CarbonSurface.copy(alpha = 0.5f)
                    }
                    Row(
                        modifier = Modifier
                            .background(bgColor)
                            .clickable {
                                onSelectVerifier(if (isSelected) null else row.key)
                            }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("verifier_summary_row_${row.key}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(150.dp).padding(end = 6.dp)) {
                            Text(
                                text = row.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) TacticalCyan else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (row.email != "-") {
                                Text(
                                    text = row.email,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        val roleColor = when (row.role) {
                            "ADMIN" -> CrimsonFire
                            "STAFF" -> TacticalCyan
                            "AUTO" -> TextMuted
                            else -> SolarAmber
                        }
                        TableBodyCell(row.role, 66.dp, roleColor, TextAlign.Center, bold = true)
                        TableBodyCell(row.approvedCount.toString(), 76.dp, EmeraldWin, TextAlign.End, bold = true)
                        TableBodyCell(row.rejectedCount.toString(), 72.dp, CrimsonFire, TextAlign.End, bold = true)
                        TableBodyCell(row.completedCount.toString(), 60.dp, TextSecondary, TextAlign.End)
                        TableBodyCell("₹${row.approvedAmount}", 98.dp, EmeraldWin, TextAlign.End, bold = true)
                        TableBodyCell("₹${row.rejectedAmount}", 96.dp, CrimsonFire, TextAlign.End)
                        TableBodyCell(row.totalCount.toString(), 60.dp, SolarGold, TextAlign.End, bold = true)
                    }
                    HorizontalDivider(color = BorderSteel.copy(alpha = 0.5f))
                }

                // Grand Total Footer
                Row(
                    modifier = Modifier
                        .background(ObsidianBg.copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableBodyCell("GRAND TOTAL", 150.dp, SolarGold, TextAlign.Start, bold = true)
                    TableBodyCell("-", 66.dp, TextMuted, TextAlign.Center)
                    TableBodyCell(totalApproved.toString(), 76.dp, EmeraldWin, TextAlign.End, bold = true)
                    TableBodyCell(totalRejected.toString(), 72.dp, CrimsonFire, TextAlign.End, bold = true)
                    TableBodyCell(totalCompleted.toString(), 60.dp, TextSecondary, TextAlign.End, bold = true)
                    TableBodyCell("₹$totalApprovedAmt", 98.dp, EmeraldWin, TextAlign.End, bold = true)
                    TableBodyCell("₹$totalRejectedAmt", 96.dp, CrimsonFire, TextAlign.End, bold = true)
                    TableBodyCell(totalAll.toString(), 60.dp, SolarGold, TextAlign.End, bold = true)
                }
            }
        }
    }
}

@Composable
internal fun VerificationHistoryDataTable(
    transactions: List<WalletTransaction>,
    usersById: Map<String, UserProfile>,
    onZoomProof: (WalletTransaction, ImageBitmap) -> Unit
) {
    val hScroll = rememberScrollState()
    val totalAmount = remember(transactions) { transactions.sumOf { it.amount } }
    val approvedSum = remember(transactions) {
        transactions.filter { it.parsedStatus == TransactionStatus.APPROVED }.sumOf { it.amount }
    }
    val rejectedSum = remember(transactions) {
        transactions.filter { it.parsedStatus == TransactionStatus.REJECTED }.sumOf { it.amount }
    }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSteel),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verification_history_table")
    ) {
        Column(modifier = Modifier.padding(vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ALL RECORDS TABLE (${transactions.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = SolarAmber,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Scroll right →",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .horizontalScroll(hScroll)
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .background(CarbonSurface)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableHeaderCell("#", 38.dp, TextAlign.Center)
                    TableHeaderCell("Date (NPT)", 138.dp)
                    TableHeaderCell("Player Name", 132.dp)
                    TableHeaderCell("Gmail", 170.dp)
                    TableHeaderCell("Type", 104.dp, TextAlign.Center)
                    TableHeaderCell("Amount", 86.dp, TextAlign.End)
                    TableHeaderCell("Status", 94.dp, TextAlign.Center)
                    TableHeaderCell("Ref / eSewa", 128.dp)
                    TableHeaderCell("Verified By", 150.dp)
                    TableHeaderCell("Proof", 82.dp, TextAlign.Center)
                    TableHeaderCell("Note", 180.dp)
                }
                HorizontalDivider(color = BorderSteel)

                transactions.forEachIndexed { idx, tx ->
                    val statusColor = when (tx.parsedStatus) {
                        TransactionStatus.APPROVED, TransactionStatus.COMPLETED -> EmeraldWin
                        TransactionStatus.REJECTED -> CrimsonFire
                        TransactionStatus.PENDING -> WarningYellow
                    }
                    val rowBg = if (idx % 2 == 0) SlateCard else CarbonSurface.copy(alpha = 0.5f)
                    val proofBmp = remember(tx.proofScreenshotBase64) { decodeQrBase64(tx.proofScreenshotBase64) }
                    val verifierName = resolveVerifierName(tx.processedBy, usersById)
                    val verifierRole = resolveVerifierRole(tx.processedBy, usersById)
                    val refDetails = buildString {
                        if (!tx.utrNumber.isNullOrBlank()) append(tx.utrNumber)
                        if (!tx.effectiveEsewaId.isNullOrBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(tx.effectiveEsewaId)
                        }
                        if (isEmpty()) append("-")
                    }

                    Row(
                        modifier = Modifier
                            .background(rowBg)
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("history_table_row_${tx.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableBodyCell("${idx + 1}", 38.dp, TextMuted, TextAlign.Center)
                        TableBodyCell(
                            formatNptDateTime((tx.updatedAt ?: tx.createdAt)?.toDate()),
                            138.dp,
                            TextSecondary
                        )
                        Column(modifier = Modifier.width(132.dp).padding(end = 6.dp)) {
                            Text(
                                text = tx.inGameName.ifBlank { "Player" },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (tx.ffUid.isNotBlank()) {
                                Text(
                                    text = "UID: ${tx.ffUid}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TableBodyCell(tx.userEmail.ifBlank { "-" }, 170.dp, TacticalCyan)
                        TableBodyCell(tx.parsedType.label, 104.dp, TextPrimary, TextAlign.Center)
                        TableBodyCell("₹${tx.amount}", 86.dp, statusColor, TextAlign.End, bold = true)
                        Box(
                            modifier = Modifier.width(94.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            StatusBadge(tx.parsedStatus.label.uppercase(), statusColor)
                        }
                        TableBodyCell(refDetails, 128.dp, SolarGold)
                        Column(modifier = Modifier.width(150.dp).padding(end = 6.dp)) {
                            Text(
                                text = verifierName,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = verifierRole,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier.width(82.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (proofBmp != null) {
                                Surface(
                                    color = TacticalCyan.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onZoomProof(tx, proofBmp) }
                                        .testTag("table_view_proof_${tx.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Default.ZoomIn, contentDescription = "View proof", tint = TacticalCyan, modifier = Modifier.size(14.dp))
                                        Text("View", style = MaterialTheme.typography.labelSmall, color = TacticalCyan, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                Text("-", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                        TableBodyCell(tx.note.ifBlank { "-" }, 180.dp, TextSecondary, maxLines = 2)
                    }
                    HorizontalDivider(color = BorderSteel.copy(alpha = 0.45f))
                }

                // Footer Total Row
                Row(
                    modifier = Modifier
                        .background(ObsidianBg.copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableBodyCell("SUM", 38.dp, SolarGold, TextAlign.Center, bold = true)
                    TableBodyCell("${transactions.size} rows", 138.dp, SolarGold, bold = true)
                    TableBodyCell("Approved: ₹$approvedSum", 132.dp, EmeraldWin, bold = true)
                    TableBodyCell("Rejected: ₹$rejectedSum", 170.dp, CrimsonFire, bold = true)
                    TableBodyCell("TOTAL ₹", 104.dp, SolarGold, TextAlign.Center, bold = true)
                    TableBodyCell("₹$totalAmount", 86.dp, SolarGold, TextAlign.End, bold = true)
                    TableBodyCell("-", 94.dp, TextMuted, TextAlign.Center)
                    TableBodyCell("-", 128.dp, TextMuted)
                    TableBodyCell("-", 150.dp, TextMuted)
                    TableBodyCell("-", 82.dp, TextMuted, TextAlign.Center)
                    TableBodyCell("All filtered transactions total", 180.dp, TextMuted)
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    width: Dp,
    align: TextAlign = TextAlign.Start
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = SolarGold,
        fontWeight = FontWeight.Bold,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(end = 6.dp)
    )
}

@Composable
private fun TableBodyCell(
    text: String,
    width: Dp,
    color: Color,
    align: TextAlign = TextAlign.Start,
    bold: Boolean = false,
    maxLines: Int = 1
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = align,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(end = 6.dp)
    )
}
