package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DisputeStatus
import com.example.data.model.DisputeTicket
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminDisputeTicketsContent(
    tickets: List<DisputeTicket>,
    isBusy: Boolean,
    onUpdateTicket: (DisputeTicket, DisputeStatus, String) -> Unit,
    canDelete: Boolean = false,
    onDeleteTicket: (DisputeTicket) -> Unit = {}
) {
    var filterStatus by remember { mutableStateOf<DisputeStatus?>(null) }
    var editingTicket by remember { mutableStateOf<DisputeTicket?>(null) }
    var deletingTicket by remember { mutableStateOf<DisputeTicket?>(null) }
    var zoomedProof by remember { mutableStateOf<Pair<DisputeTicket, ImageBitmap>?>(null) }

    val filtered = remember(tickets, filterStatus) {
        if (filterStatus == null) tickets else tickets.filter { it.parsedStatus == filterStatus }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = filterStatus == null,
                    onClick = { filterStatus = null },
                    label = { Text("All (${tickets.size})") }
                )
                FilterChip(
                    selected = filterStatus == DisputeStatus.OPEN,
                    onClick = { filterStatus = DisputeStatus.OPEN },
                    label = { Text("Open (${tickets.count { it.parsedStatus == DisputeStatus.OPEN }})") }
                )
                FilterChip(
                    selected = filterStatus == DisputeStatus.RESOLVED,
                    onClick = { filterStatus = DisputeStatus.RESOLVED },
                    label = { Text("Resolved") }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyArenaBox(
                    icon = { Icon(Icons.Default.SupportAgent, null, tint = EmeraldWin, modifier = Modifier.size(36.dp)) },
                    title = "No user dispute tickets",
                    subtitle = "Disputes raised by players from Profile or Matches will appear here for review and reply."
                )
            }
        } else {
            items(filtered, key = { it.id }) { ticket ->
                val statusColor = when (ticket.parsedStatus) {
                    DisputeStatus.OPEN -> SolarAmber
                    DisputeStatus.IN_REVIEW -> TacticalCyan
                    DisputeStatus.RESOLVED -> EmeraldWin
                    DisputeStatus.REJECTED -> CrimsonFire
                }
                val bmp = remember(ticket.proofScreenshotBase64) { decodeQrBase64(ticket.proofScreenshotBase64) }

                Surface(
                    color = SlateCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ticket.parsedCategory.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalCyan
                                )
                                Text(
                                    text = ticket.subject,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SolarAmber
                                )
                            }
                            StatusBadge(ticket.parsedStatus.label.uppercase(), statusColor)
                        }

                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSteel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "Player: ${ticket.inGameName.ifBlank { "Player" }} (UID: ${ticket.ffUid.ifBlank { "-" }})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Text("Gmail: ${ticket.userEmail}", style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
                                if (ticket.tournamentTitle.isNotBlank()) {
                                    Text("Match: ${ticket.tournamentTitle}", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                                }
                            }
                        }

                        Text(ticket.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                        bmp?.let { image ->
                            ZoomableProofThumbnail(
                                bitmap = image,
                                label = "Tap to Zoom",
                                contentDescription = "Dispute proof from ${ticket.inGameName}",
                                onClick = { zoomedProof = ticket to image },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (ticket.adminResponse.isNotBlank()) {
                            Text(
                                text = "Reply: ${ticket.adminResponse}",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val dateStr = ticket.createdAt?.toDate()?.let {
                                SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(it)
                            } ?: "Just now"
                            Text(dateStr, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (canDelete) {
                                    TextButton(
                                        onClick = { deletingTicket = ticket },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.textButtonColors(contentColor = CrimsonFire),
                                        modifier = Modifier.testTag("delete_dispute_ticket_${ticket.id}")
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(16.dp))
                                        Text(" Delete")
                                    }
                                }
                                Button(
                                    onClick = { editingTicket = ticket },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                                    modifier = Modifier.testTag("manage_dispute_ticket_${ticket.id}")
                                ) {
                                    Text("Review / Reply", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    zoomedProof?.let { (ticket, bmp) ->
        ZoomableProofDialog(
            title = "Dispute Proof • ${ticket.subject}",
            subtitle = "${ticket.inGameName} • ${ticket.userEmail}",
            bitmap = bmp,
            onDismiss = { zoomedProof = null }
        )
    }

    editingTicket?.let { ticket ->
        var newStatus by remember(ticket.id) { mutableStateOf(ticket.parsedStatus) }
        var replyText by remember(ticket.id) { mutableStateOf(ticket.adminResponse) }

        AlertDialog(
            onDismissRequest = { editingTicket = null },
            title = { Text("Update Dispute Ticket", style = MaterialTheme.typography.headlineSmall, color = TacticalCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(ticket.subject, style = MaterialTheme.typography.titleSmall, color = SolarAmber)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(DisputeStatus.IN_REVIEW, DisputeStatus.RESOLVED, DisputeStatus.REJECTED).forEach { st ->
                            FilterChip(
                                selected = newStatus == st,
                                onClick = { newStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { if (it.length <= 1000) replyText = it },
                        label = { Text("Reply / Resolution Note") },
                        placeholder = { Text("Explain decision or action taken...") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dispute_admin_reply_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateTicket(ticket, newStatus, replyText.trim())
                        editingTicket = null
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                    modifier = Modifier.testTag("save_dispute_resolution_button")
                ) {
                    Text("Save Status", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTicket = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    deletingTicket?.let { ticket ->
        AlertDialog(
            onDismissRequest = { deletingTicket = null },
            title = { Text("Delete Dispute Ticket?", style = MaterialTheme.typography.headlineSmall, color = CrimsonFire) },
            text = {
                Text(
                    "Permanently delete \"${ticket.subject}\" from ${ticket.inGameName.ifBlank { ticket.userEmail }}? This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTicket(ticket)
                        deletingTicket = null
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_delete_dispute_button")
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTicket = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
