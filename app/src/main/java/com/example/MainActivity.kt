package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.TournamentMode
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.ArenaRepository
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.ArenaHomeScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.ProfileAndPoliciesScreen
import com.example.ui.screens.StaffPanelScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.LigaArenaTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.ArenaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class ArenaTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    ARENA("arena", "Arena", Icons.Default.SportsEsports),
    MATCHES("matches", "Matches", Icons.Default.EmojiEvents),
    WALLET("wallet", "Wallet", Icons.Default.AccountBalanceWallet),
    STAFF("staff", "Staff", Icons.Default.ManageAccounts),
    ADMIN("admin", "Admin", Icons.Default.AdminPanelSettings),
    PROFILE("profile", "Profile", Icons.Default.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LigaArenaTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        val email = user.email?.trim()?.takeIf { it.isNotBlank() }
            ?: user.providerData
                .firstNotNullOfOrNull { it.email?.trim()?.takeIf { e -> e.isNotBlank() } }
                .orEmpty()
        key(uid) {
            ArenaShell(currentUserId = uid, currentUserEmail = email)
        }
    }
}

@Composable
private fun ArenaShell(
    currentUserId: String,
    currentUserEmail: String
) {
    val vm: ArenaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ArenaViewModel(ArenaRepository(db), currentUserId, currentUserEmail)
            }
        }
    )

    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val appConfig by vm.appConfig.collectAsStateWithLifecycle()
    val tournamentsState by vm.tournaments.collectAsStateWithLifecycle()
    val completedMatchesState by vm.completedMatches.collectAsStateWithLifecycle()
    val myRegistrationsState by vm.myRegistrations.collectAsStateWithLifecycle()
    val userTransactionsState by vm.userTransactions.collectAsStateWithLifecycle()
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val staffEmails by vm.staffEmails.collectAsStateWithLifecycle()
    val allTransactions by vm.allTransactions.collectAsStateWithLifecycle()
    val selectedRegistrations by vm.selectedRegistrations.collectAsStateWithLifecycle()
    val selectedRoomCredentials by vm.selectedRoomCredentials.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showToast: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }
    LaunchedEffect(Unit) {
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isBootstrapAdminEmail = currentUserEmail.trim()
        .equals(ArenaRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    val role = if (isBootstrapAdminEmail) {
        UserRole.ADMIN
    } else {
        profile?.parsedRole ?: UserRole.USER
    }
    val visibleTabs = remember(role) {
        buildList {
            add(ArenaTab.ARENA)
            add(ArenaTab.MATCHES)
            add(ArenaTab.WALLET)
            if (role == UserRole.STAFF || role == UserRole.ADMIN) {
                add(ArenaTab.STAFF)
            }
            if (role == UserRole.ADMIN) {
                add(ArenaTab.ADMIN)
            }
            add(ArenaTab.PROFILE)
        }
    }

    var currentTabName by rememberSaveable { mutableStateOf(ArenaTab.ARENA.name) }
    val currentTab = remember(currentTabName, visibleTabs) {
        visibleTabs.firstOrNull { it.name == currentTabName } ?: ArenaTab.ARENA
    }

    if (currentTab != ArenaTab.ARENA) {
        BackHandler { currentTabName = ArenaTab.ARENA.name }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            val accent = if (tab == ArenaTab.ADMIN) CrimsonFire else SolarAmber
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTabName = tab.name },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = accent,
                                    selectedTextColor = accent,
                                    indicatorColor = accent.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = CarbonSurface) {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            val accent = if (tab == ArenaTab.ADMIN) CrimsonFire else SolarAmber
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTabName = tab.name },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = accent,
                                    selectedTextColor = accent,
                                    indicatorColor = accent.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        ArenaTab.ARENA -> ArenaHomeScreen(
                            profile = profile,
                            appConfig = appConfig,
                            tournamentsState = tournamentsState,
                            myRegistrationsState = myRegistrationsState,
                            selectedRegistrations = selectedRegistrations,
                            selectedRoomCredentials = selectedRoomCredentials,
                            isBusy = isBusy,
                            onSelectTournament = vm::selectTournament,
                            onJoinTournament = vm::joinTournament,
                            onCreateUserClashSquad = { title, mapName, teamType, entryFee, winPrize, maxSlots,
                                                       schedule, rules, csRounds, csCoin, csLimitedAmmo, csSkill, csAttr,
                                                       csFall, csAirdrop, csAllGuns, csGuns ->
                                vm.createTournament(
                                    title = title,
                                    mode = TournamentMode.CLASH_SQUAD,
                                    mapName = mapName,
                                    teamType = teamType,
                                    entryFee = entryFee,
                                    perKillReward = 0L,
                                    commissionPercent = 20L,
                                    winningPrize = winPrize,
                                    maxSlots = maxSlots,
                                    scheduledTimeText = schedule,
                                    rulesSummary = rules,
                                    createdByName = profile?.inGameName?.ifBlank { profile.displayName } ?: "Player",
                                    creatorRole = "user",
                                    csRounds = csRounds,
                                    csDefaultCoin = csCoin,
                                    csLimitedAmmo = csLimitedAmmo,
                                    csCharacterSkill = csSkill,
                                    csGunAttributes = csAttr,
                                    csFallDamage = csFall,
                                    csAirdrop = csAirdrop,
                                    csAllGuns = csAllGuns,
                                    csAllowedGuns = csGuns
                                )
                            },
                            onPublishRoomCredentials = vm::publishRoomCredentials,
                            onUpdateUserClashSquadSettings = vm::updateUserClashSquadSettings,
                            onCancelUserClashSquadMistake = vm::cancelUserClashSquadMistake,
                            onSubmitWinningScreenshot = vm::submitMatchWinProof,
                            onSubmitMatchLoss = { tourId -> vm.submitMatchLoss(tourId) },
                            onSaveIdentity = vm::updateIdentity,
                            onNavigateToWallet = { currentTabName = ArenaTab.WALLET.name },
                            onShowMessage = showToast
                        )
                        ArenaTab.MATCHES -> MyMatchesScreen(
                            profile = profile,
                            registrationsState = myRegistrationsState,
                            tournamentsState = tournamentsState,
                            selectedRoomCredentials = selectedRoomCredentials,
                            isBusy = isBusy,
                            onSelectTournament = vm::selectTournament,
                            onSubmitWinningScreenshot = vm::submitMatchWinProof,
                            onSubmitMatchLoss = { tourId -> vm.submitMatchLoss(tourId) },
                            onShowMessage = showToast,
                            completedMatchesState = completedMatchesState,
                            onPublishRoomCredentials = vm::publishRoomCredentials
                        )
                        ArenaTab.WALLET -> WalletScreen(
                            profile = profile,
                            appConfig = appConfig,
                            transactionsState = userTransactionsState,
                            isBusy = isBusy,
                            onDeposit = { amount, txnRef, senderEsewaId, senderName ->
                                if (profile != null) {
                                    vm.submitDeposit(
                                        profile = profile,
                                        amount = amount,
                                        txnRef = txnRef,
                                        senderEsewaId = senderEsewaId,
                                        senderName = senderName,
                                        minDeposit = appConfig.minDeposit
                                    )
                                } else {
                                    vm.retryEnsureProfile()
                                    showToast("Syncing your profile, please try Deposit again.")
                                }
                            },
                            onWithdraw = { amount, esewaId, esewaName ->
                                if (profile != null) {
                                    vm.submitWithdrawal(
                                        profile = profile,
                                        amount = amount,
                                        esewaId = esewaId,
                                        esewaName = esewaName,
                                        minWithdrawal = appConfig.minWithdrawal
                                    )
                                } else {
                                    vm.retryEnsureProfile()
                                    showToast("Syncing your profile, please try Withdraw again.")
                                }
                            },
                            onShowMessage = showToast,
                            profileError = (profileState as? UiState.Error)?.message,
                            onRetryProfile = vm::retryEnsureProfile
                        )
                        ArenaTab.STAFF -> StaffPanelScreen(
                            appConfig = appConfig,
                            tournamentsState = tournamentsState,
                            allUsers = allUsers,
                            allTransactions = allTransactions,
                            selectedRegistrations = selectedRegistrations,
                            selectedRoomCredentials = selectedRoomCredentials,
                            isBusy = isBusy,
                            onSelectTournament = vm::selectTournament,
                            onCreateTournament = { title, mode, mapName, teamType, entryFee, perKill, comm, winPrize, maxSlots,
                                                   schedule, rules, csRounds, csCoin, csLimitedAmmo, csSkill, csAttr, csFall,
                                                   csAirdrop, csAllGuns, csGuns ->
                                vm.createTournament(
                                    title = title,
                                    mode = mode,
                                    mapName = mapName,
                                    teamType = teamType,
                                    entryFee = entryFee,
                                    perKillReward = perKill,
                                    commissionPercent = comm,
                                    winningPrize = winPrize,
                                    maxSlots = maxSlots,
                                    scheduledTimeText = schedule,
                                    rulesSummary = rules,
                                    createdByName = "",
                                    creatorRole = if (role == UserRole.ADMIN) "admin" else (profile?.role ?: "staff"),
                                    csRounds = csRounds,
                                    csDefaultCoin = csCoin,
                                    csLimitedAmmo = csLimitedAmmo,
                                    csCharacterSkill = csSkill,
                                    csGunAttributes = csAttr,
                                    csFallDamage = csFall,
                                    csAirdrop = csAirdrop,
                                    csAllGuns = csAllGuns,
                                    csAllowedGuns = csGuns
                                )
                            },
                            onPublishRoom = vm::publishRoomCredentials,
                            onUpdateStatus = vm::updateTournamentStatus,
                            onUpdateTournament = vm::updateTournamentByStaff,
                            onCancelAndRefund = vm::cancelAndRefundTournament,
                            onDeleteCancelledTournament = vm::deleteCancelledTournament,
                            onDeleteTournament = vm::deleteTournamentByStaff,
                            onSettleManualKills = vm::settleManualKills,
                            onCreditFullWinnerPrize = vm::creditFullWinnerPrize,
                            onPenalizeFakeScreenshot = vm::penalizeFakeScreenshot,
                            onApproveDeposit = vm::approveDeposit,
                            onRejectDeposit = vm::rejectDeposit,
                            onApproveWithdrawal = vm::approveWithdrawal,
                            onRejectWithdrawal = vm::rejectWithdrawal,
                            onToggleBan = vm::toggleUserBan,
                            completedMatchesState = completedMatchesState,
                            onCompleteAndArchiveMatch = vm::completeAndArchiveMatch
                        )
                        ArenaTab.ADMIN -> AdminPanelScreen(
                            appConfig = appConfig,
                            tournamentsState = tournamentsState,
                            allUsers = allUsers,
                            staffEmails = staffEmails,
                            selectedRegistrations = selectedRegistrations,
                            isBusy = isBusy,
                            onSelectTournament = vm::selectTournament,
                            onSaveConfig = vm::updateAppConfig,
                            onSetUserRole = vm::setUserRole,
                            onToggleBan = vm::toggleUserBan,
                            onAdjustWallet = vm::adjustUserWallet,
                            onUpsertStaffEmail = vm::upsertStaffEmail,
                            onRemoveStaffEmail = vm::removeStaffEmail,
                            onCreditFullWinnerPrize = vm::creditFullWinnerPrize,
                            onPenalizeFakeScreenshot = vm::penalizeFakeScreenshot,
                            allTransactions = allTransactions,
                            onApproveDeposit = vm::approveDeposit,
                            onRejectDeposit = vm::rejectDeposit,
                            onApproveWithdrawal = vm::approveWithdrawal,
                            onRejectWithdrawal = vm::rejectWithdrawal
                        )
                        ArenaTab.PROFILE -> ProfileAndPoliciesScreen(
                            profile = profile,
                            appConfig = appConfig,
                            onSaveIdentity = vm::updateIdentity
                        )
                    }
                }
            }
        }
    }
}
