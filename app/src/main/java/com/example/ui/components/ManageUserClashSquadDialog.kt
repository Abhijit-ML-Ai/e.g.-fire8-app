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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.SportsEsports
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
import androidx.compose.ui.unit.dp
import com.example.data.model.FreeFireWeapons
import com.example.data.model.Tournament
import com.example.util.NepalTimeHelper
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageUserClashSquadDialog(
    tournament: Tournament,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveSettings: (
        title: String,
        mapName: String,
        teamType: String,
        winningPrize: Long,
        maxSlots: Long,
        scheduledTimeText: String,
        rulesSummary: String,
        csRounds: Long,
        csDefaultCoin: Long,
        csLimitedAmmo: Boolean,
        csCharacterSkill: Boolean,
        csGunAttributes: Boolean,
        csFallDamage: Boolean,
        csAirdrop: Boolean,
        csAllGuns: Boolean,
        csAllowedGuns: List<String>,
        csHeadshotOnly: Boolean
    ) -> Unit,
    onCancelMistakeRoom: () -> Unit
) {
    var title by remember(tournament.id) { mutableStateOf(tournament.title) }
    var mapName by remember(tournament.id) { mutableStateOf(tournament.mapName) }
    var teamType by remember(tournament.id) { mutableStateOf(tournament.teamType) }
    val maxSlots = maxOf(2L, tournament.joinedCount)
    var scheduleText by remember(tournament.id) { mutableStateOf(tournament.scheduledTimeText) }
    var rulesText by remember(tournament.id) { mutableStateOf(tournament.rulesSummary) }

    var csRounds by remember(tournament.id) { mutableLongStateOf(tournament.csRounds) }
    var csDefaultCoin by remember(tournament.id) { mutableLongStateOf(tournament.csDefaultCoin) }
    var unlimitedAmmo by remember(tournament.id) { mutableStateOf(!tournament.csLimitedAmmo) }
    var characterSkill by remember(tournament.id) { mutableStateOf(tournament.csCharacterSkill) }
    var gunAttributes by remember(tournament.id) { mutableStateOf(tournament.csGunAttributes) }
    var fallDamage by remember(tournament.id) { mutableStateOf(tournament.csFallDamage) }
    var airdrop by remember(tournament.id) { mutableStateOf(tournament.csAirdrop) }
    var headshotOnly by remember(tournament.id) { mutableStateOf(tournament.csHeadshotOnly) }

    var allGuns by remember(tournament.id) { mutableStateOf(tournament.csAllGuns) }
    var selectedGuns by remember(tournament.id) {
        mutableStateOf(tournament.effectiveAllowedGuns.toSet())
    }
    var showGunList by remember { mutableStateOf(false) }

    val winPrize = Tournament.computeClashSquadWinnerPrize(tournament.entryFee, 20L)
    val canSelfCancel = tournament.joinedCount <= 1L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Manage Room Settings", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Fix mistakes in your Clash Squad room (${tournament.joinedCount}/${tournament.maxSlots} Joined)",
                    style = MaterialTheme.typography.labelMedium,
                    color = TacticalCyan
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Winner Prize: ₹$winPrize",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldWin,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$teamType • 2 Players (Creator + Joiner) • Entry Fee: ₹${tournament.entryFee}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SolarAmber
                        )
                    }
                }

                Text("Team Format", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1V1", "2V2", "3V3", "4V4").forEach { fmt ->
                        FilterChip(
                            selected = teamType == fmt,
                            onClick = { teamType = fmt },
                            label = { Text(fmt) },
                            modifier = Modifier.testTag("manage_cs_format_$fmt")
                        )
                    }
                }
                Text(
                    text = "2 Players only (1st Creator • 2nd Joiner) — Invite friends inside Free Fire.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TacticalCyan
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Room Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manage_cs_title_input")
                )

                Text("Clash Squad Map", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Bermuda", "Purgatory", "Kalahari", "Alpine", "NeXTerra", "Random").forEach { map ->
                        FilterChip(
                            selected = mapName == map,
                            onClick = { mapName = map },
                            label = { Text(map) }
                        )
                    }
                }

                HorizontalDivider(color = BorderSteel)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(18.dp))
                    Text("Custom Room Settings", style = MaterialTheme.typography.titleSmall, color = TacticalCyan)
                }

                Text("Rounds", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7L, 11L, 13L, 15L).forEach { rnd ->
                        FilterChip(
                            selected = csRounds == rnd,
                            onClick = { csRounds = rnd },
                            label = { Text("$rnd Rds") }
                        )
                    }
                }

                Text("Default Coin", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(500L, 1500L, 3000L, 9999L).forEach { coin ->
                        FilterChip(
                            selected = csDefaultCoin == coin,
                            onClick = { csDefaultCoin = coin },
                            label = { Text(coin.toString()) }
                        )
                    }
                }

                ManageSwitchRow("Unlimited Ammo", unlimitedAmmo) { unlimitedAmmo = it }
                ManageSwitchRow("Character Skill", characterSkill) { characterSkill = it }
                ManageSwitchRow("Gun Attributes", gunAttributes) { gunAttributes = it }
                ManageSwitchRow("Fall Damage", fallDamage) { fallDamage = it }
                ManageSwitchRow("Airdrop", airdrop) { airdrop = it }
                ManageSwitchRow("Headshot Only", headshotOnly) { headshotOnly = it }

                HorizontalDivider(color = BorderSteel)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                    Text(
                        "Allowed Guns (${if (allGuns) "All ${FreeFireWeapons.ALL_GUNS.size}" else "${selectedGuns.size}"})",
                        style = MaterialTheme.typography.titleSmall,
                        color = SolarAmber
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = allGuns,
                        onClick = {
                            allGuns = true
                            selectedGuns = FreeFireWeapons.ALL_GUNS.toSet()
                        },
                        label = { Text("All Guns") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldWin.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldWin
                        )
                    )
                    FilterChip(
                        selected = !allGuns && selectedGuns == FreeFireWeapons.ONE_TAP_PRESET.toSet(),
                        onClick = {
                            allGuns = false
                            selectedGuns = FreeFireWeapons.ONE_TAP_PRESET.toSet()
                        },
                        label = { Text("One-Tap Guns") }
                    )
                    FilterChip(
                        selected = !allGuns && selectedGuns == FreeFireWeapons.SMG_SHOTGUN_PRESET.toSet(),
                        onClick = {
                            allGuns = false
                            selectedGuns = FreeFireWeapons.SMG_SHOTGUN_PRESET.toSet()
                        },
                        label = { Text("SMG + Shotgun") }
                    )
                    FilterChip(
                        selected = showGunList,
                        onClick = { showGunList = !showGunList },
                        label = {
                            Text(
                                text = if (showGunList) "Hide Guns" else "Pick Individual Guns",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = TacticalCyan.copy(alpha = 0.14f),
                            labelColor = TacticalCyan,
                            selectedContainerColor = SolarAmber.copy(alpha = 0.24f),
                            selectedLabelColor = SolarAmber
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = showGunList,
                            borderColor = TacticalCyan.copy(alpha = 0.85f),
                            selectedBorderColor = SolarAmber,
                            borderWidth = 1.2.dp,
                            selectedBorderWidth = 1.5.dp
                        ),
                        modifier = Modifier.testTag("manage_cs_pick_individual_guns_button")
                    )
                }

                if (showGunList) {
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(8.dp),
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
                                    label = {
                                        Text(
                                            text = gun,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = ObsidianBg,
                                        labelColor = TextSecondary,
                                        selectedContainerColor = SolarAmber.copy(alpha = 0.24f),
                                        selectedLabelColor = SolarAmber
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = BorderSteel,
                                        selectedBorderColor = SolarAmber,
                                        selectedBorderWidth = 1.5.dp
                                    )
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
                        label = { Text("Match Time (Nepal NPT)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = false,
                        onClick = { scheduleText = NepalTimeHelper.currentNepalTimeFormatted() },
                        label = { Text("Now (NPT)") },
                        modifier = Modifier.testTag("manage_cs_match_time_now_chip")
                    )
                }

                HorizontalDivider(color = BorderSteel)

                // Mistake Cancel & Self-Refund Section
                Surface(
                    color = CrimsonFire.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Created by mistake?", style = MaterialTheme.typography.labelLarge, color = CrimsonFire)
                        if (canSelfCancel) {
                            Text(
                                "Since no other players have joined yet, you can cancel this room and get ₹${tournament.entryFee} refunded immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Button(
                                onClick = onCancelMistakeRoom,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonFire.copy(alpha = 0.22f),
                                    contentColor = CrimsonFire
                                ),
                                border = BorderStroke(1.dp, CrimsonFire),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cancel_mistake_cs_room_button")
                            ) {
                                Icon(Icons.Default.DeleteForever, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cancel Room & Refund ₹${tournament.entryFee}", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                "${tournament.joinedCount} players have already joined. You can edit settings above, or contact Staff to cancel & refund all players.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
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
                    onSaveSettings(
                        title,
                        mapName,
                        teamType,
                        winPrize,
                        maxSlots,
                        scheduleText,
                        rulesText,
                        csRounds,
                        csDefaultCoin,
                        !unlimitedAmmo,
                        characterSkill,
                        gunAttributes,
                        fallDamage,
                        airdrop,
                        allGuns || selectedGuns.size == FreeFireWeapons.ALL_GUNS.size,
                        finalGuns,
                        headshotOnly
                    )
                },
                enabled = !isBusy && title.trim().length >= 3 && (allGuns || selectedGuns.isNotEmpty()),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                modifier = Modifier.testTag("save_manage_cs_settings_button")
            ) {
                Text("Save Settings", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ManageSwitchRow(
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
