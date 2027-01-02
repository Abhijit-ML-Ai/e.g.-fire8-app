package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAlert
import com.example.data.model.AppConfig
import com.example.data.model.UserProfile
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import com.example.data.model.DisputeStatus
import com.example.data.model.DisputeTicket
import com.example.data.model.Registration
import com.example.data.model.StaffEmailGrant
import com.example.data.model.Tournament
import com.example.data.model.TransactionStatus
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.model.WalletTransaction
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Switch
import com.example.BuildConfig
import com.example.ai.HealthJumpTarget
import com.example.data.model.AiCeoPayroll
import com.example.data.model.AiEmployee
import com.example.data.model.AiEmployeeSpecialty
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.ui.components.AdminDisputeTicketsContent
import com.example.ui.components.AdminSignedAgreementsContent
import com.example.ui.components.AdminStaffAlertsContent
import com.example.ui.components.AiCeoDashboardContent
import com.example.ui.components.NewCustomRoomParams
import com.example.ui.components.BankQrCard
import com.example.ui.components.DailyFinanceReportCard
import com.example.ui.components.DisputesReviewContent
import com.example.ui.components.EmptyArenaBox
import com.example.ui.components.EsewaQrCard
import com.example.ui.components.FullMapStaffSlotSettlement
import com.example.ui.components.ManualPenaltyDialog
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.WalletApprovalQueueContent
import com.example.ui.components.encodeUriToCompactQrBase64
import com.example.util.RoomNotificationHelper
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    appConfig: AppConfig,
    tournamentsState: UiState<List<Tournament>>,
    allUsers: List<UserProfile>,
    staffEmails: List<StaffEmailGrant>,
    selectedRegistrations: List<Registration>,
    isBusy: Boolean,
    onSelectTournament: (String?) -> Unit,
    onSaveConfig: (AppConfig) -> Unit,
    onSetUserRole: (UserProfile, UserRole) -> Unit,
    onToggleBan: (UserProfile, Boolean) -> Unit,
    onAdjustWallet: (UserProfile, Long, Long) -> Unit,
    onUpsertStaffEmail: (oldEmail: String?, newEmail: String, label: String) -> Unit,
    onRemoveStaffEmail: (email: String) -> Unit,
    onCreditFullWinnerPrize: (Tournament, Registration) -> Unit,
    onPenalizeFakeScreenshot: (Tournament, Registration, Long, String) -> Unit,
    allTransactions: List<WalletTransaction> = emptyList(),
    onApproveDeposit: (WalletTransaction) -> Unit = {},
    onRejectDeposit: (WalletTransaction, String) -> Unit = { _, _ -> },
    onApproveWithdrawal: (WalletTransaction, String) -> Unit = { _, _ -> },
    onRejectWithdrawal: (WalletTransaction, String) -> Unit = { _, _ -> },
    onSettleManualKills: (Tournament, Registration, Long, Long) -> Unit = { _, _, _, _ -> },
    onCompleteAndArchiveMatch: (Tournament) -> Unit = {},
    onApplyManualPenalty: (UserProfile, String, Long, Long, String) -> Unit = { _, _, _, _, _ -> },
    allDisputes: List<DisputeTicket> = emptyList(),
    onUpdateDispute: (DisputeTicket, DisputeStatus, String) -> Unit = { _, _, _ -> },
    onDeleteDispute: (DisputeTicket) -> Unit = {},
    adminAlerts: List<AdminAlert> = emptyList(),
    onMarkAdminAlertRead: (String) -> Unit = {},
    onClearAdminAlerts: (List<String>) -> Unit = {},
    openAlertsSignal: Int = 0,
    aiEmployees: List<AiEmployee> = emptyList(),
    aiCeoPayroll: AiCeoPayroll = AiCeoPayroll(),
    allUserDevices: List<com.example.data.model.UserDeviceInfo> = emptyList(),
    onCreateAiEmployee: (String, String, AiEmployeeSpecialty, String, Long) -> Unit = { _, _, _, _, _ -> },
    onUpdateAiEmployeeSalary: (AiEmployee, Long) -> Unit = { _, _ -> },
    onPayAiEmployeeSalary: (AiEmployee, String) -> Unit = { _, _ -> },
    onSaveAiCeoPayroll: (AiCeoPayroll) -> Unit = {},
    onSaveAiCeoSettingsWithFeedback: (AiCeoPayroll, String) -> Unit = { _, _ -> },
    onPayAiCeoSalary: (AiCeoPayroll, String) -> Unit = { _, _ -> },
    onPayAllActiveAiSalaries: (AiCeoPayroll, List<AiEmployee>, String) -> Unit = { _, _, _ -> },
    onSaveAiEmployeeReport: (AiEmployee, String) -> Unit = { _, _ -> },
    onToggleAiEmployeeStatus: (AiEmployee, Boolean) -> Unit = { _, _ -> },
    onDeleteAiEmployee: (AiEmployee) -> Unit = {},
    onCreateCustomRoom: (NewCustomRoomParams) -> Unit = {},
    onOpenStaffRooms: () -> Unit = {},
    onShowMessage: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var proofsSubTab by remember { mutableIntStateOf(0) } // 0=CS Conflicts, 1=Full Map Kills
    var usersSubTab by remember { mutableIntStateOf(0) } // 0=Users & Staff, 1=Agreements
    var setupSubTab by remember { mutableIntStateOf(0) } // 0=Fees & QR, 1=Update, 2=Policies

    LaunchedEffect(openAlertsSignal) {
        if (openAlertsSignal > 0) {
            selectedTab = 5
        }
    }
    val allTournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
    val proofConflictCount = remember(allTournaments) { allTournaments.count { it.resultDisputed } }
    val openTicketCount = remember(allDisputes) {
        allDisputes.count { it.parsedStatus == DisputeStatus.OPEN || it.parsedStatus == DisputeStatus.IN_REVIEW }
    }
    val pendingWalletCount = remember(allTransactions) {
        allTransactions.count { it.parsedStatus == TransactionStatus.PENDING }
    }
    val unreadAlertCount = remember(adminAlerts) {
        adminAlerts.count { !it.readByAdmin }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("ADMIN CONSOLE", style = MaterialTheme.typography.headlineMedium, color = CrimsonFire)
        }

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = CarbonSurface,
            contentColor = CrimsonFire,
            edgePadding = 12.dp
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("AI CEO") },
                modifier = Modifier.testTag("admin_ai_ceo_tab")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(if (proofConflictCount > 0) "Proofs ($proofConflictCount)" else "Proofs") },
                modifier = Modifier.testTag("admin_proofs_tab")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(if (openTicketCount > 0) "Issues ($openTicketCount)" else "Issues") },
                modifier = Modifier.testTag("admin_disputes_tab")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text(if (pendingWalletCount > 0) "Wallet ($pendingWalletCount)" else "Wallet") },
                modifier = Modifier.testTag("admin_wallet_tab")
            )
            Tab(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                text = { Text("Users") },
                modifier = Modifier.testTag("admin_users_tab")
            )
            Tab(
                selected = selectedTab == 5,
                onClick = { selectedTab = 5 },
                text = { Text(if (unreadAlertCount > 0) "Alerts ($unreadAlertCount)" else "Alerts") },
                modifier = Modifier.testTag("admin_alerts_tab")
            )
            Tab(
                selected = selectedTab == 6,
                onClick = { selectedTab = 6 },
                text = { Text("Setup") },
                modifier = Modifier.testTag("admin_setup_tab")
            )
        }

        when (selectedTab) {
            0 -> AiCeoDashboardContent(
                appConfig = appConfig,
                allUsers = allUsers,
                tournaments = allTournaments,
                allTransactions = allTransactions,
                allDisputes = allDisputes,
                aiEmployees = aiEmployees,
                aiCeoPayroll = aiCeoPayroll,
                allUserDevices = allUserDevices,
                isBusy = isBusy,
                onJumpToTarget = { target ->
                    selectedTab = when (target) {
                        HealthJumpTarget.PROOFS -> 1
                        HealthJumpTarget.ISSUES -> 2
                        HealthJumpTarget.WALLET -> 3
                        HealthJumpTarget.USERS -> 4
                        HealthJumpTarget.SETUP -> 6
                    }
                },
                onApplyConfigSuggestion = onSaveConfig,
                onCreateAiEmployee = onCreateAiEmployee,
                onUpdateAiEmployeeSalary = onUpdateAiEmployeeSalary,
                onPayAiEmployeeSalary = onPayAiEmployeeSalary,
                onSaveAiCeoPayroll = onSaveAiCeoPayroll,
                onSaveAiCeoSettingsWithFeedback = onSaveAiCeoSettingsWithFeedback,
                onPayAiCeoSalary = onPayAiCeoSalary,
                onPayAllActiveAiSalaries = onPayAllActiveAiSalaries,
                onSaveAiEmployeeReport = onSaveAiEmployeeReport,
                onToggleAiEmployeeStatus = onToggleAiEmployeeStatus,
                onDeleteAiEmployee = onDeleteAiEmployee,
                onCreateCustomRoom = onCreateCustomRoom,
                onOpenManageRooms = onOpenStaffRooms,
                onShowMessage = onShowMessage
            )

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
                        modifier = Modifier.testTag("admin_cs_proofs_chip")
                    )
                    FilterChip(
                        selected = proofsSubTab == 1,
                        onClick = { proofsSubTab = 1 },
                        label = { Text("Full Map") },
                        modifier = Modifier.testTag("admin_full_map_tab")
                    )
                }
                if (proofsSubTab == 0) {
                    DisputesReviewContent(
                        panelTitle = "ADMIN",
                        tournaments = allTournaments,
                        allUsers = allUsers,
                        selectedRegistrations = selectedRegistrations,
                        isBusy = isBusy,
                        onSelectTournament = onSelectTournament,
                        onCreditFullWinnerPrize = onCreditFullWinnerPrize,
                        onPenalizeFakeScreenshot = onPenalizeFakeScreenshot
                    )
                } else {
                    FullMapAdminTab(
                        tournaments = allTournaments,
                        allUsers = allUsers,
                        selectedRegistrations = selectedRegistrations,
                        isBusy = isBusy,
                        onSelectTournament = onSelectTournament,
                        onSettleManualKills = onSettleManualKills,
                        onCompleteAndArchiveMatch = onCompleteAndArchiveMatch
                    )
                }
            }

            2 -> AdminDisputeTicketsContent(
                tickets = allDisputes,
                isBusy = isBusy,
                onUpdateTicket = onUpdateDispute,
                canDelete = true,
                onDeleteTicket = onDeleteDispute
            )

            3 -> WalletApprovalQueueContent(
                allTransactions = allTransactions,
                isBusy = isBusy,
                onApproveDeposit = onApproveDeposit,
                onRejectDeposit = onRejectDeposit,
                onApproveWithdrawal = onApproveWithdrawal,
                onRejectWithdrawal = onRejectWithdrawal,
                allUsers = allUsers,
                isAdminView = true
            )

            4 -> Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = usersSubTab == 0,
                        onClick = { usersSubTab = 0 },
                        label = { Text("Users & Staff (${allUsers.size})") }
                    )
                    FilterChip(
                        selected = usersSubTab == 1,
                        onClick = { usersSubTab = 1 },
                        label = { Text("Agreements") },
                        modifier = Modifier.testTag("admin_agreements_tab")
                    )
                }
                if (usersSubTab == 0) {
                    UsersManagementTab(
                        allUsers = allUsers,
                        allUserDevices = allUserDevices,
                        staffEmails = staffEmails,
                        isBusy = isBusy,
                        onSetUserRole = onSetUserRole,
                        onToggleBan = onToggleBan,
                        onApplyManualPenalty = onApplyManualPenalty,
                        onAdjustWallet = onAdjustWallet,
                        onUpsertStaffEmail = onUpsertStaffEmail,
                        onRemoveStaffEmail = onRemoveStaffEmail
                    )
                } else {
                    AdminSignedAgreementsContent(
                        allUsers = allUsers,
                        onShowMessage = onShowMessage
                    )
                }
            }

            5 -> AdminStaffAlertsContent(
                alerts = adminAlerts,
                isBusy = isBusy,
                onMarkRead = onMarkAdminAlertRead,
                onClearAll = { onClearAdminAlerts(adminAlerts.map { it.id }) }
            )

            6 -> Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = setupSubTab == 0,
                        onClick = { setupSubTab = 0 },
                        label = { Text("Fees & QR") }
                    )
                    FilterChip(
                        selected = setupSubTab == 1,
                        onClick = { setupSubTab = 1 },
                        label = { Text(if (appConfig.updateEnabled) "Update ON" else "Update") },
                        modifier = Modifier.testTag("admin_update_tab")
                    )
                    FilterChip(
                        selected = setupSubTab == 2,
                        onClick = { setupSubTab = 2 },
                        label = { Text("Policies") }
                    )
                }
                when (setupSubTab) {
                    0 -> EconomicsConfigTab(
                        appConfig = appConfig,
                        allTransactions = allTransactions,
                        isBusy = isBusy,
                        onSaveConfig = onSaveConfig
                    )
                    1 -> AppUpdateControlTab(
                        appConfig = appConfig,
                        isBusy = isBusy,
                        onSaveConfig = onSaveConfig
                    )
                    2 -> PoliciesEditorTab(
                        appConfig = appConfig,
                        isBusy = isBusy,
                        onSaveConfig = onSaveConfig
                    )
                }
            }
        }
    }
}

