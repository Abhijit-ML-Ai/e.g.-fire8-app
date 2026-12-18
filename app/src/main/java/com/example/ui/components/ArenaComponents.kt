package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CompletedMatch
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.ArenaRepository
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ModeBadge(mode: TournamentMode) {
    val color = if (mode == TournamentMode.FULL_MAP) SolarAmber else TacticalCyan
    StatusBadge(text = mode.displayName.uppercase(), color = color)
}

@Composable
fun TournamentStatusBadge(status: TournamentStatus) {
    val color = when (status) {
        TournamentStatus.UPCOMING -> EmeraldWin
        TournamentStatus.LIVE -> CrimsonFire
        TournamentStatus.COMPLETED -> TacticalCyan
        TournamentStatus.CANCELLED -> TextMuted
    }
    StatusBadge(text = status.displayName.uppercase(), color = color)
}

@Composable
fun RoleBadge(role: UserRole) {
    val color = when (role) {
        UserRole.ADMIN -> CrimsonFire
        UserRole.STAFF -> TacticalCyan
        UserRole.USER -> SolarAmber
    }
    Surface(
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = if (role == UserRole.ADMIN) Icons.Default.Shield else Icons.Default.VerifiedUser,
                contentDescription = role.label,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = role.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
fun PlayerIdentityPill(
    profile: UserProfile,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SlateCard,
        border = BorderStroke(1.dp, BorderSteel),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (profile.inGameName.isNotBlank()) "IGN: ${profile.inGameName}" else "IGN: Not Set",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (profile.inGameName.isNotBlank()) SolarAmber else CrimsonFire,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val effectiveRole = if (profile.email.equals(ArenaRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                    UserRole.ADMIN
                } else {
                    profile.parsedRole
                }
                RoleBadge(effectiveRole)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "FF UID: ${profile.ffUid.ifBlank { "Tap Profile to set" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
                Text(
                    text = profile.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
fun CopyableCredentialRow(
    label: String,
    value: String,
    onCopied: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSteel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = TacticalCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(value))
                    onCopied("$label copied")
                },
                modifier = Modifier.testTag("copy_${label.lowercase().replace(" ", "_")}")
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = SolarAmber,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun EditIdentityDialog(
    initialDisplayName: String,
    initialIgn: String,
    initialFfUid: String,
    email: String,
    onDismiss: () -> Unit,
    onSave: (displayName: String, ign: String, ffUid: String) -> Unit
) {
    var displayName by remember { mutableStateOf(initialDisplayName) }
    var ign by remember { mutableStateOf(initialIgn) }
    var ffUid by remember { mutableStateOf(initialFfUid) }
    val validIgn = ign.trim().length in 2..32
    val validUid = ffUid.trim().length in 4..24 && ffUid.trim().all { it.isDigit() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Free Fire Identity", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Gmail: $email",
                    style = MaterialTheme.typography.labelMedium,
                    color = TacticalCyan
                )
                OutlinedTextField(
                    value = ign,
                    onValueChange = { if (it.length <= 32) ign = it },
                    label = { Text("Free Fire In-Game Name (IGN)") },
                    placeholder = { Text("e.g. FIRE8_PRO_99") },
                    singleLine = true,
                    isError = ign.isNotEmpty() && !validIgn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ign_input")
                )
                OutlinedTextField(
                    value = ffUid,
                    onValueChange = { input ->
                        if (input.length <= 24 && input.all { it.isDigit() }) ffUid = input
                    },
                    label = { Text("Free Fire UID (Numeric)") },
                    placeholder = { Text("e.g. 2145987630") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = ffUid.isNotEmpty() && !validUid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ff_uid_input")
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 80) displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, ign, ffUid) },
                enabled = validIgn && validUid,
                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber),
                modifier = Modifier.testTag("save_identity_button")
            ) {
                Text("Save Identity", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EmptyArenaBox(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String
) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderSteel),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.padding(4.dp)) { icon() }
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
fun CompletedMatchCard(
    match: CompletedMatch,
    currentUserId: String? = null,
    showPrivatePlayerView: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("completed_match_card_${match.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ModeBadge(match.parsedMode)
                    StatusBadge("${match.mapName.uppercase()} • ${match.teamType}", TextPrimary)
                }
                TournamentStatusBadge(TournamentStatus.COMPLETED)
            }
            Text(
                text = match.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showPrivatePlayerView) {
                val paidAmount = if (!currentUserId.isNullOrBlank()) {
                    match.paidAmountFor(currentUserId)
                } else {
                    match.entryFee.coerceAtLeast(0L)
                }
                val wonAmount = if (!currentUserId.isNullOrBlank()) {
                    match.wonAmountFor(currentUserId)
                } else {
                    0L
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Paid: ₹$paidAmount",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarAmber,
                        modifier = Modifier.testTag("completed_match_paid_${match.id}")
                    )
                    Text(
                        text = "Won: ₹$wonAmount",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (wonAmount > 0L) EmeraldWin else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("completed_match_won_${match.id}")
                    )
                }
            } else {
                Text(
                    text = "Entry ₹${match.entryFee} • Joined ${match.joinedCount} • Total Paid ₹${match.totalDistributed}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SolarAmber
                )
                if (match.winnersSummary.isNotBlank()) {
                    Text(
                        text = match.winnersSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldWin
                    )
                } else if (match.winnerName.isNotBlank()) {
                    Text(
                        text = "Winner: ${match.winnerName} (₹${match.winningPrize})",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldWin
                    )
                }
            }
        }
    }
}
