package com.example.ui.components

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.AiCeoService
import com.example.data.model.TournamentMode
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

data class NewCustomRoomParams(
    val title: String,
    val mode: TournamentMode,
    val mapName: String,
    val teamType: String,
    val entryFee: Long,
    val perKillReward: Long,
    val commissionPercent: Long,
    val winningPrize: Long,
    val maxSlots: Long,
    val scheduledTimeText: String,
    val rulesSummary: String
)

private val ROOM_MAPS = listOf("Bermuda", "Purgatory", "Kalahari", "Alpine", "NeXTerra")
private val FULL_MAP_TEAMS = listOf("SOLO" to 48L, "DUO" to 24L, "SQUAD" to 12L)
private val CS_TEAMS = listOf("1v1", "2v2", "3v3", "4v4")

@Composable
fun AiCreateCustomRoomDialog(
    ceoService: AiCeoService,
    snapshotText: String,
    onCreateRoom: (NewCustomRoomParams) -> Unit,
    onAppCheckError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(TournamentMode.FULL_MAP) }
    var title by remember { mutableStateOf("Fire8 Evening Bermuda") }
    var mapName by remember { mutableStateOf("Bermuda") }
    var teamType by remember { mutableStateOf("SOLO") }
    var maxSlotsText by remember { mutableStateOf("48") }
    var entryFeeText by remember { mutableStateOf("30") }
    var perKillText by remember { mutableStateOf("10") }
    var commissionText by remember { mutableStateOf("20") }
    var winningPrizeText by remember { mutableStateOf("400") }
    var scheduleText by remember { mutableStateOf("Today 8:00 PM NPT") }
    var rulesText by remember { mutableStateOf("Mobile only. No hacks or teaming. Join with registered IGN & UID.") }
    var goalHint by remember { mutableStateOf("") }
    var drafting by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateCard,
        title = {
            Text(
                "Make Custom Room (RoomOps AI)",
                style = MaterialTheme.typography.titleMedium,
                color = SolarGold,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Set up a custom match manually or let RoomOps AI suggest balanced entry/prize settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == TournamentMode.FULL_MAP,
                        onClick = {
                            mode = TournamentMode.FULL_MAP
                            teamType = "SOLO"
                            maxSlotsText = "48"
                            perKillText = "10"
                        },
                        label = { Text("Full Map") }
                    )
                    FilterChip(
                        selected = mode == TournamentMode.CLASH_SQUAD,
                        onClick = {
                            mode = TournamentMode.CLASH_SQUAD
                            teamType = "1v1"
                            maxSlotsText = "2"
                            perKillText = "0"
                            val fee = entryFeeText.toLongOrNull() ?: 50L
                            winningPrizeText = (fee * 2 * 9 / 10).coerceAtLeast(fee).toString()
                        },
                        label = { Text("Clash Squad") }
                    )
                }

                OutlinedTextField(
                    value = goalHint,
                    onValueChange = { if (it.length <= 160) goalHint = it },
                    label = { Text("Optional AI note (e.g. Friday ₹50 pro lobby)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        if (drafting) return@OutlinedButton
                        drafting = true
                        localError = null
                        scope.launch {
                            try {
                                val draft = ceoService.draftCustomRoom(
                                    goal = goalHint.trim(),
                                    preferredMode = mode.name,
                                    snapshotText = snapshotText
                                )
                                mode = if (draft.mode == "CLASH_SQUAD") TournamentMode.CLASH_SQUAD else TournamentMode.FULL_MAP
                                title = draft.title
                                mapName = if (draft.mapName in ROOM_MAPS) draft.mapName else "Bermuda"
                                teamType = draft.teamType
                                maxSlotsText = draft.maxSlots.toString()
                                entryFeeText = draft.entryFee.toString()
                                perKillText = draft.perKillReward.toString()
                                commissionText = draft.commissionPercent.toString()
                                winningPrizeText = draft.winningPrize.toString()
                                scheduleText = draft.scheduledTimeText
                                rulesText = draft.rulesSummary
                            } catch (e: TimeoutCancellationException) {
                                localError = "AI draft timed out. You can still create the room manually below."
                                Log.e("AiCreateRoom", "AI room draft timed out", e)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                val msg = AiCeoService.formatError(e)
                                localError = msg
                                Log.e("AiCreateRoom", "AI room draft failed: $msg", e)
                                if (AiCeoService.isAppCheckError(e)) {
                                    onAppCheckError(msg)
                                }
                            } finally {
                                drafting = false
                            }
                        }
                    },
                    enabled = !drafting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (drafting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Drafting room...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = SolarAmber)
                        Spacer(Modifier.width(6.dp))
                        Text("Auto-Draft with AI", color = SolarAmber)
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    label = { Text("Room Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ai_room_title_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ROOM_MAPS) { m ->
                        FilterChip(
                            selected = mapName == m,
                            onClick = { mapName = m },
                            label = { Text(m) }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (mode == TournamentMode.FULL_MAP) {
                        items(FULL_MAP_TEAMS) { (label, defaultSlots) ->
                            FilterChip(
                                selected = teamType.equals(label, ignoreCase = true),
                                onClick = {
                                    teamType = label
                                    maxSlotsText = defaultSlots.toString()
                                },
                                label = { Text(label) }
                            )
                        }
                    } else {
                        items(CS_TEAMS) { label ->
                            FilterChip(
                                selected = teamType.equals(label, ignoreCase = true),
                                onClick = {
                                    teamType = label
                                    maxSlotsText = "2"
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = entryFeeText,
                        onValueChange = { if (it.length <= 5 && it.all(Char::isDigit)) entryFeeText = it },
                        label = { Text("Entry (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxSlotsText,
                        onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) maxSlotsText = it },
                        label = { Text("Slots") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = winningPrizeText,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) winningPrizeText = it },
                        label = { Text("Win Prize (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (mode == TournamentMode.CLASH_SQUAD) "0" else perKillText,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) perKillText = it },
                        enabled = mode != TournamentMode.CLASH_SQUAD,
                        label = { Text("Per Kill (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commissionText,
                        onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) commissionText = it },
                        label = { Text("Fee %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = scheduleText,
                        onValueChange = { if (it.length <= 40) scheduleText = it },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f)
                    )
                }

                OutlinedTextField(
                    value = rulesText,
                    onValueChange = { if (it.length <= 300) rulesText = it },
                    label = { Text("Rules") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                localError?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = CrimsonFire)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entryFee = entryFeeText.toLongOrNull() ?: 0L
                    val maxSlots = maxSlotsText.toLongOrNull() ?: 0L
                    val winPrize = winningPrizeText.toLongOrNull() ?: 0L
                    val perKill = if (mode == TournamentMode.CLASH_SQUAD) 0L else (perKillText.toLongOrNull() ?: 0L)
                    val comm = (commissionText.toLongOrNull() ?: 20L).coerceIn(0L, 50L)
                    when {
                        title.trim().length < 3 -> localError = "Enter a room title (min 3 chars)."
                        entryFee !in 1L..10_000L -> localError = "Enter a valid entry fee."
                        maxSlots !in 2L..100L -> localError = "Slots must be between 2 and 100."
                        winPrize < 0L -> localError = "Winning prize cannot be negative."
                        else -> {
                            onCreateRoom(
                                NewCustomRoomParams(
                                    title = title.trim(),
                                    mode = mode,
                                    mapName = mapName,
                                    teamType = teamType,
                                    entryFee = entryFee,
                                    perKillReward = perKill,
                                    commissionPercent = comm,
                                    winningPrize = winPrize,
                                    maxSlots = maxSlots,
                                    scheduledTimeText = scheduleText.trim().ifBlank { "Today 8:00 PM NPT" },
                                    rulesSummary = rulesText.trim()
                                )
                            )
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_ai_create_room_button")
            ) {
                Text("Create Room", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
