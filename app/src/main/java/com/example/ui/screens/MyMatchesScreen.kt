package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CompletedMatch
import com.example.data.model.Registration
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.util.MatchReminderHelper
import com.example.util.NepalTimeHelper
import kotlinx.coroutines.delay
import java.util.Locale
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.CompletedMatchCard
import com.example.ui.components.ConfirmMatchLossDialog
import com.example.ui.components.CopyableCredentialRow
import com.example.ui.components.CreatorRoomCredentialsDialog
import com.example.ui.components.CsMatchStageStrip
import com.example.ui.components.EmptyArenaBox
import com.example.ui.components.MatchReminderPickerDialog
import com.example.ui.components.FullMapSlotSheet
import com.example.ui.components.ModeBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.TournamentStatusBadge
import com.example.ui.components.WinningScreenshotUploadDialog
import com.example.ui.components.decodeQrBase64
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

@Composable
fun MyMatchesScreen(
    profile: UserProfile?,
    registrationsState: UiState<List<Registration>>,
    tournamentsState: UiState<List<Tournament>>,
    selectedRoomCredentials: RoomCredentials?,
    isBusy: Boolean,
    onSelectTournament: (String?) -> Unit,
    onSubmitWinningScreenshot: (tournamentId: String, victoryScreenshotBase64: String, historyScreenshotBase64: String, note: String) -> Unit,
    onSubmitMatchLoss: (tournamentId: String) -> Unit,
    onShowMessage: (String) -> Unit,
    completedMatchesState: UiState<List<CompletedMatch>> = UiState.Success(emptyList()),
    onPublishRoomCredentials: (tournamentId: String, roomId: String, password: String, note: String, reveal: Boolean) -> Unit = { _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val historyPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("fire8_match_history_prefs", Context.MODE_PRIVATE)
    }
    val hiddenHistoryKey = remember(profile?.userId) {
        "hidden_completed_ids_${profile?.userId?.ifBlank { "guest" } ?: "guest"}"
    }
    var hiddenCompletedIds by remember(hiddenHistoryKey) {
        mutableStateOf(historyPrefs.getStringSet(hiddenHistoryKey, emptySet())?.toSet() ?: emptySet())
    }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    val tournamentsMap = remember(tournamentsState) {
        (tournamentsState as? UiState.Success)?.data?.associateBy { it.id } ?: emptyMap()
    }
    val myCompletedMatches = remember(completedMatchesState, profile?.userId, hiddenCompletedIds) {
        val all = (completedMatchesState as? UiState.Success)?.data ?: emptyList()
        val uid = profile?.userId
        if (uid.isNullOrBlank()) emptyList()
        else all.filter {
            (it.participantIds.contains(uid) || it.winnerUserId == uid || it.loserUserId == uid) &&
                !hiddenCompletedIds.contains(it.id)
        }
    }
    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(1000L)
            value = System.currentTimeMillis()
        }
    }
    val activeReminders by MatchReminderHelper.remindersFlow.collectAsStateWithLifecycle()
    var roomDialogReg by remember { mutableStateOf<Registration?>(null) }
    var slotSheetPair by remember { mutableStateOf<Pair<Tournament, Registration>?>(null) }
    var hostPublishTour by remember { mutableStateOf<Tournament?>(null) }
    var screenshotReg by remember { mutableStateOf<Registration?>(null) }
    var lossTargetPair by remember { mutableStateOf<Pair<Registration, Long>?>(null) }
    var reminderTargetPair by remember { mutableStateOf<Pair<Tournament, Registration>?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        MatchReminderHelper.getActiveReminders(context)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("MY MATCHES", style = MaterialTheme.typography.headlineMedium, color = SolarAmber)
                if (profile != null) {
                    Text(
                        text = "${profile.inGameName.ifBlank { profile.displayName }} • UID ${profile.ffUid.ifBlank { "Not set" }} • ${profile.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        when (registrationsState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SolarAmber)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyArenaBox(
                        icon = { Icon(Icons.Default.EmojiEvents, null, tint = CrimsonFire, modifier = Modifier.size(36.dp)) },
                        title = "Error loading matches",
                        subtitle = registrationsState.message
                    )
                }
            }
            is UiState.Success -> {
                val regs = registrationsState.data
                if (regs.isEmpty() && myCompletedMatches.isEmpty()) {
                    item {
                        EmptyArenaBox(
                            icon = { Icon(Icons.Default.EmojiEvents, null, tint = SolarAmber, modifier = Modifier.size(40.dp)) },
                            title = "No matches joined yet",
                            subtitle = "Join a Full Map or Clash Squad custom room from the Arena tab to view your slot & room credentials here."
                        )
                    }
                } else {
                    items(regs, key = { "${it.tournamentId}_${it.userId}" }) { reg ->
                        val tour = tournamentsMap[reg.tournamentId]
                        val isHost = tour != null && profile != null && tour.createdBy == profile.userId
                        Surface(
                            color = SlateCard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (reg.settled) EmeraldWin.copy(alpha = 0.5f) else BorderSteel),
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ModeBadge(reg.parsedMode)
                                        StatusBadge(text = "SLOT #${reg.slotNumber}", color = SolarAmber)
                                        if (isHost && reg.parsedMode == TournamentMode.CLASH_SQUAD) {
                                            StatusBadge(
                                                text = "HOST",
                                                color = TacticalCyan,
                                                modifier = Modifier.testTag("mymatch_host_badge_${reg.tournamentId}")
                                            )
                                        }
                                    }
                                    if (tour != null) {
                                        TournamentStatusBadge(tour.parsedStatus)
                                    }
                                }

                                if (tour != null && (tour.parsedMode == TournamentMode.CLASH_SQUAD || tour.isUserCreated)) {
                                    val hostName = tour.createdByName.ifBlank { if (isHost) "You" else "Player" }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.testTag("mymatch_creator_name_${reg.tournamentId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = "Host",
                                            tint = if (isHost) TacticalCyan else SolarAmber,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isHost) "Host: $hostName (You)" else "Host: $hostName",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isHost) TacticalCyan else SolarAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    CsMatchStageStrip(
                                        tournament = tour,
                                        myProofSubmitted = reg.hasSubmittedResult,
                                        mySettled = reg.settled
                                    )
                                }
                                Text(
                                    text = reg.tournamentTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Registered IGN: ${reg.inGameName} • FF UID: ${reg.ffUid}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TacticalCyan
                                )
                                if (reg.parsedMode == TournamentMode.FULL_MAP) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sit in Slot #${reg.slotNumber} in Free Fire custom",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldWin,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (tour != null && tour.perKillReward > 0L) {
                                            StatusBadge(
                                                text = "PER KILL ₹${tour.perKillReward}",
                                                color = CrimsonFire
                                            )
                                        }
                                    }
                                }

                                if (tour?.parsedStatus == TournamentStatus.CANCELLED) {
                                    Surface(
                                        color = CrimsonFire.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Match Cancelled & Entry Refunded • Auto-removing under 2 minutes",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CrimsonFire,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else if (reg.settled) {
                                    Surface(
                                        color = EmeraldWin.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("Match Settled", style = MaterialTheme.typography.labelMedium, color = EmeraldWin)
                                                Text(
                                                    if (reg.killReward > 0L) "Kill ₹${reg.killReward} + Bonus ₹${reg.placementBonus}"
                                                    else "Winning Prize Credited",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextPrimary
                                                )
                                            }
                                            Text(
                                                "₹${reg.totalPayout}",
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = EmeraldWin,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else {
                                    val victoryThumb = remember(reg.winningScreenshotBase64) {
                                        decodeQrBase64(reg.winningScreenshotBase64)
                                    }
                                    val historyThumb = remember(reg.historyScreenshotBase64) {
                                        decodeQrBase64(reg.historyScreenshotBase64)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Entry Paid: ₹${reg.entryPaid}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted
                                        )
                                        if (reg.hasSubmittedResult) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.CheckCircle, null, tint = EmeraldWin, modifier = Modifier.size(15.dp))
                                                Text("Submitted", style = MaterialTheme.typography.labelSmall, color = EmeraldWin)
                                            }
                                        }
                                    }
                                    if (tour?.resultDisputed == true) {
                                        Surface(
                                            color = CrimsonFire.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Warning, null, tint = CrimsonFire, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "DISPUTE: Both claimed 'I Won' — Staff checking proofs (Result in 10 mins). Fake claim = BAN + Wallet Penalty.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CrimsonFire
                                                )
                                            }
                                        }
                                    }
                                    if (victoryThumb != null || historyThumb != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            victoryThumb?.let { bmp ->
                                                Image(
                                                    bitmap = bmp,
                                                    contentDescription = "In-Game Victory Proof",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(84.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                            }
                                            historyThumb?.let { bmp ->
                                                Image(
                                                    bitmap = bmp,
                                                    contentDescription = "Game History Proof",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(84.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                            }
                                        }
                                    }
                                    if (tour != null && tour.isUserCreated && tour.parsedMode == TournamentMode.CLASH_SQUAD && tour.parsedStatus == TournamentStatus.UPCOMING) {
                                        val remainingMs = tour.remainingAutoCloseMillis(nowMs)
                                        if (tour.hasParticipantAndCredentials) {
                                            Surface(
                                                color = EmeraldWin.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.4f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(Icons.Default.CheckCircle, null, tint = EmeraldWin, modifier = Modifier.size(15.dp))
                                                    Text(
                                                        "Timer Stopped • Opponent Joined & ID/Pass Shared",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = EmeraldWin
                                                    )
                                                }
                                            }
                                        } else if (remainingMs >= 0L) {
                                            val isExpiredNow = tour.isAutoCloseExpired(nowMs)
                                            val totalSec = (remainingMs / 1000L).toInt()
                                            val mm = totalSec / 60
                                            val ss = totalSec % 60
                                            val badgeColor = if (isExpiredNow) CrimsonFire else SolarAmber
                                            val timerText = when {
                                                isExpiredNow -> "Timer Finished • Closing Room & Refunding Entry"
                                                tour.joinedCount < 2L -> String.format(Locale.US, "Auto-Close in %02d:%02d • Waiting for opponent (ID/Pass locked)", mm, ss)
                                                else -> String.format(Locale.US, "Opponent Joined! Host ID/Pass Timer: %02d:%02d", mm, ss)
                                            }
                                            Surface(
                                                color = badgeColor.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(Icons.Default.Schedule, null, tint = badgeColor, modifier = Modifier.size(15.dp))
                                                    Text(
                                                        timerText,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = badgeColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (isHost && tour != null && tour.parsedMode == TournamentMode.CLASH_SQUAD &&
                                        tour.parsedStatus in listOf(TournamentStatus.UPCOMING, TournamentStatus.LIVE) &&
                                        !tour.roomRevealed
                                    ) {
                                        if (tour.joinedCount >= 2L) {
                                            Button(
                                                onClick = {
                                                    onSelectTournament(reg.tournamentId)
                                                    hostPublishTour = tour
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = SolarAmber.copy(alpha = 0.18f),
                                                    contentColor = SolarAmber
                                                ),
                                                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.65f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("mymatch_share_creds_${reg.tournamentId}")
                                            ) {
                                                Icon(Icons.Default.Key, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Host: Publish Room ID & Password (Auto-LIVE)", fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Surface(
                                                color = CarbonSurface,
                                                border = BorderStroke(1.dp, BorderSteel),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "You are Host • Wait for an opponent to join (${tour.joinedCount}/${tour.maxSlots}) before publishing Room ID & Password",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextMuted,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            onSelectTournament(reg.tournamentId)
                                            roomDialogReg = reg
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = TacticalCyan.copy(alpha = 0.18f),
                                            contentColor = TacticalCyan
                                        ),
                                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Key, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("View Room ID & Password", style = MaterialTheme.typography.labelLarge)
                                    }
                                    if (tour != null && tour.parsedStatus == TournamentStatus.UPCOMING) {
                                        val matchReminder = activeReminders.firstOrNull { it.tournamentId == reg.tournamentId }
                                        Button(
                                            onClick = { reminderTargetPair = tour to reg },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (matchReminder != null) TacticalCyan.copy(alpha = 0.22f) else CarbonSurface,
                                                contentColor = if (matchReminder != null) TacticalCyan else TextPrimary
                                            ),
                                            border = BorderStroke(
                                                1.dp,
                                                if (matchReminder != null) TacticalCyan.copy(alpha = 0.7f) else BorderSteel
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("mymatch_remind_${reg.tournamentId}")
                                        ) {
                                            Icon(
                                                imageVector = if (matchReminder != null) Icons.Default.AlarmOn else Icons.Default.Alarm,
                                                contentDescription = "Match reminder",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (matchReminder != null) {
                                                    "Reminder On • ${NepalTimeHelper.formatReminderClock(matchReminder.triggerAtMillis)}"
                                                } else {
                                                    "Set Loud Match Reminder"
                                                },
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                    if (reg.parsedMode == TournamentMode.FULL_MAP && tour != null) {
                                        Button(
                                            onClick = { slotSheetPair = tour to reg },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SolarAmber.copy(alpha = 0.16f),
                                                contentColor = SolarAmber
                                            ),
                                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("view_slot_sheet_${reg.tournamentId}")
                                        ) {
                                            Icon(Icons.Default.GridView, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("View Slot Sheet (Your Slot #${reg.slotNumber})", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    val canSelfSubmit = tour != null && tour.supportsSelfResultSubmission
                                    if (canSelfSubmit && !tour.roomRevealed && !reg.hasSubmittedResult) {
                                        Surface(
                                            color = CarbonSurface,
                                            border = BorderStroke(1.dp, BorderSteel),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (isHost) {
                                                    "You are Host • Publish Room ID & Password above once your opponent joins to unlock results"
                                                } else {
                                                    "Waiting for Host to publish Room ID & Password before result unlocks"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            )
                                        }
                                    } else if (canSelfSubmit && !reg.hasSubmittedResult) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { screenshotReg = reg },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = EmeraldWin,
                                                    contentColor = ObsidianBg
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("upload_proof_${reg.tournamentId}")
                                            ) {
                                                Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("I Won", fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = { lossTargetPair = reg to tour.winningPrize },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = CrimsonFire.copy(alpha = 0.18f),
                                                    contentColor = CrimsonFire
                                                ),
                                                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("lose_match_${reg.tournamentId}")
                                            ) {
                                                Text("I Lost", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (myCompletedMatches.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "COMPLETED MATCHES (${myCompletedMatches.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TacticalCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = { showClearHistoryConfirm = true },
                                    border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("clear_all_match_history_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = "Delete all match history",
                                        tint = CrimsonFire,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Clear All",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CrimsonFire,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        items(myCompletedMatches, key = { "my_completed_${it.id}" }) { match ->
                            CompletedMatchCard(
                                match = match,
                                currentUserId = profile?.userId,
                                showPrivatePlayerView = true
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = {
                Text(
                    text = "Delete All Match History?",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = "This removes all ${myCompletedMatches.size} completed match records from your personal history list. Active matches and your wallet balance are not affected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = hiddenCompletedIds + myCompletedMatches.map { it.id }
                        hiddenCompletedIds = updated
                        historyPrefs.edit().putStringSet(hiddenHistoryKey, updated).apply()
                        showClearHistoryConfirm = false
                        onShowMessage("Match history cleared.")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonFire,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier.testTag("confirm_clear_match_history_button")
                ) {
                    Text("Delete All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    roomDialogReg?.let { reg ->
        val tour = tournamentsMap[reg.tournamentId]
        AlertDialog(
            onDismissRequest = {
                roomDialogReg = null
                onSelectTournament(null)
            },
            title = { Text("Custom Room Access", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(reg.tournamentTitle, style = MaterialTheme.typography.titleMedium, color = SolarAmber)
                    Text("Your Slot: #${reg.slotNumber} • IGN: ${reg.inGameName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    if (tour?.roomRevealed == true && selectedRoomCredentials != null) {
                        CopyableCredentialRow("Room ID", selectedRoomCredentials.roomId, onShowMessage)
                        CopyableCredentialRow("Room Password", selectedRoomCredentials.roomPassword, onShowMessage)
                        if (selectedRoomCredentials.note.isNotBlank()) {
                            Surface(color = CarbonSurface, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    selectedRoomCredentials.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSteel)
                        ) {
                            Text(
                                text = if (tour?.isUserCreated == true && tour.parsedMode == TournamentMode.CLASH_SQUAD) {
                                    "The match Host has not published the Room ID & Password yet."
                                } else {
                                    "Staff has not revealed the Room ID & Password yet. Check back 15 minutes before the match!"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        roomDialogReg = null
                        onSelectTournament(null)
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }

    hostPublishTour?.let { tour ->
        CreatorRoomCredentialsDialog(
            tournament = tour,
            existingCreds = selectedRoomCredentials,
            onDismiss = {
                hostPublishTour = null
                onSelectTournament(null)
            },
            onSave = { roomId, pass, note, reveal ->
                onPublishRoomCredentials(tour.id, roomId, pass, note, reveal)
                hostPublishTour = null
                onSelectTournament(null)
            }
        )
    }

    screenshotReg?.let { reg ->
        WinningScreenshotUploadDialog(
            tournamentTitle = reg.tournamentTitle,
            existingRegistration = reg,
            isBusy = isBusy,
            onDismiss = { screenshotReg = null },
            onShowMessage = onShowMessage,
            onSubmit = { victoryB64, historyB64, note ->
                onSubmitWinningScreenshot(reg.tournamentId, victoryB64, historyB64, note)
                screenshotReg = null
            }
        )
    }

    lossTargetPair?.let { (reg, prize) ->
        ConfirmMatchLossDialog(
            tournamentTitle = reg.tournamentTitle,
            winningPrize = prize,
            isBusy = isBusy,
            onDismiss = { lossTargetPair = null },
            onConfirmLoss = {
                onSubmitMatchLoss(reg.tournamentId)
                lossTargetPair = null
            }
        )
    }

    slotSheetPair?.let { (tour, reg) ->
        AlertDialog(
            onDismissRequest = { slotSheetPair = null },
            title = {
                Column {
                    Text(tour.title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Your Booked Slot #${reg.slotNumber} • ${reg.inGameName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldWin
                    )
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    FullMapSlotSheet(
                        tournament = tour,
                        mySlotNumber = reg.slotNumber,
                        myInGameName = reg.inGameName
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { slotSheetPair = null }) {
                    Text("Close")
                }
            }
        )
    }

    reminderTargetPair?.let { (tour, reg) ->
        MatchReminderPickerDialog(
            tournament = tour,
            slotNumber = reg.slotNumber,
            onDismiss = { reminderTargetPair = null },
            onShowMessage = onShowMessage
        )
    }
}
