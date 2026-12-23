package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Registration
import com.example.data.model.Tournament
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Free Fire custom-room style numbered slot sheet for Full Map tournaments.
 * - For players: displays ONLY slot numbers (1..maxSlots) and registered IGNs.
 * - For Staff/Admin: pass [registrationsBySlot] & [onSlotClick] to tap any booked slot
 *   to select a winner, enter kills/bonus, and see a green check tick (✅) on settled slots.
 */
@Composable
fun FullMapSlotSheet(
    tournament: Tournament,
    mySlotNumber: Long? = null,
    myInGameName: String? = null,
    registrationsBySlot: Map<Int, Registration> = emptyMap(),
    selectedSlot: Int? = null,
    onSlotClick: ((slot: Int, registration: Registration?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val totalSlots = tournament.maxSlots.toInt().coerceIn(2, 100)
    val bookedCount = maxOf(tournament.slotSheet.size, registrationsBySlot.size, tournament.joinedCount.toInt())
        .coerceAtMost(totalSlots)
    val settledCount = registrationsBySlot.values.count { it.settled || it.totalPayout > 0L }
    val slotNumbers = (1..totalSlots).toList()
    val rows = slotNumbers.chunked(2)
    val isStaffInteractive = onSlotClick != null
    val unitLabel = Tournament.fullMapUnitLabel(tournament.teamType)
    val unitPlural = "${unitLabel}s"

    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("full_map_slot_sheet")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row with title + booked count on left and Per Kill badge on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        tint = SolarAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "FREE FIRE ${tournament.teamType.uppercase()} ${unitLabel.uppercase()} SHEET",
                            style = MaterialTheme.typography.titleSmall,
                            color = SolarAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isStaffInteractive) {
                                "$bookedCount/$totalSlots $unitPlural Booked • $settledCount Rewarded"
                            } else {
                                "$bookedCount/$totalSlots $unitPlural Booked • Random $unitLabel"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                if (tournament.perKillReward > 0L) {
                    Surface(
                        color = CrimsonFire.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("slot_sheet_per_kill_${tournament.id}")
                    ) {
                        Text(
                            text = "PER KILL ₹${tournament.perKillReward}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonFire,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isStaffInteractive) {
                Surface(
                    color = TacticalCyan.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tap any booked slot to choose winner & kills • ✅ = Reward added",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            } else if (mySlotNumber != null && mySlotNumber > 0L) {
                Surface(
                    color = EmeraldWin.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_booked_slot_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = EmeraldWin,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "YOUR SLOT #$mySlotNumber BOOKED",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldWin,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Sit in Slot #$mySlotNumber in Free Fire custom room for smooth winner/kill reward.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Join to receive a random open $unitLabel (1–$totalSlots). Sit in your booked $unitLabel number inside Free Fire custom.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            HorizontalDivider(color = BorderSteel)

            // 2-column numbered slot sheet (e.g. 1. ____ | 2. ____ ... 48. ____)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { slot ->
                            val reg = registrationsBySlot[slot]
                            val bookedIgn = reg?.inGameName?.takeIf { it.isNotBlank() }
                                ?: tournament.bookedIgnForSlot(slot)
                                ?: if (mySlotNumber?.toInt() == slot) myInGameName?.takeIf { it.isNotBlank() } else null
                            val isMine = mySlotNumber?.toInt() == slot
                            val isSettled = reg != null && (reg.settled || reg.totalPayout > 0L)
                            val isSelected = selectedSlot == slot
                            SlotSheetCell(
                                slot = slot,
                                playerIgn = bookedIgn,
                                isMine = isMine,
                                isSettled = isSettled,
                                settledAmount = reg?.totalPayout ?: 0L,
                                isSelected = isSelected,
                                onClick = if (onSlotClick != null && reg != null) {
                                    { onSlotClick(slot, reg) }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Text(
                text = if (isStaffInteractive) {
                    "Only Staff & Admin can credit rewards or edit match notice/rules."
                } else {
                    "Only slot numbers & registered in-game names are shown. FF UID, email & payouts remain private."
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun SlotSheetCell(
    slot: Int,
    playerIgn: String?,
    isMine: Boolean,
    isSettled: Boolean,
    settledAmount: Long,
    isSelected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isBooked = !playerIgn.isNullOrBlank()
    val borderColor = when {
        isSelected -> SolarAmber
        isSettled -> EmeraldWin
        isMine -> EmeraldWin
        isBooked -> TacticalCyan.copy(alpha = 0.5f)
        else -> BorderSteel
    }
    val bgColor = when {
        isSelected -> SolarAmber.copy(alpha = 0.2f)
        isSettled -> EmeraldWin.copy(alpha = 0.16f)
        isMine -> EmeraldWin.copy(alpha = 0.16f)
        isBooked -> SlateCard
        else -> SlateCard.copy(alpha = 0.45f)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(if (isSelected || isSettled || isMine) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .height(44.dp)
                        .clickable(onClick = onClick)
                } else {
                    Modifier.height(34.dp)
                }
            )
            .testTag("slot_cell_$slot")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "$slot.",
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        isSelected -> SolarAmber
                        isSettled || isMine -> EmeraldWin
                        isBooked -> SolarAmber
                        else -> TextMuted
                    },
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = playerIgn ?: "____________",
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isSelected -> TextPrimary
                        isSettled || isMine -> EmeraldWin
                        isBooked -> TextPrimary
                        else -> TextMuted.copy(alpha = 0.7f)
                    },
                    fontWeight = if (isBooked) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when {
                isSettled -> {
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = if (settledAmount > 0L) "✅ ₹$settledAmount" else "✅",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldWin,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("slot_settled_tick_$slot")
                    )
                }
                isMine -> {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "YOU",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldWin,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Your booked slot",
                        tint = EmeraldWin,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
