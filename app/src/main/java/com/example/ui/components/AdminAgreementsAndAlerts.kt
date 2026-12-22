package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdminAlert
import com.example.data.model.UserProfile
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

@Composable
fun AdminSignedAgreementsContent(
    allUsers: List<UserProfile>,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val dbId = remember(context) { context.getString(R.string.firestore_database_id) }
    val signedUsers = remember(allUsers) {
        allUsers
            .filter { it.agreementAccepted || it.agreementSignatureData.isNotBlank() || it.agreementSignatureName.isNotBlank() }
            .sortedByDescending { it.agreementAcceptedAt?.toDate()?.time ?: 0L }
    }
    val unsignedCount = (allUsers.size - signedUsers.size).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Storage, contentDescription = "Database Info", tint = TacticalCyan, modifier = Modifier.size(20.dp))
                        Text("DATABASE ACCESS (FIRESTORE)", style = MaterialTheme.typography.labelLarge, color = TacticalCyan, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Every signed agreement, signature, deposit proof, dispute, and staff alert is stored in Cloud Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    CopyableCredentialRow("Project ID", "gen-lang-client-0588868877", onCopied = onShowMessage)
                    CopyableCredentialRow("Database ID", dbId, onCopied = onShowMessage)
                    Text(
                        text = "Console: console.firebase.google.com → Build → Firestore Database → pick Database ID above → collections: users, transactions, disputes, admin_alerts, app_config",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        item {
            Surface(
                color = SlateCard,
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(signedUsers.size.toString(), style = MaterialTheme.typography.titleLarge, color = EmeraldWin, fontWeight = FontWeight.Bold)
                        Text("Signed", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(unsignedCount.toString(), style = MaterialTheme.typography.titleLarge, color = SolarAmber, fontWeight = FontWeight.Bold)
                        Text("Pending", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(allUsers.size.toString(), style = MaterialTheme.typography.titleLarge, color = TacticalCyan, fontWeight = FontWeight.Bold)
                        Text("Total Users", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }

        if (signedUsers.isEmpty()) {
            item {
                EmptyArenaBox(
                    icon = { Icon(Icons.Default.Draw, null, tint = TacticalCyan, modifier = Modifier.size(36.dp)) },
                    title = "No signed agreements yet",
                    subtitle = "When users accept the agreement and sign on login, their signature appears here and in Firestore /users."
                )
            }
        } else {
            items(signedUsers, key = { "agreement_${it.userId}" }) { user ->
                SignedAgreementCard(user = user)
            }
        }
    }
}

@Composable
private fun SignedAgreementCard(user: UserProfile) {
    val strokes = remember(user.agreementSignatureData) {
        parseDrawnSignatureStrokes(user.agreementSignatureData)
    }
    val signedAt = formatNptDateTime(user.agreementAcceptedAt?.toDate())

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("signed_agreement_card_${user.userId}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.inGameName.ifBlank { user.displayName.ifBlank { "Player" } },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(user.email, style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                }
                StatusBadge("v${user.agreementVersion.ifBlank { "1.1" }} • ${user.agreementSignatureType.ifBlank { "SIGNED" }}", EmeraldWin)
            }

            Text(
                text = "FF UID: ${user.ffUid.ifBlank { "-" }} • Signed: $signedAt",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )

            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderSteel),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                if (strokes.isNotEmpty()) {
                    val inkColor = TacticalCyan
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        strokes.forEach { stroke ->
                            if (stroke.size >= 2) {
                                val path = Path().apply {
                                    moveTo(stroke.first().x * size.width, stroke.first().y * size.height)
                                    for (i in 1 until stroke.size) {
                                        lineTo(stroke[i].x * size.width, stroke[i].y * size.height)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = inkColor,
                                    style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = user.agreementSignatureName.ifBlank {
                                user.agreementSignatureData.removePrefix("TYPED:").ifBlank { "Verified Signature" }
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = SolarGold,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun parseDrawnSignatureStrokes(raw: String): List<List<Offset>> {
    if (!raw.startsWith("DRAWN:")) return emptyList()
    val payload = raw.removePrefix("DRAWN:").trim()
    if (payload.isEmpty()) return emptyList()
    return payload.split("|").mapNotNull { strokeStr ->
        val pts = strokeStr.split(";").mapNotNull { pair ->
            val parts = pair.split(",")
            if (parts.size != 2) return@mapNotNull null
            val x = parts[0].toFloatOrNull() ?: return@mapNotNull null
            val y = parts[1].toFloatOrNull() ?: return@mapNotNull null
            Offset((x / 1000f).coerceIn(0f, 1f), (y / 1000f).coerceIn(0f, 1f))
        }
        if (pts.size >= 2) pts else null
    }
}

@Composable
fun AdminStaffAlertsContent(
    alerts: List<AdminAlert>,
    isBusy: Boolean,
    onMarkRead: (String) -> Unit,
    onClearAll: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "ADMIN-ONLY STAFF ALERTS",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrimsonFire,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Only you (Admin) receive alerts when Staff approves/rejects deposits or rejects withdrawals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (alerts.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearAll,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_alerts_clear_all")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear all alerts", tint = CrimsonFire, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", color = CrimsonFire)
                    }
                }
            }
        }

        if (alerts.isEmpty()) {
            item {
                EmptyArenaBox(
                    icon = { Icon(Icons.Default.NotificationsActive, null, tint = EmeraldWin, modifier = Modifier.size(36.dp)) },
                    title = "No staff alerts",
                    subtitle = "Whenever a Staff member approves or rejects a deposit (or rejects a withdrawal), you get an instant alert here and in your phone notification bar."
                )
            }
        } else {
            items(alerts, key = { "alert_${it.id}" }) { alert ->
                val isApproved = alert.action.equals("APPROVED", ignoreCase = true)
                val accent = if (isApproved) EmeraldWin else CrimsonFire
                Surface(
                    color = if (alert.readByAdmin) SlateCard else accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (alert.readByAdmin) BorderSteel else accent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_alert_card_${alert.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge("${alert.txType} ${alert.action}", accent)
                                if (!alert.readByAdmin) {
                                    StatusBadge("NEW", SolarAmber)
                                }
                            }
                            Text("₹${alert.amount}", style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Staff: ${alert.staffName.ifBlank { alert.staffEmail }} (${alert.staffEmail})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TacticalCyan,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Player: ${alert.playerName.ifBlank { alert.playerEmail }} (${alert.playerEmail})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        if (alert.note.isNotBlank()) {
                            Text("Note: ${alert.note}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(formatNptDateTime(alert.createdAt?.toDate()), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            if (!alert.readByAdmin) {
                                Button(
                                    onClick = { onMarkRead(alert.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mark Read", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
