package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConfig
import com.example.data.model.CompletedMatch
import com.example.data.model.DisputeStatus
import com.example.data.model.DisputeTicket
import com.example.data.model.FreeFireWeapons
import com.example.data.model.Registration
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.components.AdminDisputeTicketsContent
import com.example.ui.components.CompletedMatchCard
import com.example.ui.components.DisputesReviewContent
import com.example.ui.components.EmptyArenaBox
import com.example.ui.components.FakeProofPenaltyDialog
import com.example.ui.components.FullMapStaffSlotSettlement
import com.example.ui.components.ManageStaffTournamentDialog
import com.example.ui.components.ManualPenaltyDialog
import com.example.ui.components.ModeBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.TournamentStatusBadge
import com.example.ui.components.WalletApprovalQueueContent
import com.example.ui.components.WinningScreenshotViewerDialog
import com.example.ui.components.ZoomableProofDialog
import com.example.ui.components.ZoomableProofThumbnail
import com.example.ui.components.decodeQrBase64
import com.example.util.NepalTimeHelper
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffPanelScreen(
    appConfig: AppConfig,
    tournamentsState: UiState<List<Tournament>>,
    allUsers: List<UserProfile>,
    allTransactions: List<WalletTransaction>,
    selectedRegistrations: List<Registration>,
    selectedRoomCredentials: RoomCredentials?,
    isBusy: Boolean,
    onSelectTournament: (String?) -> Unit,
    onCreateTournament: (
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
        csRounds: Long,
        csDefaultCoin: Long,
        csLimitedAmmo: Boolean,
        csCharacterSkill: Boolean,
        csGunAttributes: Boolean,
        csFallDamage: Boolean,
        csAirdrop: Boolean,
        csAllGuns: Boolean,
        csAllowedGuns: List<String>
    ) -> Unit,
    onPublishRoom: (tournamentId: String, roomId: String, password: String, note: String, reveal: Boolean) -> Unit,
    onUpdateStatus: (tournamentId: String, status: TournamentStatus) -> Unit,
    onUpdateTournament: (
        tournament: Tournament,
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
    ) -> Unit,
    onCancelAndRefund: (Tournament) -> Unit,
    onDeleteCancelledTournament: (String) -> Unit,
    onDeleteTournament: (String) -> Unit,
    onSettleManualKills: (Tournament, Registration, Long, Long) -> Unit,
    onCreditFullWinnerPrize: (Tournament, Registration) -> Unit,
    onPenalizeFakeScreenshot: (Tournament, Registration, Long, String) -> Unit,
    onApproveDeposit: (WalletTransaction) -> Unit,
    onRejectDeposit: (WalletTransaction, String) -> Unit,
    onApproveWithdrawal: (WalletTransaction, String) -> Unit,
    onRejectWithdrawal: (WalletTransaction, String) -> Unit,
    onToggleBan: (UserProfile, Boolean) -> Unit,
    onApplyManualPenalty: (UserProfile, String, Long, Long, String) -> Unit = { _, _, _, _, _ -> },
    completedMatchesState: UiState<List<CompletedMatch>> = UiState.Success(emptyList()),
    onCompleteAndArchiveMatch: (Tournament) -> Unit = {},
    allDisputes: List<DisputeTicket> = emptyList(),
    onUpdateDispute: (DisputeTicket, DisputeStatus, String) -> Unit = { _, _, _ -> },
    onShowMessage: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var proofsSubTab by remember { mutableIntStateOf(0) } // 0=CS Conflicts, 1=Full Map Kills
    var bansSubTab by remember { mutableIntStateOf(0) } // 0=Users & Bans, 1=Completed Matches
    val tournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
    val completedMatches = (completedMatchesState as? UiState.Success)?.data ?: emptyList()
    val usersById = remember(allUsers) { allUsers.associateBy { it.userId } }
    val pendingTxs = remember(allTransactions) {
        allTransactions.filter { it.parsedStatus == TransactionStatus.PENDING }
    }
    val proofConflictCount = remember(tournaments) { tournaments.count { it.resultDisputed } }
    val openTicketCount = remember(allDisputes) {
        allDisputes.count { it.parsedStatus == DisputeStatus.OPEN || it.parsedStatus == DisputeStatus.IN_REVIEW }
    }
    val bannedUsersCount = remember(allUsers) { allUsers.count { it.isEffectivelyBanned() } }

    var showCreateDialog by remember { mutableStateOf(false) }
    var createDialogInitialMode by remember { mutableStateOf(TournamentMode.FULL_MAP) }
    var manageTargetTournament by remember { mutableStateOf<Tournament?>(null) }
    var roomTargetTournament by remember { mutableStateOf<Tournament?>(null) }
    var killMatch by remember { mutableStateOf<Tournament?>(null) }
    var viewScreenshotTarget by remember { mutableStateOf<Pair<Tournament, Registration>?>(null) }
    var fakePenaltyTarget by remember { mutableStateOf<Pair<Tournament, Registration>?>(null) }
    var manualPenaltyUser by remember { mutableStateOf<UserProfile?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("STAFF PANEL", style = MaterialTheme.typography.headlineMedium, color = TacticalCyan)
        }

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = CarbonSurface,
            contentColor = TacticalCyan,
            edgePadding = 12.dp
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Rooms") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        text = if (proofConflictCount > 0) "Proofs ($proofConflictCount)" else "Proofs",
                        color = if (proofConflictCount > 0) CrimsonFire else TextSecondary
                    )
                },
                modifier = Modifier.testTag("staff_proofs_tab")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = {
                    Text(
                        text = if (openTicketCount > 0) "Issues ($openTicketCount)" else "Issues",
                        color = if (openTicketCount > 0) SolarAmber else TextSecondary
                    )
                },
                modifier = Modifier.testTag("staff_disputes_tab")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text(if (pendingTxs.isNotEmpty()) "Wallet (${pendingTxs.size})" else "Wallet") }
            )
            Tab(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                text = {
                    Text(
                        text = if (bannedUsersCount > 0) "Bans ($bannedUsersCount)" else "Bans",
                        color = if (bannedUsersCount > 0) WarningYellow else TextSecondary
                    )
                },
                modifier = Modifier.testTag("staff_bans_tab")
            )
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    createDialogInitialMode = TournamentMode.FULL_MAP
                                    showCreateDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("create_tournament_button")
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Full Map Custom", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    createDialogInitialMode = TournamentMode.CLASH_SQUAD
                                    showCreateDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TacticalCyan.copy(alpha = 0.2f),
                                    contentColor = TacticalCyan
                                ),
                                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("create_cs_tournament_button")
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clash Squad", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (tournaments.isEmpty()) {
                        item {
                            EmptyArenaBox(
                                icon = { Icon(Icons.Default.SportsScore, null, tint = TacticalCyan, modifier = Modifier.size(36.dp)) },
                                title = "No custom tournaments yet",
                                subtitle = "Tap Create Custom Match above to launch Full Map or Clash Squad."
                            )
                        }
                    } else {
                        items(tournaments, key = { it.id }) { tour ->
                            StaffTournamentCard(
                                tournament = tour,
                                isBusy = isBusy,
                                onEditRoom = {
                                    onSelectTournament(tour.id)
                                    roomTargetTournament = tour
                                },
                                onManageEverything = {
                                    onSelectTournament(tour.id)
                                    manageTargetTournament = tour
                                },
                                onSetStatus = { st -> onUpdateStatus(tour.id, st) },
                                onCancelRefund = { onCancelAndRefund(tour) },
                                onDeleteCancelled = { onDeleteCancelledTournament(tour.id) },
                                onDeleteRoom = { onDeleteTournament(tour.id) },
                                onCompleteAndArchive = { onCompleteAndArchiveMatch(tour) },
                                onOpenKills = {
                                    onSelectTournament(tour.id)
                                    killMatch = tour
                                    proofsSubTab = 1
                                    selectedTab = 1
                                }
                            )
                        }
                    }
                }
            }

            1 -> Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = proofsSubTab == 0,
                        onClick = { proofsSubTab = 0 },
                        label = { Text(if (proofConflictCount > 0) "CS Proofs ($proofConflictCount)" else "CS Proofs") },
                        modifier = Modifier.testTag("staff_cs_proofs_chip")
                    )
                    FilterChip(
                        selected = proofsSubTab == 1,
                        onClick = { proofsSubTab = 1 },
                        label = { Text("Full Map Kills") },
                        modifier = Modifier.testTag("staff_kills_chip")
                    )
                }
                if (proofsSubTab == 0) {
                    DisputesReviewContent(
                        panelTitle = "STAFF",
                        tournaments = tournaments,
                        allUsers = allUsers,
                        selectedRegistrations = selectedRegistrations,
                        isBusy = isBusy,
                        onSelectTournament = onSelectTournament,
                        onCreditFullWinnerPrize = onCreditFullWinnerPrize,
                        onPenalizeFakeScreenshot = onPenalizeFakeScreenshot
                    )
                } else {
                val activeMatch = killMatch ?: tournaments.firstOrNull()
                LaunchedEffect(activeMatch?.id) {
                    if (activeMatch != null) {
                        onSelectTournament(activeMatch.id)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("SELECT MATCH FOR PROOF & KILL VERIFICATION", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                    if (tournaments.isEmpty()) {
                        item {
                            EmptyArenaBox(
                                icon = { Icon(Icons.Default.SportsScore, null, tint = SolarAmber, modifier = Modifier.size(36.dp)) },
                                title = "No matches available",
                                subtitle = "Create a custom match first, then inspect proofs & manual kills here."
                            )
                        }
                    } else {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                tournaments.take(8).forEach { tour ->
                                    val selected = activeMatch?.id == tour.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            killMatch = tour
                                            onSelectTournament(tour.id)
                                        },
                                        label = {
                                            val tag = if (tour.resultDisputed) "⚠️ DISPUTED • " else ""
                                            Text("$tag${tour.title} (${tour.joinedCount}/${tour.maxSlots}) • ₹${tour.perKillReward}/Kill")
                                        }
                                    )
                                }
                            }
                        }

                        if (activeMatch != null) {
                            item {
                                val settledTotal = selectedRegistrations.sumOf { it.totalPayout }
                                val isCs = activeMatch.parsedMode == TournamentMode.CLASH_SQUAD
                                val grossBase = if (isCs) activeMatch.entryFee * 2L else activeMatch.grossCurrentPool
                                val commAmt = if (isCs) {
                                    Tournament.computeClashSquadCommission(activeMatch.entryFee, activeMatch.commissionPercent)
                                } else {
                                    (grossBase * activeMatch.commissionPercent) / 100L
                                }
                                Surface(
                                    color = CarbonSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(activeMatch.title, style = MaterialTheme.typography.titleMedium, color = SolarGold)
                                        Text(
                                            if (isCs) {
                                                "Entry: ₹${activeMatch.entryFee} (2-Side Pool ₹$grossBase) • ${activeMatch.commissionPercent}% Comm ₹$commAmt • Winner Prize: ₹${activeMatch.winningPrize}"
                                            } else {
                                                "Per Kill: ₹${activeMatch.perKillReward} • Commission: ${activeMatch.commissionPercent}% (₹$commAmt of ₹$grossBase)"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            "Total Credited So Far: ₹$settledTotal",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldWin
                                        )
                                        if (activeMatch.parsedMode == TournamentMode.FULL_MAP) {
                                            Button(
                                                onClick = { onCompleteAndArchiveMatch(activeMatch) },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = TacticalCyan,
                                                    contentColor = ObsidianBg
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp)
                                                    .testTag("verify_complete_archive_${activeMatch.id}")
                                            ) {
                                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Complete & Archive (All Coins Distributed)", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            if (activeMatch.parsedMode == TournamentMode.FULL_MAP) {
                                item(key = "staff_slot_sheet_${activeMatch.id}") {
                                    FullMapStaffSlotSettlement(
                                        tournament = activeMatch,
                                        registrations = selectedRegistrations,
                                        playerEmailsById = usersById.mapValues { it.value.email },
                                        isBusy = isBusy,
                                        onSettle = { reg, kills, bonus ->
                                            onSettleManualKills(activeMatch, reg, kills, bonus)
                                        }
                                    )
                                }
                            }

                            if (selectedRegistrations.isEmpty()) {
                                item {
                                    EmptyArenaBox(
                                        icon = { Icon(Icons.Default.SportsScore, null, tint = TacticalCyan, modifier = Modifier.size(34.dp)) },
                                        title = "No players in this room yet",
                                        subtitle = "Tap a match with joined players to enter manual kills."
                                    )
                                }
                            } else {
                                items(selectedRegistrations, key = { "${it.tournamentId}_${it.userId}" }) { reg ->
                                    val playerUser = usersById[reg.userId]
                                    ManualKillPlayerRow(
                                        tournament = activeMatch,
                                        registration = reg,
                                        playerEmail = playerUser?.email ?: "Verified Player",
                                        isBusy = isBusy,
                                        onViewScreenshot = { viewScreenshotTarget = activeMatch to reg },
                                        onCreditFullPrize = { onCreditFullWinnerPrize(activeMatch, reg) },
                                        onPenalizeFakeProof = { fakePenaltyTarget = activeMatch to reg },
                                        onSettle = { kills, bonus ->
                                            onSettleManualKills(activeMatch, reg, kills, bonus)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }

            2 -> AdminDisputeTicketsContent(
                tickets = allDisputes,
                isBusy = isBusy,
                onUpdateTicket = onUpdateDispute,
                canDelete = false
            )

            3 -> WalletApprovalQueueContent(
                allTransactions = allTransactions,
                isBusy = isBusy,
                onApproveDeposit = onApproveDeposit,
                onRejectDeposit = onRejectDeposit,
                onApproveWithdrawal = onApproveWithdrawal,
                onRejectWithdrawal = onRejectWithdrawal,
                allUsers = allUsers
            )

            4 -> Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = bansSubTab == 0,
                        onClick = { bansSubTab = 0 },
                        label = { Text(if (bannedUsersCount > 0) "Users ($bannedUsersCount banned)" else "Users & Bans") }
                    )
                    FilterChip(
                        selected = bansSubTab == 1,
                        onClick = { bansSubTab = 1 },
                        label = { Text("Completed (${completedMatches.size})") },
                        modifier = Modifier.testTag("staff_completed_tab")
                    )
                }
                if (bansSubTab == 1) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (completedMatches.isEmpty()) {
                            item {
                                EmptyArenaBox(
                                    icon = { Icon(Icons.Default.Check, null, tint = TacticalCyan, modifier = Modifier.size(36.dp)) },
                                    title = "No completed matches yet",
                                    subtitle = "Settled matches archive here automatically."
                                )
                            }
                        } else {
                            items(completedMatches, key = { "staff_completed_${it.id}" }) { match ->
                                CompletedMatchCard(
                                    match = match,
                                    showPrivatePlayerView = false
                                )
                            }
                        }
                    }
                } else {
                val sortedUsers = remember(allUsers) {
                    allUsers.sortedWith(
                        compareByDescending<UserProfile> { it.isEffectivelyBanned() }
                            .thenByDescending { it.banStrikes }
                    )
                }
                var searchBans by remember { mutableStateOf("") }
                val filteredUsers = remember(sortedUsers, searchBans) {
                    val q = searchBans.trim().lowercase()
                    if (q.isEmpty()) sortedUsers
                    else sortedUsers.filter {
                        it.inGameName.lowercase().contains(q) ||
                            it.ffUid.lowercase().contains(q) ||
                            it.email.lowercase().contains(q)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = searchBans,
                            onValueChange = { searchBans = it },
                            label = { Text("Search Players / Banned Users") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (filteredUsers.isEmpty()) {
                        item {
                            EmptyArenaBox(
                                icon = { Icon(Icons.Default.Check, null, tint = EmeraldWin, modifier = Modifier.size(36.dp)) },
                                title = "No matching players",
                                subtitle = "Temporarily banned (1st fake claim) and permanently banned (2nd strike) accounts appear here."
                            )
                        }
                    } else {
                        items(filteredUsers, key = { it.userId }) { player ->
                            val tempActive = player.isTemporaryBanActive()
                            val permBan = player.isPermanentBan
                            Surface(
                                color = SlateCard,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        permBan -> CrimsonFire
                                        tempActive -> WarningYellow
                                        else -> BorderSteel
                                    }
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
                                            Text(
                                                "IGN: ${player.inGameName.ifBlank { player.displayName.ifBlank { "Player" } }}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = SolarAmber
                                            )
                                            Text("FF UID: ${player.ffUid.ifBlank { "-" }}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                            Text("Gmail: ${player.email}", style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (permBan) {
                                                StatusBadge("PERM BANNED (${player.banStrikes}/2)", CrimsonFire)
                                            } else if (tempActive) {
                                                val minsLeft = (player.remainingBanMillis() / 60_000L).coerceAtLeast(1L)
                                                StatusBadge("TEMP BAN ${minsLeft / 60L}h ${minsLeft % 60L}m", WarningYellow)
                                            } else if (player.banStrikes > 0L) {
                                                StatusBadge("STRIKE ${player.banStrikes}/2", WarningYellow)
                                            } else {
                                                StatusBadge("ACTIVE", EmeraldWin)
                                            }
                                        }
                                    }
                                    if (player.banReason.isNotBlank() && (permBan || tempActive)) {
                                        Text(
                                            "Reason: ${player.banReason}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (permBan) CrimsonFire else WarningYellow
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { manualPenaltyUser = player },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("staff_manual_penalty_${player.userId}")
                                        ) {
                                            Text("Penalty", color = SolarAmber, fontWeight = FontWeight.Bold)
                                        }
                                        if (player.banned) {
                                            Button(
                                                onClick = { onToggleBan(player, false) },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = EmeraldWin,
                                                    contentColor = ObsidianBg
                                                ),
                                                modifier = Modifier.testTag("staff_remove_ban_${player.userId}")
                                            ) {
                                                Text("Remove Ban", fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            TextButton(
                                                onClick = { onToggleBan(player, true) },
                                                enabled = !isBusy,
                                                modifier = Modifier.testTag("staff_ban_user_${player.userId}")
                                            ) {
                                                Text("Ban User", color = CrimsonFire)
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
    }

    if (showCreateDialog) {
        CreateTournamentDialog(
            initialMode = createDialogInitialMode,
            defaultPerKill = appConfig.perKillReward,
            defaultCommission = appConfig.commissionPercent,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, mode, mapName, teamType, entryFee, perKill, comm, winPrize, slots, timeText, rules,
                         csRounds, csCoin, csLimitedAmmo, csSkill, csAttr, csFall, csAirdrop, csAllGuns, csGuns ->
                onCreateTournament(
                    title, mode, mapName, teamType, entryFee, perKill, comm, winPrize, slots, timeText, rules,
                    csRounds, csCoin, csLimitedAmmo, csSkill, csAttr, csFall, csAirdrop, csAllGuns, csGuns
                )
                showCreateDialog = false
            }
        )
    }

    manageTargetTournament?.let { tour ->
        val latestTour = tournaments.firstOrNull { it.id == tour.id } ?: tour
        ManageStaffTournamentDialog(
            tournament = latestTour,
            isBusy = isBusy,
            onDismiss = { manageTargetTournament = null },
            onOpenRoomCredentials = {
                manageTargetTournament = null
                onSelectTournament(latestTour.id)
                roomTargetTournament = latestTour
            },
            onCancelAndRefundAll = {
                onCancelAndRefund(latestTour)
                manageTargetTournament = null
            },
            onDeleteRoom = {
                onDeleteTournament(latestTour.id)
                manageTargetTournament = null
            },
            onSaveAll = { title, mode, mapName, teamType, entryFee, perKill, comm, winPrize, slots, timeText, rules, status,
                          csRounds, csCoin, csLimitedAmmo, csSkill, csAttr, csFall, csAirdrop, csAllGuns, csGuns ->
                onUpdateTournament(
                    latestTour, title, mode, mapName, teamType, entryFee, perKill, comm, winPrize, slots, timeText, rules, status,
                    csRounds, csCoin, csLimitedAmmo, csSkill, csAttr, csFall, csAirdrop, csAllGuns, csGuns
                )
                manageTargetTournament = null
            }
        )
    }

    roomTargetTournament?.let { tour ->
        RoomCredentialsEditorDialog(
            tournament = tour,
            existingCreds = selectedRoomCredentials,
            onDismiss = { roomTargetTournament = null },
            onSave = { roomId, pass, note, reveal ->
                onPublishRoom(tour.id, roomId, pass, note, reveal)
                roomTargetTournament = null
            }
        )
    }

    viewScreenshotTarget?.let { (tour, reg) ->
        WinningScreenshotViewerDialog(
            registration = reg,
            winningPrize = tour.winningPrize,
            onCreditFullPrize = {
                onCreditFullWinnerPrize(tour, reg)
                viewScreenshotTarget = null
            },
            onPenalizeFakeProof = {
                viewScreenshotTarget = null
                fakePenaltyTarget = tour to reg
            },
            onDismiss = { viewScreenshotTarget = null }
        )
    }

    fakePenaltyTarget?.let { (tour, reg) ->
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
            onDismiss = { fakePenaltyTarget = null },
            onConfirmBanAndDeduct = { amount, reason ->
                onPenalizeFakeScreenshot(tour, reg, amount, reason)
                fakePenaltyTarget = null
            }
        )
    }

    manualPenaltyUser?.let { target ->
        ManualPenaltyDialog(
            targetUser = target,
            onDismiss = { manualPenaltyUser = null },
            onApply = { penaltyType, durationHours, amount, reason ->
                onApplyManualPenalty(target, penaltyType, durationHours, amount, reason)
                manualPenaltyUser = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffTournamentCard(
    tournament: Tournament,
    isBusy: Boolean,
    onEditRoom: () -> Unit,
    onManageEverything: () -> Unit,
    onSetStatus: (TournamentStatus) -> Unit,
    onCancelRefund: () -> Unit,
    onDeleteCancelled: () -> Unit,
    onDeleteRoom: () -> Unit,
    onCompleteAndArchive: () -> Unit,
    onOpenKills: () -> Unit
) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (tournament.resultDisputed) CrimsonFire else BorderSteel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ModeBadge(tournament.parsedMode)
                    StatusBadge("${tournament.joinedCount}/${tournament.maxSlots} Slots", TextPrimary)
                    if (tournament.isUserCreated) {
                        StatusBadge("USER CS", SolarAmber)
                    }
                    if (tournament.resultDisputed) {
                        StatusBadge("DISPUTED", CrimsonFire)
                    }
                }
                TournamentStatusBadge(tournament.parsedStatus)
            }
            Text(tournament.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(
                if (tournament.parsedMode == TournamentMode.CLASH_SQUAD) {
                    "Entry ₹${tournament.entryFee} • ${tournament.commissionPercent}% Comm • Winner ₹${tournament.winningPrize} • ${tournament.teamType}"
                } else {
                    "Entry ₹${tournament.entryFee} • ₹${tournament.perKillReward}/Kill • ${tournament.commissionPercent}% Comm • Booyah ₹${tournament.winningPrize}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onEditRoom,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan.copy(alpha = 0.2f), contentColor = TacticalCyan),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Key, null, modifier = Modifier.size(16.dp))
                    Text(if (tournament.roomRevealed) " Room Live" else " Set Room")
                }
                Button(
                    onClick = onOpenKills,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Verify Proofs & Pay", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = onManageEverything,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CarbonSurface,
                    contentColor = TacticalCyan
                ),
                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manage_staff_tour_${tournament.id}")
            ) {
                Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Manage Everything (Edit Settings / Status / Guns)", fontWeight = FontWeight.Bold)
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                when (tournament.parsedStatus) {
                    TournamentStatus.UPCOMING -> {
                        TextButton(onClick = { onSetStatus(TournamentStatus.LIVE) }, enabled = !isBusy) {
                            Text("Go Live", color = EmeraldWin)
                        }
                        TextButton(
                            onClick = onCancelRefund,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("staff_cancel_refund_${tournament.id}")
                        ) {
                            Text("Cancel & Refund", color = CrimsonFire)
                        }
                        TextButton(
                            onClick = onDeleteRoom,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("staff_delete_room_${tournament.id}")
                        ) {
                            Icon(Icons.Default.DeleteSweep, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", color = TextMuted)
                        }
                    }
                    TournamentStatus.LIVE -> {
                        if (tournament.parsedMode == TournamentMode.FULL_MAP) {
                            Button(
                                onClick = onCompleteAndArchive,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                modifier = Modifier.testTag("staff_complete_archive_${tournament.id}")
                            ) {
                                Text("Complete & Archive", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            TextButton(onClick = { onSetStatus(TournamentStatus.COMPLETED) }, enabled = !isBusy) {
                                Text("Mark Completed", color = TacticalCyan)
                            }
                        }
                        TextButton(
                            onClick = onCancelRefund,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("staff_cancel_refund_${tournament.id}")
                        ) {
                            Text("Cancel & Refund", color = CrimsonFire)
                        }
                        TextButton(
                            onClick = onDeleteRoom,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("staff_delete_room_${tournament.id}")
                        ) {
                            Icon(Icons.Default.DeleteSweep, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", color = TextMuted)
                        }
                    }
                    TournamentStatus.COMPLETED -> {
                        Button(
                            onClick = onCompleteAndArchive,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                            modifier = Modifier.testTag("staff_complete_archive_${tournament.id}")
                        ) {
                            Text("Archive & Delete", fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = onDeleteRoom,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("staff_delete_room_${tournament.id}")
                        ) {
                            Icon(Icons.Default.DeleteSweep, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", color = TextMuted)
                        }
                    }
                    TournamentStatus.CANCELLED -> {
                        Surface(
                            color = CrimsonFire.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Cancelled • auto-removing < 2m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonFire,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDeleteCancelled, enabled = !isBusy) {
                                    Icon(Icons.Default.DeleteSweep, null, tint = CrimsonFire, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remove Now", color = CrimsonFire)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualKillPlayerRow(
    tournament: Tournament,
    registration: Registration,
    playerEmail: String,
    isBusy: Boolean,
    onViewScreenshot: () -> Unit,
    onCreditFullPrize: () -> Unit,
    onPenalizeFakeProof: () -> Unit,
    onSettle: (kills: Long, bonus: Long) -> Unit
) {
    var kills by remember(registration.id, registration.kills) { mutableLongStateOf(registration.kills) }
    var bonusText by remember(registration.id, registration.placementBonus) {
        mutableStateOf(registration.placementBonus.toString())
    }
    val bonus = bonusText.toLongOrNull() ?: 0L
    val killCash = kills * tournament.perKillReward
    val totalCash = killCash + bonus
    val victoryBitmap = remember(registration.winningScreenshotBase64) {
        decodeQrBase64(registration.winningScreenshotBase64)
    }
    val historyBitmap = remember(registration.historyScreenshotBase64) {
        decodeQrBase64(registration.historyScreenshotBase64)
    }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (registration.settled) EmeraldWin.copy(alpha = 0.55f) else BorderSteel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadge("SLOT #${registration.slotNumber}", SolarAmber)
                        Text(registration.inGameName, style = MaterialTheme.typography.titleMedium, color = SolarAmber)
                    }
                    Text("FF UID: ${registration.ffUid}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    Text("Gmail: $playerEmail", style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    when (registration.matchResultClaim) {
                        "WON" -> StatusBadge("CLAIMED WON", SolarAmber)
                        "LOST" -> StatusBadge("CLAIMED LOST", TacticalCyan)
                    }
                    if (registration.settled) {
                        StatusBadge("✅ SETTLED ₹${registration.totalPayout}", EmeraldWin)
                    } else if (registration.hasWinningScreenshot) {
                        StatusBadge("2 PROOFS ✓", EmeraldWin)
                    } else if (registration.hasAnyProof) {
                        StatusBadge("1/2 PROOFS", WarningYellow)
                    }
                }
            }

            val zoomedState = remember { mutableStateOf<Pair<String, ImageBitmap>?>(null) }
            if (victoryBitmap != null || historyBitmap != null) {
                Surface(
                    color = EmeraldWin.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            victoryBitmap?.let { bmp ->
                                ZoomableProofThumbnail(
                                    bitmap = bmp,
                                    label = "Victory",
                                    contentDescription = "Zoom Victory Scoreboard Proof",
                                    onClick = { zoomedState.value = "Proof 1 • In-Game Victory (${registration.inGameName})" to bmp },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            historyBitmap?.let { bmp ->
                                ZoomableProofThumbnail(
                                    bitmap = bmp,
                                    label = "History",
                                    contentDescription = "Zoom Game History Proof",
                                    onClick = { zoomedState.value = "Proof 2 • Game History (${registration.inGameName})" to bmp },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (registration.screenshotNote.isNotBlank()) {
                            Text(registration.screenshotNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        TextButton(
                            onClick = onViewScreenshot,
                            modifier = Modifier.testTag("view_screenshot_${registration.userId}")
                        ) {
                            Icon(Icons.Default.ZoomIn, null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Inspect & Zoom Both Proofs", color = TacticalCyan)
                        }
                    }
                }
                zoomedState.value?.let { (label, bmp) ->
                    ZoomableProofDialog(
                        title = label,
                        subtitle = "#${registration.slotNumber} ${registration.inGameName} • FF UID: ${registration.ffUid}",
                        bitmap = bmp,
                        onDismiss = { zoomedState.value = null }
                    )
                }
                if (!registration.settled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (tournament.winningPrize > 0L) {
                            Button(
                                onClick = onCreditFullPrize,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("send_full_prize_${registration.userId}")
                            ) {
                                Text("Distribute ₹${tournament.winningPrize}", fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = onPenalizeFakeProof,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonFire.copy(alpha = 0.2f),
                                contentColor = CrimsonFire
                            ),
                            border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ban_fake_proof_${registration.userId}")
                        ) {
                            Text("Fake: Ban & Minus", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Text(
                    text = if (tournament.parsedMode == TournamentMode.FULL_MAP) {
                        "Full Map Manual Verification — Enter Kills & Booyah Bonus below."
                    } else {
                        "No winning screenshot proof submitted by player yet."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tournament.parsedMode == TournamentMode.FULL_MAP) SolarAmber else TextMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stepper with 48dp IconButtons
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (kills > 0) kills-- },
                        modifier = Modifier.testTag("dec_kills_${registration.userId}")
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
                        modifier = Modifier.testTag("inc_kills_${registration.userId}")
                    ) {
                        Icon(Icons.Default.Add, "Increase kills", tint = EmeraldWin, modifier = Modifier.size(20.dp))
                    }
                }

                OutlinedTextField(
                    value = bonusText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 6) bonusText = it },
                    label = { Text("Win Bonus ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.width(120.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kill ₹$killCash + Bonus ₹$bonus = ₹$totalCash",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldWin
                )
                Button(
                    onClick = { onSettle(kills, bonus) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                    modifier = Modifier.testTag("settle_kills_${registration.userId}")
                ) {
                    Text(if (registration.settled) "✅ Update" else "Credit ₹$totalCash", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateTournamentDialog(
    initialMode: TournamentMode = TournamentMode.FULL_MAP,
    defaultPerKill: Long,
    defaultCommission: Long,
    onDismiss: () -> Unit,
    onCreate: (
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
    var mode by remember { mutableStateOf(initialMode) }
    var title by remember {
        mutableStateOf(if (initialMode == TournamentMode.CLASH_SQUAD) "Clash Squad 1v1" else "Bermuda Full Map SOLO #1")
    }
    var mapName by remember { mutableStateOf("Bermuda") }
    var teamType by remember {
        mutableStateOf(if (initialMode == TournamentMode.CLASH_SQUAD) "1V1" else "SOLO")
    }
    var entryFeeText by remember { mutableStateOf("50") }
    var perKillText by remember {
        mutableStateOf(if (initialMode == TournamentMode.CLASH_SQUAD) "0" else defaultPerKill.toString())
    }
    var commText by remember { mutableStateOf(defaultCommission.toString()) }
    var maxSlotsText by remember {
        mutableStateOf(if (initialMode == TournamentMode.CLASH_SQUAD) "2" else "48")
    }
    var winningPrizeText by remember { mutableStateOf("400") }
    var scheduleText by remember { mutableStateOf(NepalTimeHelper.currentNepalTimeFormatted()) }
    var rulesText by remember { mutableStateOf("No hacks/panels. Must join with registered IGN & FF UID.") }

    var csRounds by remember { mutableLongStateOf(13L) }
    var csDefaultCoin by remember { mutableLongStateOf(1500L) }
    var unlimitedAmmo by remember { mutableStateOf(true) }
    var characterSkill by remember { mutableStateOf(true) }
    var gunAttributes by remember { mutableStateOf(true) }
    var fallDamage by remember { mutableStateOf(true) }
    var airdrop by remember { mutableStateOf(false) }
    var allGuns by remember { mutableStateOf(true) }
    var selectedGuns by remember { mutableStateOf(FreeFireWeapons.ALL_GUNS.toSet()) }

    val entryFee = entryFeeText.toLongOrNull() ?: 0L
    val perKill = perKillText.toLongOrNull() ?: 25L
    val comm = (commText.toLongOrNull() ?: 20L).coerceIn(0L, 50L)
    val maxSlots = if (mode == TournamentMode.CLASH_SQUAD) {
        2L
    } else {
        (maxSlotsText.toLongOrNull() ?: 48L).coerceIn(2L, 100L)
    }
    val grossPool = entryFee * maxSlots
    val commAmount = (grossPool * comm) / 100L
    val netPool = grossPool - commAmount
    val csCommAmount = Tournament.computeClashSquadCommission(entryFee, comm)
    val csAutoWinPrize = Tournament.computeClashSquadWinnerPrize(entryFee, comm)
    val winPrize = if (mode == TournamentMode.CLASH_SQUAD) csAutoWinPrize else (winningPrizeText.toLongOrNull() ?: netPool)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Tournament", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == TournamentMode.FULL_MAP,
                        onClick = {
                            mode = TournamentMode.FULL_MAP
                            mapName = "Bermuda"
                            teamType = "SOLO"
                            maxSlotsText = "48"
                            title = "Bermuda Full Map #1"
                        },
                        label = { Text("Full Map") }
                    )
                    FilterChip(
                        selected = mode == TournamentMode.CLASH_SQUAD,
                        onClick = {
                            mode = TournamentMode.CLASH_SQUAD
                            mapName = "Bermuda"
                            teamType = "1V1"
                            maxSlotsText = "2"
                            perKillText = "0"
                            title = "Clash Squad 1v1"
                        },
                        label = { Text("Clash Squad") }
                    )
                }

                if (mode == TournamentMode.FULL_MAP) {
                    Text("Full Map Format (Free Fire Custom)", style = MaterialTheme.typography.labelMedium, color = SolarAmber)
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
                                    val recSlots = Tournament.recommendedFullMapSlots(fmt)
                                    maxSlotsText = recSlots.toString()
                                    title = "$mapName Full Map $fmt #1"
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("full_map_format_${fmt.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = Tournament.fullMapFormatDescription(teamType),
                        style = MaterialTheme.typography.bodySmall,
                        color = TacticalCyan,
                        modifier = Modifier.testTag("full_map_format_hint")
                    )
                } else {
                    Text("CS Format", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1V1", "2V2", "3V3", "4V4").forEach { fmt ->
                            FilterChip(
                                selected = teamType.equals(fmt, ignoreCase = true),
                                onClick = {
                                    val oldFmt = teamType.lowercase()
                                    val newFmt = fmt.lowercase()
                                    teamType = fmt
                                    maxSlotsText = "2"
                                    title = if (title.contains(oldFmt, ignoreCase = true)) {
                                        title.replace(oldFmt, newFmt, ignoreCase = true)
                                    } else {
                                        "Clash Squad $newFmt"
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
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Match Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mapName, onValueChange = { mapName = it }, label = { Text("Map") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = teamType,
                        onValueChange = { raw ->
                            val upper = raw.uppercase()
                            teamType = upper
                            if (mode == TournamentMode.FULL_MAP && upper in listOf("SOLO", "DUO", "TRIO", "3V3", "SQUAD", "4V4")) {
                                maxSlotsText = Tournament.recommendedFullMapSlots(upper).toString()
                            }
                        },
                        label = { Text(if (mode == TournamentMode.CLASH_SQUAD) "Format (1V1..4V4)" else "Format (SOLO/DUO/3V3/SQUAD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = entryFeeText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) entryFeeText = it },
                        label = { Text("Entry ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (mode == TournamentMode.FULL_MAP) {
                        val unitLabel = Tournament.fullMapUnitLabel(teamType)
                        OutlinedTextField(
                            value = maxSlotsText,
                            onValueChange = { if (it.all { c -> c.isDigit() }) maxSlotsText = it },
                            label = { Text("${unitLabel}s (2-100)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("full_map_max_slots_input")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mode == TournamentMode.FULL_MAP) {
                        OutlinedTextField(
                            value = perKillText,
                            onValueChange = { if (it.all { c -> c.isDigit() }) perKillText = it },
                            label = { Text("Per Kill ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = commText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) commText = it },
                        label = { Text("Comm %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (mode == TournamentMode.FULL_MAP) {
                    OutlinedTextField(
                        value = winningPrizeText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) winningPrizeText = it },
                        label = { Text("Booyah / Winning Bonus ₹") },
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
                            text = "Auto Winner Prize: ₹$winPrize (2-Side Pool ₹${entryFee * 2L} - $comm% Commission ₹$csCommAmount)",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldWin,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (mode == TournamentMode.CLASH_SQUAD) {
                    HorizontalDivider(color = BorderSteel)
                    Text("Clash Squad Room Settings", style = MaterialTheme.typography.labelLarge, color = TacticalCyan)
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Unlimited Ammo", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = unlimitedAmmo, onCheckedChange = { unlimitedAmmo = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Character Skill", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = characterSkill, onCheckedChange = { characterSkill = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Gun Attributes", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = gunAttributes, onCheckedChange = { gunAttributes = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Fall Damage", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = fallDamage, onCheckedChange = { fallDamage = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Airdrop", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = airdrop, onCheckedChange = { airdrop = it })
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = allGuns,
                            onClick = { allGuns = true; selectedGuns = FreeFireWeapons.ALL_GUNS.toSet() },
                            label = { Text("All ${FreeFireWeapons.ALL_GUNS.size} Guns") }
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
                    }
                }

                Surface(color = CarbonSurface, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, BorderSteel)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Live Pool Preview", style = MaterialTheme.typography.labelMedium, color = SolarGold)
                        Text("Gross Pool: ₹$grossPool • $comm% Commission: ₹$commAmount • Net Pool: ₹$netPool", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = scheduleText,
                        onValueChange = { scheduleText = it },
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
                OutlinedTextField(value = rulesText, onValueChange = { rulesText = it }, label = { Text("Match Rules") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalGuns = if (allGuns || selectedGuns.isEmpty()) FreeFireWeapons.ALL_GUNS else FreeFireWeapons.ALL_GUNS.filter { selectedGuns.contains(it) }
                    onCreate(
                        title, mode, mapName, teamType, entryFee, perKill, comm, winPrize, maxSlots, scheduleText, rulesText,
                        csRounds, csDefaultCoin, !unlimitedAmmo, characterSkill, gunAttributes, fallDamage, airdrop, allGuns, finalGuns
                    )
                },
                enabled = title.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg)
            ) {
                Text("Create Match", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RoomCredentialsEditorDialog(
    tournament: Tournament,
    existingCreds: RoomCredentials?,
    onDismiss: () -> Unit,
    onSave: (roomId: String, pass: String, note: String, reveal: Boolean) -> Unit
) {
    var roomId by remember(existingCreds) { mutableStateOf(existingCreds?.roomId ?: "") }
    var pass by remember(existingCreds) { mutableStateOf(existingCreds?.roomPassword ?: "") }
    var note by remember(existingCreds) { mutableStateOf(existingCreds?.note ?: "Join 10 mins before start") }
    var reveal by remember(tournament.roomRevealed) { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Room ID & Password", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tournament.title, style = MaterialTheme.typography.titleSmall, color = SolarAmber)
                OutlinedTextField(value = roomId, onValueChange = { roomId = it }, label = { Text("Custom Room ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Room Password") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Staff Note") }, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reveal to Joined Players", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(checked = reveal, onCheckedChange = { reveal = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(roomId, pass, note, reveal) },
                enabled = roomId.isNotBlank() && pass.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg)
            ) {
                Text("Save Room", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
