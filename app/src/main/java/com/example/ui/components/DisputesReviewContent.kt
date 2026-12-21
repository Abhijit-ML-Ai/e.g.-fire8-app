package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DisputeStatus
import com.example.data.model.DisputeTicket
import com.example.data.model.Registration
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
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
import com.example.ui.theme.WarningYellow

@Composable
fun DisputesReviewContent(
    panelTitle: String,
    tournaments: List<Tournament>,
    allUsers: List<UserProfile>,
    selectedRegistrations: List<Registration>,
    isBusy: Boolean,
    onSelectTournament: (String?) -> Unit,
    onCreditFullWinnerPrize: (Tournament, Registration) -> Unit,
    onPenalizeFakeScreenshot: (Tournament, Registration, Long, String) -> Unit,
    allDisputes: List<DisputeTicket> = emptyList(),
    onUpdateDispute: (DisputeTicket, DisputeStatus, String) -> Unit = { _, _, _ -> },
    canDeleteTickets: Boolean = false,
    onDeleteDispute: (DisputeTicket) -> Unit = {}
) {
    val usersById = remember(allUsers) { allUsers.associateBy { it.userId } }
    val reviewQueue = remember(tournaments) {
        tournaments
            .filter { it.resultDisputed || it.parsedStatus == TournamentStatus.LIVE }
            .sortedByDescending { it.resultDisputed }
    }
    var subMode by remember { mutableStateOf(0) }
    val openTicketCount = remember(allDisputes) {
        allDisputes.count { it.parsedStatus == DisputeStatus.OPEN || it.parsedStatus == DisputeStatus.IN_REVIEW }
    }
    val conflictCount = remember(reviewQueue) { reviewQueue.count { it.resultDisputed } }

    var selectedMatchId by remember { mutableStateOf<String?>(null) }
    val activeMatch = reviewQueue.firstOrNull { it.id == selectedMatchId } ?: reviewQueue.firstOrNull()

    LaunchedEffect(activeMatch?.id) {
        val id = activeMatch?.id
        if (id != null) {
            selectedMatchId = id
            onSelectTournament(id)
        }
    }

    var viewerTarget by remember { mutableStateOf<Pair<Tournament, Registration>?>(null) }
    var penaltyTarget by remember { mutableStateOf<Pair<Tournament, Registration>?>(null) }
    var approveChoiceTarget by remember { mutableStateOf<Triple<Tournament, Registration, Registration>?>(null) }
    var zoomedProof by remember { mutableStateOf<Triple<String, Registration, ImageBitmap>?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subMode == 0,
                onClick = { subMode = 0 },
                label = { Text(if (conflictCount > 0) "Match Conflicts ($conflictCount)" else "Match Conflicts (${reviewQueue.size})") },
                modifier = Modifier.testTag("disputes_subtab_conflicts")
            )
            FilterChip(
                selected = subMode == 1,
                onClick = { subMode = 1 },
                label = { Text(if (openTicketCount > 0) "User Disputes ($openTicketCount)" else "User Disputes (${allDisputes.size})") },
                modifier = Modifier.testTag("disputes_subtab_tickets")
            )
        }

        if (subMode == 1) {
            AdminDisputeTicketsContent(
                tickets = allDisputes,
                isBusy = isBusy,
                onUpdateTicket = onUpdateDispute,
                canDelete = canDeleteTickets,
                onDeleteTicket = onDeleteDispute
            )
            return@Column
        }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = CrimsonFire.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Warning, null, tint = CrimsonFire, modifier = Modifier.size(18.dp))
                    Text(
                        text = "$panelTitle DISPUTE & ZOOM-IN CHECK (10-Min Result): Tap any screenshot to Zoom-In (up to 5x). Approving the winner OR rejecting the fake claimant distributes the winner prize, moves the match to Completed, and deletes the active room! Fake claim: 1st offense = 24h Temp Ban, 2nd offense = Permanent Ban.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonFire
                    )
                }
            }
        }

        if (reviewQueue.isEmpty()) {
            item {
                EmptyArenaBox(
                    icon = { Icon(Icons.Default.Warning, null, tint = EmeraldWin, modifier = Modifier.size(36.dp)) },
                    title = "No disputed or live matches",
                    subtitle = "If both sides claim 'I Won', the match appears here for zoom-in proof verification, winner payout, and fake-claim penalty."
                )
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SELECT DISPUTED / LIVE ROOM", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    reviewQueue.forEach { tour ->
                        FilterChip(
                            selected = activeMatch?.id == tour.id,
                            onClick = {
                                selectedMatchId = tour.id
                                onSelectTournament(tour.id)
                            },
                            label = {
                                val tag = if (tour.resultDisputed) "⚠️ DISPUTED" else "LIVE"
                                Text("$tag • ${tour.title} (Prize ₹${tour.winningPrize})")
                            }
                        )
                    }
                }
            }

            if (activeMatch != null) {
                item {
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (activeMatch.resultDisputed) CrimsonFire.copy(alpha = 0.65f) else BorderSteel
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ModeBadge(activeMatch.parsedMode)
                                    if (activeMatch.resultDisputed) {
                                        StatusBadge("BOTH CLAIMED WON", CrimsonFire)
                                    }
                                }
                                TournamentStatusBadge(activeMatch.parsedStatus)
                            }
                            Text(activeMatch.title, style = MaterialTheme.typography.titleMedium, color = SolarGold)
                            Text(
                                "Entry ₹${activeMatch.entryFee} • Winner Prize ₹${activeMatch.winningPrize} • Joined ${activeMatch.joinedCount}/${activeMatch.maxSlots}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                if (selectedRegistrations.isEmpty()) {
                    item {
                        EmptyArenaBox(
                            icon = { Icon(Icons.Default.Image, null, tint = TacticalCyan, modifier = Modifier.size(32.dp)) },
                            title = "Loading joined players...",
                            subtitle = "Players and their uploaded screenshots will appear here."
                        )
                    }
                } else {
                    items(selectedRegistrations, key = { "${it.tournamentId}_${it.userId}" }) { reg ->
                        val user = usersById[reg.userId]
                        val victoryBmp = remember(reg.winningScreenshotBase64) { decodeQrBase64(reg.winningScreenshotBase64) }
                        val historyBmp = remember(reg.historyScreenshotBase64) { decodeQrBase64(reg.historyScreenshotBase64) }
                        val claimLabel = when (reg.matchResultClaim) {
                            "WON" -> "CLAIMED WON"
                            "LOST" -> "CLAIMED LOST"
                            else -> "NO CLAIM"
                        }
                        val claimColor = when (reg.matchResultClaim) {
                            "WON" -> SolarAmber
                            "LOST" -> TacticalCyan
                            else -> TextMuted
                        }

                        Surface(
                            color = SlateCard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (reg.matchResultClaim == "WON" && activeMatch.resultDisputed) CrimsonFire.copy(alpha = 0.7f) else BorderSteel
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("#${reg.slotNumber} ${reg.inGameName}", style = MaterialTheme.typography.titleMedium, color = SolarAmber)
                                        Text("FF UID: ${reg.ffUid}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                        Text("Gmail: ${user?.email ?: "-"} • Wallet ₹${user?.totalCombinedBalance ?: 0}", style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusBadge(claimLabel, claimColor)
                                        if (reg.settled) {
                                            StatusBadge("SETTLED ₹${reg.totalPayout}", EmeraldWin)
                                        }
                                        if (user?.isPermanentBan == true) {
                                            StatusBadge("PERM BANNED (2/2)", CrimsonFire)
                                        } else if (user?.isTemporaryBanActive() == true) {
                                            StatusBadge("TEMP BANNED (1/2)", WarningYellow)
                                        } else if ((user?.banStrikes ?: 0L) > 0L) {
                                            StatusBadge("STRIKE ${user?.banStrikes}/2", WarningYellow)
                                        }
                                    }
                                }

                                if (victoryBmp != null || historyBmp != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        victoryBmp?.let { bmp ->
                                            ZoomableProofThumbnail(
                                                bitmap = bmp,
                                                label = "Victory",
                                                contentDescription = "Zoom Victory Scoreboard (${reg.inGameName})",
                                                onClick = {
                                                    zoomedProof = Triple("Proof 1 • In-Game Victory (${reg.inGameName})", reg, bmp)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        historyBmp?.let { bmp ->
                                            ZoomableProofThumbnail(
                                                bitmap = bmp,
                                                label = "History",
                                                contentDescription = "Zoom Game History (${reg.inGameName})",
                                                onClick = {
                                                    zoomedProof = Triple("Proof 2 • Game History (${reg.inGameName})", reg, bmp)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (reg.screenshotNote.isNotBlank()) {
                                        Text(reg.screenshotNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    TextButton(onClick = { viewerTarget = activeMatch to reg }) {
                                        Icon(Icons.Default.ZoomIn, null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Inspect & Zoom Both Proofs", color = TacticalCyan)
                                    }
                                } else {
                                    Text(
                                        text = if (reg.matchResultClaim == "LOST") "Player confirmed 'I Lost the Match'."
                                        else "No screenshots uploaded by this player yet.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }

                                if (!reg.settled) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (activeMatch.winningPrize > 0L && reg.hasWinningScreenshot) {
                                            Button(
                                                onClick = {
                                                    val competingWon = selectedRegistrations.firstOrNull {
                                                        it.userId != reg.userId && it.matchResultClaim == "WON" && !it.settled
                                                    }
                                                    if (competingWon != null) {
                                                        approveChoiceTarget = Triple(activeMatch, reg, competingWon)
                                                    } else {
                                                        onCreditFullWinnerPrize(activeMatch, reg)
                                                    }
                                                },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("dispute_pay_winner_${reg.userId}")
                                            ) {
                                                Text("Approve & Pay ₹${activeMatch.winningPrize}", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Button(
                                            onClick = { penaltyTarget = activeMatch to reg },
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CrimsonFire.copy(alpha = 0.2f),
                                                contentColor = CrimsonFire
                                            ),
                                            border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.65f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("dispute_penalize_${reg.userId}")
                                        ) {
                                            Text("Fake: Ban & Minus", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    zoomedProof?.let { (label, reg, bmp) ->
        ZoomableProofDialog(
            title = label,
            subtitle = "#${reg.slotNumber} ${reg.inGameName} • FF UID: ${reg.ffUid}",
            bitmap = bmp,
            onDismiss = { zoomedProof = null }
        )
    }

    viewerTarget?.let { (tour, reg) ->
        WinningScreenshotViewerDialog(
            registration = reg,
            winningPrize = tour.winningPrize,
            onCreditFullPrize = {
                val competingWon = selectedRegistrations.firstOrNull {
                    it.userId != reg.userId && it.matchResultClaim == "WON" && !it.settled
                }
                if (competingWon != null) {
                    approveChoiceTarget = Triple(tour, reg, competingWon)
                } else {
                    onCreditFullWinnerPrize(tour, reg)
                }
                viewerTarget = null
            },
            onPenalizeFakeProof = {
                viewerTarget = null
                penaltyTarget = tour to reg
            },
            onDismiss = { viewerTarget = null }
        )
    }

    approveChoiceTarget?.let { (tour, honestWinner, fakeClaimant) ->
        val fakeUser = usersById[fakeClaimant.userId]
        val nextStrike = (fakeUser?.banStrikes ?: 0L) + 1L
        val nextBanText = if (nextStrike >= 2L) "Permanent Ban" else "24h Temp Ban (Strike 1/2)"
        AlertDialog(
            onDismissRequest = { approveChoiceTarget = null },
            title = { Text("Resolve Disputed Match", style = MaterialTheme.typography.headlineSmall, color = EmeraldWin) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Honest Winner: ${honestWinner.inGameName} (Prize ₹${tour.winningPrize})\nCompeted With: ${fakeClaimant.inGameName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    Text(
                        "Choose whether to also penalize & $nextBanText ${fakeClaimant.inGameName} before auto-deleting this custom room.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonFire
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        approveChoiceTarget = null
                        penaltyTarget = tour to fakeClaimant
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire, contentColor = TextPrimary),
                    modifier = Modifier.testTag("approve_and_ban_fake_button")
                ) {
                    Text("Pay Winner & Ban Fake", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { approveChoiceTarget = null }) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = {
                            approveChoiceTarget = null
                            onCreditFullWinnerPrize(tour, honestWinner)
                        },
                        enabled = !isBusy
                    ) {
                        Text("Pay Only & Delete", color = EmeraldWin)
                    }
                }
            }
        )
    }

    penaltyTarget?.let { (tour, reg) ->
        val targetUser = usersById[reg.userId]
        val otherRegs = selectedRegistrations.filter { it.tournamentId == tour.id && it.userId != reg.userId }
        val honestOpponent = otherRegs.firstOrNull { !it.settled && it.matchResultClaim == "WON" }
            ?: if (tour.parsedMode == TournamentMode.CLASH_SQUAD && otherRegs.size == 1) {
                otherRegs.firstOrNull { !it.settled && it.matchResultClaim != "LOST" }
            } else null

        FakeProofPenaltyDialog(
            registration = reg,
            availableBalance = targetUser?.totalCombinedBalance ?: reg.entryPaid,
            defaultPenalty = reg.entryPaid.coerceAtLeast(tour.entryFee),
            targetStrikes = targetUser?.banStrikes ?: 0L,
            autoWinnerName = honestOpponent?.inGameName,
            autoWinnerPrize = tour.winningPrize,
            isBusy = isBusy,
            onDismiss = { penaltyTarget = null },
            onConfirmBanAndDeduct = { amount, reason ->
                onPenalizeFakeScreenshot(tour, reg, amount, reason)
                penaltyTarget = null
            }
        )
    }
}

@Composable
fun ZoomableProofThumbnail(
    bitmap: ImageBitmap,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.45f)),
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
            )
            Surface(
                color = ObsidianBg.copy(alpha = 0.8f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Default.ZoomIn, null, tint = TacticalCyan, modifier = Modifier.size(12.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                }
            }
        }
    }
}