@Composable
private fun FullMapAdminTab(
    tournaments: List<Tournament>,
    allUsers: List<UserProfile>,
    selectedRegistrations: List<Registration>,
    isBusy: Boolean,
    onSelectTournament: (String?) -> Unit,
    onSettleManualKills: (Tournament, Registration, Long, Long) -> Unit,
    onCompleteAndArchiveMatch: (Tournament) -> Unit
) {
    val fullMapTours = remember(tournaments) {
        tournaments.filter {
            it.parsedMode == TournamentMode.FULL_MAP &&
                it.parsedStatus != TournamentStatus.CANCELLED
        }
    }
    var selectedTourId by remember { mutableStateOf<String?>(null) }
    val activeTour = fullMapTours.firstOrNull { it.id == selectedTourId } ?: fullMapTours.firstOrNull()
    val usersById = remember(allUsers) { allUsers.associateBy { it.userId } }

    LaunchedEffect(activeTour?.id) {
        if (activeTour != null) {
            onSelectTournament(activeTour.id)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (fullMapTours.isEmpty()) {
            item {
                EmptyArenaBox(
                    icon = { Icon(Icons.Default.GridView, null, tint = SolarAmber, modifier = Modifier.size(36.dp)) },
                    title = "No Full Map rooms yet",
                    subtitle = "Create a Full Map tournament from the Staff panel to manage slots & winner rewards here."
                )
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(fullMapTours, key = { it.id }) { tour ->
                        FilterChip(
                            selected = activeTour?.id == tour.id,
                            onClick = {
                                selectedTourId = tour.id
                                onSelectTournament(tour.id)
                            },
                            label = {
                                Text("${tour.title} (${tour.joinedCount}/${tour.maxSlots}) • ₹${tour.perKillReward}/Kill")
                            }
                        )
                    }
                }
            }
            if (activeTour != null) {
                item {
                    val settledTotal = selectedRegistrations.sumOf { it.totalPayout }
                    val commAmt = (activeTour.grossCurrentPool * activeTour.commissionPercent) / 100L
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(activeTour.title, style = MaterialTheme.typography.titleMedium, color = SolarGold)
                            Text(
                                "Per Kill: ₹${activeTour.perKillReward} • Commission: ${activeTour.commissionPercent}% (₹$commAmt)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                "Total Credited So Far: ₹$settledTotal",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldWin
                            )
                            Button(
                                onClick = { onCompleteAndArchiveMatch(activeTour) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TacticalCyan,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .testTag("admin_complete_archive_${activeTour.id}")
                            ) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Complete & Archive (All Coins Distributed)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                item(key = "admin_slot_sheet_${activeTour.id}") {
                    FullMapStaffSlotSettlement(
                        tournament = activeTour,
                        registrations = selectedRegistrations,
                        playerEmailsById = usersById.mapValues { it.value.email },
                        isBusy = isBusy,
                        onSettle = { reg, kills, bonus ->
                            onSettleManualKills(activeTour, reg, kills, bonus)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EconomicsConfigTab(
    appConfig: AppConfig,
    allTransactions: List<WalletTransaction> = emptyList(),
    isBusy: Boolean,
    onSaveConfig: (AppConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var perKill by remember(appConfig) { mutableStateOf(appConfig.perKillReward.toString()) }
    var commission by remember(appConfig) { mutableStateOf(appConfig.commissionPercent.toString()) }
    var minDeposit by remember(appConfig) { mutableStateOf(appConfig.minDeposit.toString()) }
    var maxDeposit by remember(appConfig) { mutableStateOf(appConfig.effectiveMaxDeposit.toString()) }
    var minWithdraw by remember(appConfig) { mutableStateOf(appConfig.minWithdrawal.toString()) }
    var maxWithdraw by remember(appConfig) { mutableStateOf(appConfig.effectiveMaxWithdrawal.toString()) }
    var dailyWithdrawLimit by remember(appConfig) { mutableStateOf(appConfig.effectiveDailyWithdrawalLimit.toString()) }
    var referralBonus by remember(appConfig) { mutableStateOf(appConfig.referralBonus.toString()) }
    var esewaId by remember(appConfig) { mutableStateOf(appConfig.effectiveEsewaId) }
    var esewaName by remember(appConfig) { mutableStateOf(appConfig.effectiveEsewaName) }
    var esewaQrBase64 by remember(appConfig) { mutableStateOf(appConfig.esewaQrBase64) }
    var bankName by remember(appConfig) { mutableStateOf(appConfig.bankName) }
    var bankAccountName by remember(appConfig) { mutableStateOf(appConfig.bankAccountName) }
    var bankAccountNumber by remember(appConfig) { mutableStateOf(appConfig.bankAccountNumber) }
    var bankBranch by remember(appConfig) { mutableStateOf(appConfig.bankBranch) }
    var bankQrBase64 by remember(appConfig) { mutableStateOf(appConfig.bankQrBase64) }
    var qrError by remember { mutableStateOf<String?>(null) }
    var bankQrError by remember { mutableStateOf<String?>(null) }
    var supportEmail by remember(appConfig) {
        mutableStateOf(appConfig.supportEmail.ifBlank { AppConfig.DEFAULT_SUPPORT_EMAIL })
    }
    var announcement by remember(appConfig) { mutableStateOf(appConfig.announcement) }

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                encodeUriToCompactQrBase64(context, uri)
            }
            if (encoded != null) {
                esewaQrBase64 = encoded
                qrError = null
            } else {
                qrError = "Could not process QR image or file is too large. Choose a standard eSewa QR screenshot."
            }
        }
    }

    val bankQrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                encodeUriToCompactQrBase64(context, uri)
            }
            if (encoded != null) {
                bankQrBase64 = encoded
                bankQrError = null
            } else {
                bankQrError = "Could not process Bank QR image or file is too large. Choose a standard Bank/Fonepay QR screenshot."
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DailyFinanceReportCard(allTransactions = allTransactions)
        }
        item {
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderSteel)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Match Economics & eSewa Wallet", style = MaterialTheme.typography.titleMedium, color = SolarAmber)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = perKill,
                            onValueChange = { if (it.all { c -> c.isDigit() }) perKill = it },
                            label = { Text("Per Kill (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = commission,
                            onValueChange = { if (it.all { c -> c.isDigit() }) commission = it },
                            label = { Text("Commission (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = minDeposit,
                            onValueChange = { if (it.all { c -> c.isDigit() }) minDeposit = it },
                            label = { Text("Min Deposit (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxDeposit,
                            onValueChange = { if (it.all { c -> c.isDigit() }) maxDeposit = it },
                            label = { Text("Max Deposit (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_max_deposit_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = minWithdraw,
                            onValueChange = { if (it.all { c -> c.isDigit() }) minWithdraw = it },
                            label = { Text("Min Withdraw (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxWithdraw,
                            onValueChange = { if (it.all { c -> c.isDigit() }) maxWithdraw = it },
                            label = { Text("Max Withdraw (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_max_withdraw_input")
                        )
                    }
                    OutlinedTextField(
                        value = dailyWithdrawLimit,
                        onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 2) dailyWithdrawLimit = it },
                        label = { Text("Daily Withdrawals per User (Default: 2)") },
                        supportingText = { Text("Counted per day in Nepal Time (NPT) • Withdraw is eSewa only") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_daily_withdraw_limit_input")
                    )
                    OutlinedTextField(
                        value = referralBonus,
                        onValueChange = { if (it.all { c -> c.isDigit() }) referralBonus = it },
                        label = { Text("Referral Bonus per Friend (₹ Play Cash)") },
                        supportingText = { Text("Default: ₹5 Referral Bonus • Welcome Bonus: ₹${AppConfig.WELCOME_BONUS_AMOUNT}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_referral_bonus_input")
                    )
                    OutlinedTextField(
                        value = esewaId,
                        onValueChange = { esewaId = it },
                        label = { Text("Admin eSewa ID (Phone / Wallet)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = esewaName,
                        onValueChange = { esewaName = it },
                        label = { Text("eSewa Account Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    EsewaQrCard(
                        esewaId = esewaId.ifBlank { "9800000000" },
                        esewaName = esewaName.ifBlank { "Fire8 Esports" },
                        qrBase64 = esewaQrBase64
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                qrError = null
                                qrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).testTag("upload_esewa_qr_button")
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (esewaQrBase64.isBlank()) "Upload My eSewa QR" else "Change eSewa QR")
                        }
                        if (esewaQrBase64.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    esewaQrBase64 = ""
                                    qrError = null
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonFire),
                                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("clear_esewa_qr_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Clear eSewa QR")
                                Spacer(Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }

                    qrError?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = CrimsonFire)
                    }

                    HorizontalDivider(color = BorderSteel)
                    Text(
                        text = "Bank Transfer Details (Deposit Only)",
                        style = MaterialTheme.typography.titleSmall,
                        color = SolarGold
                    )
                    Text(
                        text = "Shown to users only when depositing via Bank Transfer. Withdrawals remain eSewa only.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { if (it.length <= 80) bankName = it },
                        label = { Text("Bank Name (e.g. Nabil Bank)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_bank_name_input")
                    )
                    OutlinedTextField(
                        value = bankAccountName,
                        onValueChange = { if (it.length <= 80) bankAccountName = it },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_bank_holder_input")
                    )
                    OutlinedTextField(
                        value = bankAccountNumber,
                        onValueChange = { if (it.length <= 60) bankAccountNumber = it },
                        label = { Text("Account Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_bank_account_input")
                    )
                    OutlinedTextField(
                        value = bankBranch,
                        onValueChange = { if (it.length <= 80) bankBranch = it },
                        label = { Text("Branch (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_bank_branch_input")
                    )

                    BankQrCard(
                        bankName = bankName.ifBlank { "Bank Transfer" },
                        accountName = bankAccountName.ifBlank { "Fire8 Esports" },
                        accountNumber = bankAccountNumber,
                        qrBase64 = bankQrBase64
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                bankQrError = null
                                bankQrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).testTag("upload_bank_qr_button")
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (bankQrBase64.isBlank()) "Upload Bank QR" else "Change Bank QR")
                        }
                        if (bankQrBase64.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    bankQrBase64 = ""
                                    bankQrError = null
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonFire),
                                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("clear_bank_qr_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Clear Bank QR")
                                Spacer(Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }

                    bankQrError?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = CrimsonFire)
                    }

                    OutlinedTextField(
                        value = supportEmail,
                        onValueChange = { if (it.length <= 150) supportEmail = it },
                        label = { Text("Support Gmail") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_support_email_input")
                    )

                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Arena Announcement Banner") }, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            val cleanId = esewaId.trim().ifBlank { "9800000000" }
                            val cleanName = esewaName.trim().ifBlank { "Fire8 Esports" }
                            val safeMinDep = (minDeposit.toLongOrNull() ?: 30L).coerceIn(1L, 100000L)
                            val safeMaxDep = maxOf(safeMinDep, (maxDeposit.toLongOrNull() ?: 10000L).coerceIn(1L, 500000L))
                            val safeMinWdr = (minWithdraw.toLongOrNull() ?: 200L).coerceIn(1L, 100000L)
                            val safeMaxWdr = maxOf(safeMinWdr, (maxWithdraw.toLongOrNull() ?: 10000L).coerceIn(1L, 500000L))
                            onSaveConfig(
                                appConfig.copy(
                                    perKillReward = perKill.toLongOrNull() ?: 25L,
                                    commissionPercent = (commission.toLongOrNull() ?: 20L).coerceIn(0L, 50L),
                                    minDeposit = safeMinDep,
                                    maxDeposit = safeMaxDep,
                                    minWithdrawal = safeMinWdr,
                                    maxWithdrawal = safeMaxWdr,
                                    dailyWithdrawalLimit = (dailyWithdrawLimit.toLongOrNull() ?: 2L).coerceIn(1L, 20L),
                                    referralBonus = (referralBonus.toLongOrNull() ?: AppConfig.DEFAULT_REFERRAL_BONUS_AMOUNT).coerceIn(0L, 1000L),
                                    esewaId = cleanId,
                                    esewaAccountName = cleanName,
                                    esewaQrBase64 = esewaQrBase64,
                                    bankName = bankName.trim(),
                                    bankAccountName = bankAccountName.trim(),
                                    bankAccountNumber = bankAccountNumber.trim(),
                                    bankBranch = bankBranch.trim(),
                                    bankQrBase64 = bankQrBase64,
                                    upiId = cleanId,
                                    upiDisplayName = cleanName,
                                    supportEmail = supportEmail.trim().ifBlank { AppConfig.DEFAULT_SUPPORT_EMAIL },
                                    announcement = announcement
                                )
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().testTag("save_economics_button")
                    ) {
                        Text("Save Economics, Limits & Bank", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersManagementTab(
    allUsers: List<UserProfile>,
    allUserDevices: List<com.example.data.model.UserDeviceInfo> = emptyList(),
    staffEmails: List<StaffEmailGrant>,
    isBusy: Boolean,
    onSetUserRole: (UserProfile, UserRole) -> Unit,
    onToggleBan: (UserProfile, Boolean) -> Unit,
    onApplyManualPenalty: (UserProfile, String, Long, Long, String) -> Unit,
    onAdjustWallet: (UserProfile, Long, Long) -> Unit,
    onUpsertStaffEmail: (oldEmail: String?, newEmail: String, label: String) -> Unit,
    onRemoveStaffEmail: (email: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var bannedOnlyFilter by remember { mutableStateOf(false) }
    var multiDeviceOnlyFilter by remember { mutableStateOf(false) }
    var walletEditUser by remember { mutableStateOf<UserProfile?>(null) }
    var manualPenaltyUser by remember { mutableStateOf<UserProfile?>(null) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var editingStaffGrant by remember { mutableStateOf<StaffEmailGrant?>(null) }
    val bannedCount = remember(allUsers) { allUsers.count { it.isEffectivelyBanned() } }

    val deviceByUser = remember(allUserDevices) {
        allUserDevices.associateBy { it.userId }
    }
    val usersByDeviceHash = remember(allUserDevices) {
        allUserDevices
            .filter { it.deviceHash.isNotBlank() }
            .groupBy { it.deviceHash }
            .mapValues { entry -> entry.value.map { it.userId }.distinct() }
    }
    val usersById = remember(allUsers) { allUsers.associateBy { it.userId } }
    val multiDeviceUserCount = remember(allUsers, deviceByUser, usersByDeviceHash) {
        allUsers.count { u ->
            val hash = deviceByUser[u.userId]?.deviceHash.orEmpty()
            hash.isNotBlank() && (usersByDeviceHash[hash]?.size ?: 0) > 1
        }
    }

    val mergedStaffList = remember(staffEmails, allUsers) {
        val byEmail = linkedMapOf<String, StaffEmailGrant>()
        staffEmails.forEach { grant ->
            val key = grant.email.trim().lowercase()
            if (key.isNotBlank()) byEmail[key] = grant
        }
        allUsers.filter { it.parsedRole == UserRole.STAFF && it.email.isNotBlank() }.forEach { user ->
            val key = user.email.trim().lowercase()
            if (!byEmail.containsKey(key)) {
                byEmail[key] = StaffEmailGrant(
                    id = key,
                    email = key,
                    label = user.inGameName.ifBlank { user.displayName }.ifBlank { "Staff" }
                )
            }
        }
        byEmail.values.toList()
    }

    val filtered = remember(allUsers, searchQuery, bannedOnlyFilter, multiDeviceOnlyFilter, deviceByUser, usersByDeviceHash) {
        val q = searchQuery.trim().lowercase()
        allUsers.filter { user ->
            val dev = deviceByUser[user.userId]
            val sameDeviceCount = dev?.deviceHash?.takeIf { it.isNotBlank() }?.let { usersByDeviceHash[it]?.size ?: 1 } ?: 0
            val matchesBan = !bannedOnlyFilter || user.isEffectivelyBanned()
            val matchesMulti = !multiDeviceOnlyFilter || sameDeviceCount > 1
            val matchesQuery = q.isEmpty() ||
                user.inGameName.lowercase().contains(q) ||
                user.ffUid.lowercase().contains(q) ||
                user.email.lowercase().contains(q) ||
                user.displayName.lowercase().contains(q) ||
                dev?.deviceSummary?.lowercase()?.contains(q) == true ||
                dev?.locationSummary?.lowercase()?.contains(q) == true
            matchesBan && matchesMulti && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Staff Gmail Access (${mergedStaffList.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = TacticalCyan
                            )
                            Text(
                                "Add or change any Staff member's Gmail. Signing in with a listed Gmail unlocks the Staff Panel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { showAddStaffDialog = true },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                            modifier = Modifier.testTag("add_staff_gmail_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (mergedStaffList.isEmpty()) {
                        Text(
                            "No Staff Gmails assigned yet. Tap Add or promote a user below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        mergedStaffList.forEach { grant ->
                            Surface(
                                color = CarbonSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderSteel),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            grant.label.ifBlank { "Staff Moderator" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            grant.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TacticalCyan
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        TextButton(
                                            onClick = { editingStaffGrant = grant },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("edit_staff_gmail_${grant.email}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Change Gmail", tint = SolarAmber)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Change", color = SolarAmber)
                                        }
                                        TextButton(
                                            onClick = { onRemoveStaffEmail(grant.email) },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("remove_staff_gmail_${grant.email}")
                                        ) {
                                            Text("Remove", color = CrimsonFire)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search by IGN, FF UID, or Gmail") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !bannedOnlyFilter,
                        onClick = { bannedOnlyFilter = false },
                        label = { Text("All Users (${allUsers.size})") }
                    )
                    FilterChip(
                        selected = bannedOnlyFilter && !multiDeviceOnlyFilter,
                        onClick = {
                            bannedOnlyFilter = true
                            multiDeviceOnlyFilter = false
                        },
                        label = { Text("Banned ($bannedCount)") },
                        modifier = Modifier.testTag("admin_filter_banned")
                    )
                    FilterChip(
                        selected = multiDeviceOnlyFilter,
                        onClick = {
                            multiDeviceOnlyFilter = !multiDeviceOnlyFilter
                            if (multiDeviceOnlyFilter) bannedOnlyFilter = false
                        },
                        label = { Text("Multi-ID ($multiDeviceUserCount)") },
                        modifier = Modifier.testTag("admin_filter_multi_device")
                    )
                }
            }
        }

        items(filtered, key = { it.userId }) { user ->
            val isTempBanned = user.isTemporaryBanActive()
            val isPermBanned = user.isPermanentBan
            val isBannedNow = isTempBanned || isPermBanned
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    when {
                        isPermBanned -> CrimsonFire
                        isTempBanned -> WarningYellow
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
                                text = "IGN: ${user.inGameName.ifBlank { "Not Set" }} (${user.displayName})",
                                style = MaterialTheme.typography.titleSmall,
                                color = SolarAmber
                            )
                            Text("FF UID: ${user.ffUid.ifBlank { "Not Set" }}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text("Gmail: ${user.email}", style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RoleBadge(user.parsedRole)
                            if (isPermBanned) {
                                StatusBadge("PERM BANNED (${user.banStrikes}/2)", CrimsonFire)
                            } else if (isTempBanned) {
                                val minsLeft = (user.remainingBanMillis() / 60_000L).coerceAtLeast(1L)
                                val hrs = minsLeft / 60L
                                val mins = minsLeft % 60L
                                StatusBadge("TEMP BAN ${hrs}h ${mins}m", WarningYellow)
                            } else if (user.banStrikes > 0L) {
                                StatusBadge("STRIKE ${user.banStrikes}/2", WarningYellow)
                            }
                        }
                    }

                    if (isBannedNow && user.banReason.isNotBlank()) {
                        Text(
                            text = "Ban Reason: ${user.banReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPermBanned) CrimsonFire else WarningYellow
                        )
                    }

                    Text(
                        "Play ₹${user.walletBalance} • Winning ₹${user.winningBalance} • Kills ${user.totalKills} • Matches ${user.matchesPlayed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        "Ref Code: ${user.effectiveReferralCode} • Friends: ${user.referralCount} (₹${user.referralEarnings})" +
                            (if (user.referredByCode.isNotBlank()) " • Referred By: ${user.referredByCode}" else "") +
                            (if (user.agreementAccepted) " • Signed v${user.agreementVersion.ifBlank { "1.1" }}" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalCyan
                    )

                    val devInfo = deviceByUser[user.userId]
                    if (devInfo != null) {
                        val linkedIds = devInfo.deviceHash.takeIf { it.isNotBlank() }
                            ?.let { usersByDeviceHash[it] } ?: listOf(user.userId)
                        val isMulti = linkedIds.size > 1
                        val linkedNames = linkedIds
                            .filter { it != user.userId }
                            .mapNotNull { id -> usersById[id]?.let { u -> u.inGameName.ifBlank { u.email.substringBefore("@") } } }
                        Surface(
                            color = if (isMulti) CrimsonFire.copy(alpha = 0.14f) else CarbonSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isMulti) CrimsonFire.copy(alpha = 0.65f) else BorderSteel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Device: ${devInfo.deviceSummary}" +
                                        (if (devInfo.appVersion.isNotBlank()) " (v${devInfo.appVersion})" else ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Location: ${devInfo.locationSummary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = if (isMulti) {
                                        "⚠ ${linkedIds.size} IDs on this device!" +
                                            (if (linkedNames.isNotEmpty()) " Linked: ${linkedNames.joinToString(", ")}" else "")
                                    } else {
                                        "IDs on this device: 1 (Unique)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMulti) CrimsonFire else EmeraldWin,
                                    fontWeight = if (isMulti) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Device & Location: Waiting for user's next login on latest app version",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = user.parsedRole == role,
                                onClick = { if (!isBusy && user.parsedRole != role) onSetUserRole(user, role) },
                                label = { Text(role.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { walletEditUser = user }, enabled = !isBusy) {
                            Text("Wallet", color = EmeraldWin)
                        }
                        TextButton(
                            onClick = { manualPenaltyUser = user },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("admin_manual_penalty_${user.userId}")
                        ) {
                            Text("Penalty", color = SolarAmber, fontWeight = FontWeight.Bold)
                        }
                        if (user.parsedRole == UserRole.STAFF && user.email.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    editingStaffGrant = StaffEmailGrant(
                                        id = user.email.trim().lowercase(),
                                        email = user.email.trim().lowercase(),
                                        label = user.inGameName.ifBlank { user.displayName }
                                    )
                                },
                                enabled = !isBusy
                            ) {
                                Text("Gmail", color = TacticalCyan)
                            }
                        }
                        if (user.banned) {
                            Button(
                                onClick = { onToggleBan(user, false) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldWin,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier.testTag("remove_ban_${user.userId}")
                            ) {
                                Text("Unban", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            TextButton(onClick = { onToggleBan(user, true) }, enabled = !isBusy) {
                                Text("Ban", color = CrimsonFire)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStaffDialog) {
        StaffGmailEditorDialog(
            initialEmail = "",
            initialLabel = "",
            isEditing = false,
            onDismiss = { showAddStaffDialog = false },
            onSave = { newEmail, label ->
                onUpsertStaffEmail(null, newEmail, label)
                showAddStaffDialog = false
            }
        )
    }

    editingStaffGrant?.let { grant ->
        StaffGmailEditorDialog(
            initialEmail = grant.email,
            initialLabel = grant.label,
            isEditing = true,
            onDismiss = { editingStaffGrant = null },
            onSave = { newEmail, label ->
                onUpsertStaffEmail(grant.email, newEmail, label)
                editingStaffGrant = null
            }
        )
    }

    walletEditUser?.let { target ->
        var playText by remember(target) { mutableStateOf(target.walletBalance.toString()) }
        var winText by remember(target) { mutableStateOf(target.winningBalance.toString()) }
        AlertDialog(
            onDismissRequest = { walletEditUser = null },
            title = { Text("Adjust Wallet", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${target.inGameName.ifBlank { target.email }}", style = MaterialTheme.typography.titleSmall, color = SolarAmber)
                    OutlinedTextField(
                        value = playText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) playText = it },
                        label = { Text("Play Cash (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = winText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) winText = it },
                        label = { Text("Winning Cash (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdjustWallet(target, playText.toLongOrNull() ?: 0L, winText.toLongOrNull() ?: 0L)
                        walletEditUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { walletEditUser = null }) { Text("Cancel") }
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

@Composable
private fun AppUpdateControlTab(
    appConfig: AppConfig,
    isBusy: Boolean,
    onSaveConfig: (AppConfig) -> Unit
) {
    val context = LocalContext.current
    val configKey = remember(
        appConfig.updatedAt,
        appConfig.updateEnabled,
        appConfig.latestVersionCode,
        appConfig.latestVersionName,
        appConfig.updateForceRequired,
        appConfig.updateDownloadUrl
    ) { "${appConfig.updatedAt?.seconds ?: 0L}_${appConfig.latestVersionCode}_${appConfig.updateEnabled}_${appConfig.updateDownloadUrl.hashCode()}" }

    var updateEnabled by remember(configKey) { mutableStateOf(appConfig.updateEnabled) }
    var forceRequired by remember(configKey) { mutableStateOf(appConfig.updateForceRequired) }
    var versionCodeText by remember(configKey) { mutableStateOf(appConfig.latestVersionCode.toString()) }
    var versionNameText by remember(configKey) { mutableStateOf(appConfig.latestVersionName) }
    var downloadUrl by remember(configKey) {
        mutableStateOf(appConfig.updateDownloadUrl.ifBlank { AppConfig.OFFICIAL_APK_URL })
    }
    var updateMessage by remember(configKey) { mutableStateOf(appConfig.updateMessage) }

    val installedCode = BuildConfig.VERSION_CODE.toLong()
    val installedName = BuildConfig.VERSION_NAME
    val parsedCode = (versionCodeText.toLongOrNull() ?: installedCode).coerceIn(1L, 1000000L)
    val previewConfig = remember(updateEnabled, forceRequired, parsedCode, versionNameText, downloadUrl, updateMessage) {
        appConfig.copy(
            updateEnabled = updateEnabled,
            updateForceRequired = forceRequired,
            latestVersionCode = parsedCode,
            latestVersionName = versionNameText.trim().ifBlank { installedName },
            updateDownloadUrl = downloadUrl.trim(),
            updateMessage = updateMessage.trim()
        )
    }
    val cleanUrl = previewConfig.normalizedUpdateDownloadUrl
    val urlLooksValid = cleanUrl.isEmpty() || previewConfig.hasValidUpdateUrl
    val willTriggerCurrentBuild = previewConfig.isUpdateAvailableFor(installedCode, installedName)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (updateEnabled) EmeraldWin.copy(alpha = 0.65f) else BorderSteel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "App Update Control",
                            tint = SolarAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text("Admin App Update Control", style = MaterialTheme.typography.titleMedium, color = SolarAmber)
                            Text(
                                "This Phone Build: v$installedName (Code $installedCode)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TacticalCyan
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable App Update Prompt", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Shows update screen immediately when old users open Fire8.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = updateEnabled,
                            onCheckedChange = { enabled ->
                                updateEnabled = enabled
                                if (enabled && !forceRequired) {
                                    forceRequired = true
                                }
                            },
                            modifier = Modifier.testTag("admin_update_enabled_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Compulsory Update (Always On)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Every newer published build forces users to update BEFORE login or entering the app. Only Admin can dismiss.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = forceRequired,
                            onCheckedChange = { forceRequired = it },
                            modifier = Modifier.testTag("admin_update_force_switch")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = versionCodeText,
                            onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 6) versionCodeText = it },
                            label = { Text("Latest Version Code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_update_version_code_input")
                        )
                        OutlinedTextField(
                            value = versionNameText,
                            onValueChange = { if (it.length <= 40) versionNameText = it },
                            label = { Text("Version Name") },
                            placeholder = { Text("e.g. 1.2") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_update_version_name_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val nextCode = maxOf(installedCode, parsedCode) + 1L
                                versionCodeText = nextCode.toString()
                                val parts = versionNameText.trim().removePrefix("v").removePrefix("V").split(".")
                                val major = parts.getOrNull(0)?.toIntOrNull() ?: 1
                                val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                versionNameText = "$major.${minor + 1}"
                                updateEnabled = true
                                forceRequired = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TacticalCyan.copy(alpha = 0.2f),
                                contentColor = TacticalCyan
                            ),
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Next Build (+1)", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { downloadUrl = AppConfig.OFFICIAL_APK_URL },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldWin.copy(alpha = 0.18f),
                                contentColor = EmeraldWin
                            ),
                            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Official APK Link", fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedTextField(
                        value = downloadUrl,
                        onValueChange = { if (it.length <= 500) downloadUrl = it },
                        label = { Text("Latest APK Download Link (https://...)") },
                        placeholder = { Text(AppConfig.OFFICIAL_APK_URL) },
                        singleLine = true,
                        isError = !urlLooksValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_url_input")
                    )
                    if (!urlLooksValid) {
                        Text(
                            "Enter a valid link (e.g. https://github.com/.../Fire8.apk)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonFire
                        )
                    }

                    OutlinedTextField(
                        value = updateMessage,
                        onValueChange = { if (it.length <= 500) updateMessage = it },
                        label = { Text("Update Message / What's New") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_message_input")
                    )

                    val statusColor = when {
                        !updateEnabled -> TextSecondary
                        !willTriggerCurrentBuild -> SolarAmber
                        forceRequired -> EmeraldWin
                        else -> TacticalCyan
                    }
                    val statusText = when {
                        !updateEnabled -> "Update prompt is OFF. Turn ON Enable App Update Prompt to notify older devices."
                        cleanUrl.isBlank() || !urlLooksValid -> "Paste a valid APK download link before publishing."
                        !willTriggerCurrentBuild -> "Heads up: Latest Code ($parsedCode) / Version (${versionNameText.trim()}) is NOT newer than this phone (v$installedName / Code $installedCode). Users on Code $installedCode or newer won't be blocked — tap Next Build (+1) if you want to block them too."
                        else -> "LIVE COMPULSORY UPDATE: Every device below v${versionNameText.trim()} (Code $parsedCode) is blocked before login & on open until they download and update first."
                    }

                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Button(
                        onClick = {
                            val newLinkPasted = cleanUrl.isNotBlank() && cleanUrl != appConfig.normalizedUpdateDownloadUrl
                            val finalVersionCode = if (updateEnabled && newLinkPasted && parsedCode <= installedCode) {
                                installedCode + 1L
                            } else {
                                parsedCode
                            }
                            val finalVersionName = if (finalVersionCode != parsedCode) {
                                val parts = versionNameText.trim().removePrefix("v").removePrefix("V").split(".")
                                val major = parts.getOrNull(0)?.toIntOrNull() ?: 1
                                val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                "$major.${minor + 1}"
                            } else {
                                previewConfig.latestVersionName
                            }
                            val published = previewConfig.copy(
                                latestVersionCode = finalVersionCode,
                                latestVersionName = finalVersionName,
                                updateDownloadUrl = cleanUrl
                            )
                            versionCodeText = finalVersionCode.toString()
                            versionNameText = finalVersionName
                            onSaveConfig(published)
                            if (published.updateEnabled && published.hasValidUpdateUrl) {
                                RoomNotificationHelper.ensureChannel(context)
                                val publishKey = "${finalVersionCode}_${finalVersionName}_${cleanUrl.hashCode()}_${System.currentTimeMillis() / 1000L}"
                                RoomNotificationHelper.markUpdateAlerted(context, publishKey)
                                RoomNotificationHelper.showAppUpdateNotification(
                                    context = context,
                                    versionName = finalVersionName,
                                    versionCode = finalVersionCode,
                                    message = published.updateMessage,
                                    downloadUrl = cleanUrl,
                                    isMandatory = published.updateForceRequired
                                )
                            }
                        },
                        enabled = !isBusy && urlLooksValid && (!updateEnabled || cleanUrl.isNotBlank()),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarAmber,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_app_update_button")
                    ) {
                        Text("Publish Update & Notify All", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PoliciesEditorTab(
    appConfig: AppConfig,
    isBusy: Boolean,
    onSaveConfig: (AppConfig) -> Unit
) {
    var fairPlay by remember(appConfig) { mutableStateOf(appConfig.fairPlayPolicy) }
    var roomRules by remember(appConfig) { mutableStateOf(appConfig.roomRulesPolicy) }
    var commission by remember(appConfig) { mutableStateOf(appConfig.commissionPolicy) }
    var wallet by remember(appConfig) { mutableStateOf(appConfig.walletPolicy) }
    var refund by remember(appConfig) { mutableStateOf(appConfig.refundPolicy) }
    var privacy by remember(appConfig) { mutableStateOf(appConfig.privacyPolicy) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Edit all platform policies displayed to players in Profile & Policies.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        item {
            OutlinedTextField(value = fairPlay, onValueChange = { fairPlay = it }, label = { Text("1. Fair Play & Anti-Hack Policy") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = roomRules, onValueChange = { roomRules = it }, label = { Text("2. Custom Room & Match Rules") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = commission, onValueChange = { commission = it }, label = { Text("3. Kill Reward & 20% Commission Policy") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = wallet, onValueChange = { wallet = it }, label = { Text("4. Deposit & Withdrawal Policy") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = refund, onValueChange = { refund = it }, label = { Text("5. Refund & Cancellation Policy") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = privacy, onValueChange = { privacy = it }, label = { Text("6. Privacy Policy & Account Terms") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(
                onClick = {
                    onSaveConfig(
                        appConfig.copy(
                            fairPlayPolicy = fairPlay,
                            roomRulesPolicy = roomRules,
                            commissionPolicy = commission,
                            walletPolicy = wallet,
                            refundPolicy = refund,
                            privacyPolicy = privacy
                        )
                    )
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire, contentColor = TextPrimary),
                modifier = Modifier.fillMaxWidth().testTag("save_policies_button")
            ) {
                Text("Publish All Policies", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StaffGmailEditorDialog(
    initialEmail: String,
    initialLabel: String,
    isEditing: Boolean,
    onDismiss: () -> Unit,
    onSave: (newEmail: String, label: String) -> Unit
) {
    var emailText by remember(initialEmail) { mutableStateOf(initialEmail) }
    var labelText by remember(initialLabel) { mutableStateOf(initialLabel) }
    val cleanEmail = emailText.trim().lowercase()
    val isValid = cleanEmail.matches(Regex("^[^/\\s@]+@[^/\\s@]+\\.[^/\\s@]+$"))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "Change Staff Gmail" else "Add Staff Gmail",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isEditing) {
                        "Changing this Gmail revokes Staff Panel access from $initialEmail and grants it to the new Gmail."
                    } else {
                        "Enter the Google Gmail address that should open the Staff Panel on sign-in."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = emailText,
                    onValueChange = { if (it.length <= 150) emailText = it },
                    label = { Text("Staff Gmail Address") },
                    placeholder = { Text("staff@gmail.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_gmail_input")
                )
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { if (it.length <= 60) labelText = it },
                    label = { Text("Staff Name / Label (Optional)") },
                    placeholder = { Text("e.g. Room Host 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_label_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(cleanEmail, labelText) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                modifier = Modifier.testTag("save_staff_gmail_button")
            ) {
                Text(if (isEditing) "Update Gmail" else "Grant Staff", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
