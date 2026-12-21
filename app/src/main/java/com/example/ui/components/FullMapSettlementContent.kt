package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Registration
import com.example.data.model.Tournament
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Shared Staff & Admin Full Map settlement view: displays the exact same Free Fire
 * custom-room 48-slot sheet where tapping any booked slot selects that player to
 * enter winner bonus & kills, and displays a green check tick (✅) on rewarded slots.
 */
@Composable
fun FullMapStaffSlotSettlement(
    tournament: Tournament,
    registrations: List<Registration>,
    playerEmailsById: Map<String, String>,
    isBusy: Boolean,
    onSettle: (registration: Registration, kills: Long, placementBonus: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val regsBySlot = remember(registrations) {
        registrations.associateBy { it.slotNumber.toInt() }
    }
    var selectedSlot by remember(tournament.id, regsBySlot.keys) {
        mutableStateOf(regsBySlot.keys.minOrNull())
    }
    val selectedReg = selectedSlot?.let { regsBySlot[it] }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FullMapSlotSheet(
            tournament = tournament,
            registrationsBySlot = regsBySlot,
            selectedSlot = selectedSlot,
            onSlotClick = { slot, reg ->
                if (reg != null) {
                    selectedSlot = slot
                }
            }
        )

        if (selectedReg != null) {
            SelectedSlotRewardEditor(
                tournament = tournament,
                registration = selectedReg,
                playerEmail = playerEmailsById[selectedReg.userId] ?: "Verified Player",
                isBusy = isBusy,
                onSettle = { kills, bonus -> onSettle(selectedReg, kills, bonus) }
            )
        }
    }
}

@Composable
private fun SelectedSlotRewardEditor(
    tournament: Tournament,
    registration: Registration,
    playerEmail: String,
    isBusy: Boolean,
    onSettle: (kills: Long, placementBonus: Long) -> Unit
) {
    var kills by remember(registration.userId, registration.kills) {
        mutableIntStateOf(registration.kills.toInt())
    }
    var bonusText by remember(registration.userId, registration.placementBonus) {
        mutableStateOf(
            if (registration.placementBonus > 0L) registration.placementBonus.toString() else ""
        )
    }
    val bonus = bonusText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val killCash = kills * tournament.perKillReward
    val totalCash = killCash + bonus
    val isRewarded = registration.settled || registration.totalPayout > 0L

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isRewarded) EmeraldWin else SolarAmber
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_slot_reward_editor")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadge("SLOT #${registration.slotNumber}", SolarAmber)
                        Text(
                            text = registration.inGameName,
                            style = MaterialTheme.typography.titleMedium,
                            color = SolarGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "FF UID: ${registration.ffUid}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Gmail: $playerEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = TacticalCyan
                    )
                }
                if (isRewarded) {
                    StatusBadge(
                        text = "✅ ₹${registration.totalPayout}",
                        color = EmeraldWin,
                        modifier = Modifier.testTag("selected_slot_settled_badge")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (kills > 0) kills-- },
                        modifier = Modifier.testTag("quick_dec_kills_${registration.slotNumber}")
                    ) {
                        Icon(Icons.Default.Remove, "Decrease kills", tint = CrimsonFire, modifier = Modifier.size(20.dp))
                    }
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BorderSteel)
                    ) {
                        Text(
                            text = "$kills Kills",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = { if (kills < 100) kills++ },
                        modifier = Modifier.testTag("quick_inc_kills_${registration.slotNumber}")
                    ) {
                        Icon(Icons.Default.Add, "Increase kills", tint = EmeraldWin, modifier = Modifier.size(20.dp))
                    }
                }

                OutlinedTextField(
                    value = bonusText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 6) bonusText = it },
                    label = { Text("Winner Amt ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .width(136.dp)
                        .testTag("quick_winner_bonus_${registration.slotNumber}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kill ₹$killCash + Winner ₹$bonus = ₹$totalCash",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldWin,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (tournament.perKillReward > 0L) {
                        Text(
                            text = "Rate: ₹${tournament.perKillReward} per kill",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSettle(kills.toLong(), bonus) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldWin,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier.testTag("quick_credit_reward_${registration.slotNumber}")
                ) {
                    Text(
                        text = if (isRewarded) "✅ Update ₹$totalCash" else "Credit ₹$totalCash",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
