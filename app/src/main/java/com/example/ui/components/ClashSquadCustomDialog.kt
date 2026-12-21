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
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FreeFireWeapons
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.util.NepalTimeHelper
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateUserClashSquadDialog(
    availableCoins: Long,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        mapName: String,
        teamType: String,
        entryFee: Long,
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
        csAllowedGuns: List<String>
    ) -> Unit
) {
    var teamType by remember { mutableStateOf("1V1") }
    val maxSlots = 2L
    var title by remember { mutableStateOf("Clash Squad 1v1") }
    var userEditedTitle by remember { mutableStateOf(false) }
    var mapName by remember { mutableStateOf("Bermuda") }
    var entryFeeText by remember { mutableStateOf("50") }
    var scheduleText by remember { mutableStateOf(NepalTimeHelper.currentNepalTimeFormatted()) }
    var rulesText by remember { mutableStateOf("Clash Squad custom room. Upload Booyah winning screenshot after match. No panel/hacks.") }

    var csRounds by remember { mutableLongStateOf(13L) }
    var csDefaultCoin by remember { mutableLongStateOf(1500L) }
    var unlimitedAmmo by remember { mutableStateOf(true) }
    var characterSkill by remember { mutableStateOf(true) }
    var gunAttributes by remember { mutableStateOf(true) }
    var fallDamage by remember { mutableStateOf(true) }
    var airdrop by remember { mutableStateOf(false) }

    var allGuns by remember { mutableStateOf(true) }
    var selectedGuns by remember { mutableStateOf(FreeFireWeapons.ALL_GUNS.toSet()) }
    var showGunList by remember { mutableStateOf(false) }

    val entryFee = entryFeeText.toLongOrNull() ?: 0L
    val winPrize = Tournament.computeClashSquadWinnerPrize(entryFee, 20L)
    val hasSufficientCoins = availableCoins > 0L && entryFee >= 1L && availableCoins >= entryFee

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Create Clash Squad Custom", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "You become the Host • Share Room ID & Password once an opponent joins",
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
                // Available Coins + Automatic Minus Notice
                Surface(
                    color = if (hasSufficientCoins) EmeraldWin.copy(alpha = 0.12f) else CrimsonFire.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, (if (hasSufficientCoins) EmeraldWin else CrimsonFire).copy(alpha = 0.6f))
                ) {
                    Text(
                        text = when {
                            availableCoins <= 0L -> "Available Coins: ₹0 • Deposit coins first to create a room"
                            entryFee < 1L -> "Minimum Entry ₹1 required (coins auto-deduct on creation)"
                            availableCoins < entryFee -> "Insufficient Coins (₹$availableCoins available) for ₹$entryFee entry fee"
                            else -> "Wallet Coins: ₹$availableCoins • Creating automatically deducts ₹$entryFee (Slot #1)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasSufficientCoins) EmeraldWin else CrimsonFire,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Surface(
                    color = SolarAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = SolarGold, modifier = Modifier.size(18.dp))
                        Text(
                            "Winning prize is calculated automatically for 1v1, 2v2, 3v3, and 4v4 Clash Squad rooms.",
                            style = MaterialTheme.typography.labelMedium,
                            color = SolarGold
                        )
                    }
                }

                Text("Team Format", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1V1", "2V2", "3V3", "4V4").forEach { fmt ->
                        FilterChip(
                            selected = teamType == fmt,
                            onClick = {
                                val oldFmtLower = teamType.lowercase()
                                val newFmtLower = fmt.lowercase()
                                teamType = fmt
                                val defaultTitle = "Clash Squad $newFmtLower"
                                if (!userEditedTitle || title.isBlank()) {
                                    title = defaultTitle
                                    userEditedTitle = false
                                } else if (title.contains(oldFmtLower, ignoreCase = true)) {
                                    title = title.replace(oldFmtLower, newFmtLower, ignoreCase = true)
                                }
                            },
                            label = { Text(fmt) },
                            modifier = Modifier.testTag("cs_format_$fmt")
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
                    onValueChange = { next ->
                        if (next.length <= 100) {
                            title = next
                            userEditedTitle = next.isNotBlank() && next != "Clash Squad ${teamType.lowercase()}"
                        }
                    },
                    label = { Text("Room Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_cs_title_input")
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

                OutlinedTextField(
                    value = entryFeeText,
                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 5) entryFeeText = it },
                    label = { Text("Entry Fee ₹ (Per Player)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_cs_entry_input")
                )

                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Winner Prize: ₹$winPrize",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldWin,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$teamType • 2 Players (Creator + Joiner) • Entry Fee: ₹$entryFee",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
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

                SettingSwitchRow("Unlimited Ammo", unlimitedAmmo) { unlimitedAmmo = it }
                SettingSwitchRow("Character Skill", characterSkill) { characterSkill = it }
                SettingSwitchRow("Gun Attributes", gunAttributes) { gunAttributes = it }
                SettingSwitchRow("Fall Damage", fallDamage) { fallDamage = it }
                SettingSwitchRow("Airdrop", airdrop) { airdrop = it }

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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cs_match_time_input")
                    )
                    FilterChip(
                        selected = false,
                        onClick = { scheduleText = NepalTimeHelper.currentNepalTimeFormatted() },
                        label = { Text("Now (NPT)") },
                        modifier = Modifier.testTag("cs_match_time_now_chip")
                    )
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
                    onCreate(
                        title,
                        mapName,
                        teamType,
                        entryFee,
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
                        finalGuns
                    )
                },
                enabled = title.trim().length >= 3 && hasSufficientCoins && (allGuns || selectedGuns.isNotEmpty()),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                modifier = Modifier.testTag("submit_user_cs_room_button")
            ) {
                Text("Create & Pay ₹$entryFee", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SettingSwitchRow(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClashSquadSettingsCard(tournament: Tournament) {
    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Clash Squad Custom Settings", style = MaterialTheme.typography.titleSmall, color = TacticalCyan)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SettingPill("${tournament.csRounds} Rounds", SolarGold)
                SettingPill("Coin ${tournament.csDefaultCoin}", SolarAmber)
                SettingPill(if (!tournament.csLimitedAmmo) "Unlimited Ammo" else "Limited Ammo", EmeraldWin)
                SettingPill(if (tournament.csCharacterSkill) "Skill: ON" else "Skill: OFF", TextPrimary)
                SettingPill(if (tournament.csGunAttributes) "Attributes: ON" else "Attributes: OFF", TextPrimary)
                SettingPill(if (tournament.csFallDamage) "Fall Dmg: ON" else "Fall Dmg: OFF", TextSecondary)
                SettingPill(if (tournament.csAirdrop) "Airdrop: ON" else "Airdrop: OFF", TextSecondary)
            }
            val guns = tournament.effectiveAllowedGuns
            Text(
                text = if (tournament.csAllGuns || guns.size >= FreeFireWeapons.ALL_GUNS.size) {
                    "Allowed Guns: All ${FreeFireWeapons.ALL_GUNS.size} Guns & Utilities (${guns.take(8).joinToString(", ")}...)"
                } else {
                    "Allowed Guns (${guns.size}): ${guns.joinToString(", ")}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SettingPill(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        color = ObsidianBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CreatorRoomCredentialsDialog(
    tournament: Tournament,
    existingCreds: RoomCredentials?,
    onDismiss: () -> Unit,
    onSave: (roomId: String, pass: String, note: String, reveal: Boolean) -> Unit
) {
    var roomId by remember(existingCreds) { mutableStateOf(existingCreds?.roomId ?: "") }
    var pass by remember(existingCreds) { mutableStateOf(existingCreds?.roomPassword ?: "") }
    var note by remember(existingCreds) { mutableStateOf(existingCreds?.note ?: "Join 10 mins before start") }
    var reveal by remember(tournament.roomRevealed) { mutableStateOf(true) }
    val opponentJoined = !tournament.isUserCreated || tournament.joinedCount >= 2L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Host: Publish Room ID & Pass", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "As the room creator (Host), share Room ID & Password to go LIVE.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalCyan
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tournament.title, style = MaterialTheme.typography.titleSmall, color = SolarAmber)
                if (!opponentJoined) {
                    Surface(
                        color = CrimsonFire.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Wait for a random player to join first (${tournament.joinedCount}/${tournament.maxSlots}). Once someone joins, ID/Password unlocks and a fresh 10-min timer starts.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonFire,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = roomId,
                    onValueChange = { roomId = it },
                    label = { Text("Custom Room ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Room Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Host Note") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reveal to Joined Players", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(
                        checked = reveal && opponentJoined,
                        onCheckedChange = { if (opponentJoined) reveal = it },
                        enabled = opponentJoined
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(roomId, pass, note, reveal && opponentJoined) },
                enabled = opponentJoined && roomId.isNotBlank() && pass.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg)
            ) {
                Text(if (opponentJoined) "Publish & Go LIVE" else "Waiting Joiner", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
