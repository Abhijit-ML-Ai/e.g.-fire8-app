package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FreeFireWeapons
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.util.NepalTimeHelper
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageStaffTournamentDialog(
    tournament: Tournament,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenRoomCredentials: () -> Unit,
    onCancelAndRefundAll: () -> Unit,
    onDeleteRoom: () -> Unit,
    onSaveAll: (
        title: String,
        mode: TournamentMode,
        mapName: String,
        teamType: String,
        entryFee: Long,
        perKillReward: Long,
        commissionPercent: Long,
        winningPrize: Long,
        maxSlots: Long,
        scheduledTimeText: String,
        rulesSummary: String,
        status: TournamentStatus,
        csRounds: Long,
        csDefaultCoin: Long,
        csLimitedAmmo: Boolean,
        csCharacterSkill: Boolean,
        csGunAttributes: Boolean,
        csFallDamage: Boolean,
        csAirdrop: Boolean,
        csAllGuns: Boolean,
        csAllowedGuns: List<String>
    ) -> Unit
) {
    val isUserCreated = tournament.isUserCreated
    var status by remember(tournament.id) { mutableStateOf(tournament.parsedStatus) }
    var mode by remember(tournament.id) {
        mutableStateOf(if (isUserCreated) TournamentMode.CLASH_SQUAD else tournament.parsedMode)
    }
    var title by remember(tournament.id) { mutableStateOf(tournament.title) }
    var mapName by remember(tournament.id) { mutableStateOf(tournament.mapName) }
    var teamType by remember(tournament.id) { mutableStateOf(tournament.teamType) }
    var entryFeeText by remember(tournament.id) { mutableStateOf(tournament.entryFee.toString()) }
    var perKillText by remember(tournament.id) { mutableStateOf(tournament.perKillReward.toString()) }
    var commText by remember(tournament.id) {
        mutableStateOf(if (isUserCreated) "20" else tournament.commissionPercent.toString())
    }
    var maxSlotsText by remember(tournament.id) { mutableStateOf(tournament.maxSlots.toString()) }
    var winningPrizeText by remember(tournament.id) { mutableStateOf(tournament.winningPrize.toString()) }
    var scheduleText by remember(tournament.id) { mutableStateOf(tournament.scheduledTimeText) }
    var rulesText by remember(tournament.id) { mutableStateOf(tournament.rulesSummary) }

    var csRounds by remember(tournament.id) { mutableLongStateOf(tournament.csRounds) }
    var csDefaultCoin by remember(tournament.id) { mutableLongStateOf(tournament.csDefaultCoin) }
    var unlimitedAmmo by remember(tournament.id) { mutableStateOf(!tournament.csLimitedAmmo) }
    var characterSkill by remember(tournament.id) { mutableStateOf(tournament.csCharacterSkill) }
    var gunAttributes by remember(tournament.id) { mutableStateOf(tournament.csGunAttributes) }
    var fallDamage by remember(tournament.id) { mutableStateOf(tournament.csFallDamage) }
    var airdrop by remember(tournament.id) { mutableStateOf(tournament.csAirdrop) }
    var allGuns by remember(tournament.id) { mutableStateOf(tournament.csAllGuns) }
    var selectedGuns by remember(tournament.id) { mutableStateOf(tournament.effectiveAllowedGuns.toSet()) }
    var showGunList by remember { mutableStateOf(false) }

    val entryFee = (entryFeeText.toLongOrNull() ?: tournament.entryFee).coerceIn(0L, 50000L)
    val perKill = (perKillText.toLongOrNull() ?: 0L).coerceIn(0L, 10000L)
    val comm = if (isUserCreated) 20L else (commText.toLongOrNull() ?: 20L).coerceIn(0L, 50L)
    val minSlots = maxOf(2L, tournament.joinedCount)
    val maxSlots = if (mode == TournamentMode.CLASH_SQUAD) {
        minSlots
    } else {
        (maxSlotsText.toLongOrNull() ?: tournament.maxSlots).coerceIn(minSlots, 100L)
    }
    val csCommAmount = Tournament.computeClashSquadCommission(entryFee, comm)
    val csAutoWinPrize = Tournament.computeClashSquadWinnerPrize(entryFee, comm)
    val winPrize = if (mode == TournamentMode.CLASH_SQUAD) {
        csAutoWinPrize
    } else {
        (winningPrizeText.toLongOrNull() ?: tournament.winningPrize).coerceIn(0L, 1000000L)
    }

    val canDeleteRoom = true

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Manage Custom Room", style = MaterialTheme.typography.headlineSmall, color = TacticalCyan)
                Text(
                    text = if (isUserCreated) {
                        "Host: ${tournament.createdByName.ifBlank { "Player" }} (User CS • ${tournament.joinedCount}/${tournament.maxSlots} Joined)"
                    } else {
                        "Staff Custom • ${tournament.joinedCount}/${tournament.maxSlots} Joined"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarAmber
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isUserCreated) {
                    Surface(
                        color = SolarAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = SolarGold, modifier = Modifier.size(16.dp))
                            Text(
                                "User-created Clash Squad room: Mode (CS) & 20% commission are locked; all other settings, status, ID/Pass, Cancel & Refund, and Delete are under Staff control.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarGold
                            )
                        }
                    }
                }

                // Quick Room ID/Pass + Cancel & Refund + Delete actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenRoomCredentials,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalCyan.copy(alpha = 0.18f),
                            contentColor = TacticalCyan
                        ),
                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Key, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Room ID/Pass", style = MaterialTheme.typography.labelLarge)
                    }
                    if (tournament.parsedStatus != TournamentStatus.CANCELLED) {
                        Button(
                            onClick = onCancelAndRefundAll,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonFire.copy(alpha = 0.2f),
                                contentColor = CrimsonFire
                            ),
                            border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manage_cancel_refund_${tournament.id}")
                        ) {
                            Icon(Icons.Default.Cancel, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cancel & Refund", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (canDeleteRoom) {
                    Button(
                        onClick = onDeleteRoom,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonFire,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manage_delete_room_${tournament.id}")
                    ) {
                        Icon(Icons.Default.DeleteForever, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Custom Room Permanently", fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = BorderSteel)

                Text("Room Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TournamentStatus.UPCOMING, TournamentStatus.LIVE, TournamentStatus.COMPLETED).forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.displayName) }
                        )
                    }
                }

                if (!isUserCreated) {
                    Text("Match Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TournamentMode.entries.forEach { m ->
                            FilterChip(
                                selected = mode == m,
                                onClick = {
                                    mode = m
                                    if (m == TournamentMode.CLASH_SQUAD && teamType !in listOf("1V1", "2V2", "3V3", "4V4")) {
                                        teamType = "1V1"
                                        maxSlotsText = maxOf(2L, tournament.joinedCount).toString()
                                    }
                                },
                                label = { Text(m.displayName) }
                            )
                        }
                    }
                }

                Text("Format", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                if (mode == TournamentMode.CLASH_SQUAD) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1V1", "2V2", "3V3", "4V4").forEach { fmt ->
                            FilterChip(
                                selected = teamType.equals(fmt, ignoreCase = true),
                                onClick = {
                                    val oldFmt = teamType.lowercase()
                                    val newFmt = fmt.lowercase()
                                    teamType = fmt
                                    maxSlotsText = minSlots.toString()
                                    if (title.contains(oldFmt, ignoreCase = true)) {
                                        title = title.replace(oldFmt, newFmt, ignoreCase = true)
                                    }
                                },
                                label = { Text(fmt) }
                            )
                        }
                    }
                    Text(
                        text = "2 Players only (1st Creator • 2nd Joiner)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TacticalCyan
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "SOLO" to "SOLO (48)",
                            "DUO" to "DUO (24 Places)",
                            "3V3" to "3v3 (16 Teams)",
                            "SQUAD" to "SQUAD (12 Teams)"
                        ).forEach { (fmt, label) ->
                            FilterChip(
                                selected = teamType.equals(fmt, ignoreCase = true),
                                onClick = {
                                    teamType = fmt
                                    val recSlots = maxOf(minSlots, Tournament.recommendedFullMapSlots(fmt))
                                    maxSlotsText = recSlots.toString()
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text(
                        text = Tournament.fullMapFormatDescription(teamType),
                        style = MaterialTheme.typography.bodySmall,
                        color = TacticalCyan
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Match Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mapName,
                        onValueChange = { if (it.length <= 40) mapName = it },
                        label = { Text("Map") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = teamType,
                        onValueChange = { if (it.length <= 20) teamType = it },
                        label = { Text("Format") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = entryFeeText,
                        onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 5) entryFeeText = it },
                        label = { Text("Entry ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (mode == TournamentMode.FULL_MAP) {
                        OutlinedTextField(
                            value = maxSlotsText,
                            onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 3) maxSlotsText = it },
                            label = { Text("Max Slots (min $minSlots)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mode == TournamentMode.FULL_MAP) {
                        OutlinedTextField(
                            value = perKillText,
                            onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 5) perKillText = it },
                            label = { Text("Per Kill ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = if (isUserCreated) "20" else commText,
                        onValueChange = { if (!isUserCreated && it.all { c -> c.isDigit() } && it.length <= 2) commText = it },
                        readOnly = isUserCreated,
                        label = { Text(if (isUserCreated) "Comm % (Locked)" else "Comm %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (mode == TournamentMode.FULL_MAP) {
                    OutlinedTextField(
                        value = winningPrizeText,
                        onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 7) winningPrizeText = it },
                        label = { Text("Booyah / Winner Prize ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "CS Winner Prize: ₹$winPrize (2-Side Pool ₹${entryFee * 2L} - $comm% Comm ₹$csCommAmount)",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldWin,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (mode == TournamentMode.CLASH_SQUAD) {
                    HorizontalDivider(color = BorderSteel)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                        Text("Clash Squad Custom Settings & Guns", style = MaterialTheme.typography.labelLarge, color = TacticalCyan)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7L, 11L, 13L, 15L).forEach { rnd ->
                            FilterChip(selected = csRounds == rnd, onClick = { csRounds = rnd }, label = { Text("$rnd Rds") })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(500L, 1500L, 3000L, 9999L).forEach { coin ->
                            FilterChip(selected = csDefaultCoin == coin, onClick = { csDefaultCoin = coin }, label = { Text("Coin $coin") })
                        }
                    }
                    StaffSettingSwitch("Unlimited Ammo", unlimitedAmmo) { unlimitedAmmo = it }
                    StaffSettingSwitch("Character Skill", characterSkill) { characterSkill = it }
                    StaffSettingSwitch("Gun Attributes", gunAttributes) { gunAttributes = it }
                    StaffSettingSwitch("Fall Damage", fallDamage) { fallDamage = it }
                    StaffSettingSwitch("Airdrop", airdrop) { airdrop = it }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = allGuns,
                            onClick = { allGuns = true; selectedGuns = FreeFireWeapons.ALL_GUNS.toSet() },
                            label = { Text("All ${FreeFireWeapons.ALL_GUNS.size} Guns") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldWin.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldWin
                            )
                        )
                        FilterChip(
                            selected = !allGuns && selectedGuns == FreeFireWeapons.ONE_TAP_PRESET.toSet(),
                            onClick = { allGuns = false; selectedGuns = FreeFireWeapons.ONE_TAP_PRESET.toSet() },
                            label = { Text("One-Tap") }
                        )
                        FilterChip(
                            selected = !allGuns && selectedGuns == FreeFireWeapons.SMG_SHOTGUN_PRESET.toSet(),
                            onClick = { allGuns = false; selectedGuns = FreeFireWeapons.SMG_SHOTGUN_PRESET.toSet() },
                            label = { Text("SMG+SG") }
                        )
                        FilterChip(
                            selected = showGunList,
                            onClick = { showGunList = !showGunList },
                            label = { Text(if (showGunList) "Hide Guns" else "Pick Individual Guns") }
                        )
                    }
                    if (showGunList) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FreeFireWeapons.ALL_GUNS.forEach { gun ->
                                val isSelected = allGuns || selectedGuns.contains(gun)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        val updated = if (allGuns) {
                                            FreeFireWeapons.ALL_GUNS.toMutableSet().apply { remove(gun) }
                                        } else {
                                            selectedGuns.toMutableSet().apply {
                                                if (contains(gun)) remove(gun) else add(gun)
                                            }
                                        }
                                        allGuns = updated.size == FreeFireWeapons.ALL_GUNS.size
                                        selectedGuns = updated
                                    },
                                    label = { Text(gun, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = scheduleText,
                        onValueChange = { if (it.length <= 80) scheduleText = it },
                        label = { Text("Schedule Time (Nepal NPT)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = false,
                        onClick = { scheduleText = NepalTimeHelper.currentNepalTimeFormatted() },
                        label = { Text("Now (NPT)") }
                    )
                }
                OutlinedTextField(
                    value = rulesText,
                    onValueChange = { if (it.length <= 1500) rulesText = it },
                    label = { Text("Match Rules") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalGuns = if (allGuns || selectedGuns.isEmpty()) {
                        FreeFireWeapons.ALL_GUNS
                    } else {
                        FreeFireWeapons.ALL_GUNS.filter { selectedGuns.contains(it) }
                    }
                    onSaveAll(
                        title,
                        mode,
                        mapName,
                        teamType,
                        entryFee,
                        perKill,
                        comm,
                        winPrize,
                        maxSlots,
                        scheduleText,
                        rulesText,
                        status,
                        csRounds,
                        csDefaultCoin,
                        !unlimitedAmmo,
                        characterSkill,
                        gunAttributes,
                        fallDamage,
                        airdrop,
                        allGuns || selectedGuns.size == FreeFireWeapons.ALL_GUNS.size,
                        finalGuns
                    )
                },
                enabled = !isBusy && title.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                modifier = Modifier.testTag("save_staff_manage_button")
            ) {
                Text("Save All", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun StaffSettingSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
