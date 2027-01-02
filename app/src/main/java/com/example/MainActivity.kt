package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AppConfig
import com.example.data.model.Registration
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.ArenaExtraRepository
import com.example.data.repository.ArenaRepository
import com.example.util.ApkDownloadHelper
import com.example.util.ApkDownloadState
import com.example.util.ApkInstallResult
import com.example.util.LoginAgreementStore
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.BannerTarget
import com.example.ui.components.CopyableCredentialRow
import com.example.ui.components.InAppNotificationBus
import com.example.ui.components.InAppNotificationOverlay
import com.example.ui.components.MandatoryUpdateGateScreen
import com.example.ui.components.OneTimeSystemPermissionRequester
import com.example.ui.components.UpdateAlertBanner
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.ArenaHomeScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.ProfileAndPoliciesScreen
import com.example.ui.screens.StaffPanelScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.LigaArenaTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ArenaViewModel
import com.example.util.AlertSyncForegroundService
import com.example.util.BackgroundAlertJobService
import com.example.util.BackgroundAlertMonitor
import com.example.util.BackgroundMusicPlayer
import com.example.util.configureAppCheck
import com.example.util.MatchReminderHelper
import com.example.util.RoomNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import android.widget.Toast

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
    private val pendingOpenTournamentId = mutableStateOf<String?>(null)
    private val pendingOpenAdminAlertsSignal = mutableIntStateOf(0)
    private val pendingStartInAppUpdateSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        BackgroundAlertMonitor.start(applicationContext)
        pendingOpenTournamentId.value = intent?.getStringExtra("open_tournament_id")
        if (intent?.getBooleanExtra("open_admin_alerts", false) == true) {
            pendingOpenAdminAlertsSignal.intValue += 1
        }
        if (intent?.getBooleanExtra("start_in_app_update", false) == true) {
            pendingStartInAppUpdateSignal.intValue += 1
        }
        setContent {
            LigaArenaTheme {
                val activeBanner by InAppNotificationBus.activeBanner.collectAsStateWithLifecycle()
                Box(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(
                        pendingOpenTournamentId = pendingOpenTournamentId.value,
                        onPendingTournamentConsumed = { pendingOpenTournamentId.value = null },
                        pendingOpenAdminAlertsSignal = pendingOpenAdminAlertsSignal.intValue,
                        pendingStartInAppUpdateSignal = pendingStartInAppUpdateSignal.intValue,
                        onPendingInAppUpdateConsumed = { pendingStartInAppUpdateSignal.intValue = 0 }
                    )
                    InAppNotificationOverlay(
                        alert = activeBanner,
                        onOpen = { alert ->
                            InAppNotificationBus.dismiss(alert.id)
                            when (alert.target) {
                                BannerTarget.OPEN_TOURNAMENT -> {
                                    alert.tournamentId?.takeIf { it.isNotBlank() }?.let { id ->
                                        pendingOpenTournamentId.value = id
                                    }
                                }
                                BannerTarget.OPEN_ADMIN_ALERTS -> {
                                    pendingOpenAdminAlertsSignal.intValue += 1
                                }
                                BannerTarget.OPEN_UPDATE -> {
                                    pendingStartInAppUpdateSignal.intValue += 1
                                }
                                BannerTarget.OPEN_APP -> Unit
                            }
                        },
                        onDismiss = { InAppNotificationBus.dismiss() },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")) {
            configureAppCheck(this, intent)
        }
        intent.getStringExtra("open_tournament_id")?.let { id ->
            pendingOpenTournamentId.value = id
        }
        if (intent.getBooleanExtra("open_admin_alerts", false)) {
            pendingOpenAdminAlertsSignal.intValue += 1
        }
        if (intent.getBooleanExtra("start_in_app_update", false)) {
            pendingStartInAppUpdateSignal.intValue += 1
        }
    }

    override fun onResume() {
        super.onResume()
        BackgroundMusicPlayer.onHostResume(applicationContext)
    }

    override fun onPause() {
        super.onPause()
        BackgroundMusicPlayer.onHostPause()
    }

    override fun onDestroy() {
        if (isFinishing) {
            BackgroundMusicPlayer.onHostDestroy()
        }
        super.onDestroy()
    }
}

@Composable
fun AppNavigation(
    auth: FirebaseAuth = Firebase.auth,
    pendingOpenTournamentId: String? = null,
    onPendingTournamentConsumed: () -> Unit = {},
    pendingOpenAdminAlertsSignal: Int = 0,
    pendingStartInAppUpdateSignal: Int = 0,
    onPendingInAppUpdateConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var preLoginConfig by remember { mutableStateOf(AppConfig()) }
    var preLoginChecking by remember { mutableStateOf(false) }
    var preLoginRefreshTick by remember { mutableIntStateOf(0) }
    val downloadState by ApkDownloadHelper.downloadState.collectAsStateWithLifecycle()
    var lastAutoOpenedDownloadId by remember { mutableStateOf<Long?>(null) }

    val openDownloadedInstaller: () -> Unit = {
        when (ApkDownloadHelper.installDownloadedUpdate(context)) {
            ApkInstallResult.LAUNCHED_INSTALLER -> {
                Toast.makeText(
                    context,
                    "Opening Fire8 update installer...",
                    Toast.LENGTH_SHORT
                ).show()
            }
            ApkInstallResult.NEEDS_UNKNOWN_SOURCE_PERMISSION -> {
                Toast.makeText(
                    context,
                    "Turn on 'Allow from this source' for Fire8, then press Back to install automatically.",
                    Toast.LENGTH_LONG
                ).show()
            }
            ApkInstallResult.OPENED_DOWNLOADS_FALLBACK -> {
                Toast.makeText(
                    context,
                    "Tap the Fire8 APK in Downloads to install the update.",
                    Toast.LENGTH_LONG
                ).show()
            }
            ApkInstallResult.INVALID_OR_CORRUPT_APK -> {
                Toast.makeText(
                    context,
                    "Downloaded APK looks incomplete. Please tap Update Now to re-download.",
                    Toast.LENGTH_LONG
                ).show()
            }
            ApkInstallResult.FAILED -> {
                Toast.makeText(
                    context,
                    "Could not open installer. Open your Downloads folder and tap Fire8 APK.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        ApkDownloadHelper.restoreLastCompletedIfAvailable(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                ApkDownloadHelper.isPendingInstallAfterPermission(context) &&
                ApkDownloadHelper.canInstallPackages(context)
            ) {
                openDownloadedInstaller()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(downloadState) {
        val completed = downloadState as? ApkDownloadState.Completed ?: return@LaunchedEffect
        if (lastAutoOpenedDownloadId != completed.downloadId) {
            lastAutoOpenedDownloadId = completed.downloadId
            Toast.makeText(
                context,
                "Fire8 v${completed.versionName} downloaded! Opening installer...",
                Toast.LENGTH_LONG
            ).show()
            openDownloadedInstaller()
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        val db = remember(context) {
            runCatching {
                FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            }.getOrNull()
        }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    preLoginRefreshTick += 1
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        LaunchedEffect(db) {
            val firestore = db ?: return@LaunchedEffect
            firestore.collection("app_config").document("settings")
                .snapshots()
                .catch { /* keep default non-blocking config if offline */ }
                .collect { snap ->
                    snap.toObject(AppConfig::class.java)?.let { cfg ->
                        preLoginConfig = cfg
                    }
                }
        }

        LaunchedEffect(db, preLoginRefreshTick) {
            val firestore = db ?: return@LaunchedEffect
            preLoginChecking = true
            try {
                val snap = runCatching {
                    firestore.collection("app_config").document("settings").get(Source.SERVER).await()
                }.getOrNull()
                snap?.toObject(AppConfig::class.java)?.let { cfg ->
                    preLoginConfig = cfg
                }
            } finally {
                preLoginChecking = false
            }
        }

        val preLoginUpdateAvailable = preLoginConfig.isUpdateAvailableFor(
            installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
            installedVersionName = BuildConfig.VERSION_NAME
        )

        LaunchedEffect(pendingStartInAppUpdateSignal, preLoginUpdateAvailable) {
            if (pendingStartInAppUpdateSignal > 0 && preLoginUpdateAvailable) {
                onPendingInAppUpdateConsumed()
                val targetUrl = preLoginConfig.normalizedUpdateDownloadUrl.ifBlank { AppConfig.OFFICIAL_APK_URL }
                ApkDownloadHelper.startInAppDownload(
                    context = context,
                    rawUrl = targetUrl,
                    versionName = preLoginConfig.latestVersionName
                )
            }
        }

        LaunchedEffect(
            preLoginUpdateAvailable,
            preLoginConfig.latestVersionCode,
            preLoginConfig.latestVersionName,
            preLoginConfig.normalizedUpdateDownloadUrl,
            preLoginConfig.updatedAt
        ) {
            if (!preLoginUpdateAvailable) return@LaunchedEffect
            RoomNotificationHelper.ensureChannel(context)
            val versionKey = preLoginConfig.notificationVersionKey
            if (RoomNotificationHelper.getAlertedUpdateVersionKey(context) != versionKey) {
                RoomNotificationHelper.markUpdateAlerted(context, versionKey)
                RoomNotificationHelper.showAppUpdateNotification(
                    context = context,
                    versionName = preLoginConfig.latestVersionName,
                    versionCode = preLoginConfig.latestVersionCode,
                    message = preLoginConfig.updateMessage,
                    downloadUrl = preLoginConfig.normalizedUpdateDownloadUrl,
                    isMandatory = true
                )
            }
        }

        if (preLoginUpdateAvailable) {
            MandatoryUpdateGateScreen(
                appConfig = preLoginConfig,
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
                isChecking = preLoginChecking,
                onUpdateNow = { rawUrl ->
                    val enqueued = ApkDownloadHelper.startInAppDownload(
                        context = context,
                        rawUrl = rawUrl,
                        versionName = preLoginConfig.latestVersionName
                    )
                    val msg = if (enqueued) {
                        "Downloading Fire8 v${preLoginConfig.latestVersionName} inside the app..."
                    } else {
                        "Opening external update link..."
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                },
                onCheckAgain = {
                    val firestore = db ?: return@MandatoryUpdateGateScreen
                    scope.launch {
                        preLoginChecking = true
                        try {
                            val snap = runCatching {
                                firestore.collection("app_config").document("settings").get(Source.SERVER).await()
                            }.getOrNull()
                            snap?.toObject(AppConfig::class.java)?.let { cfg ->
                                preLoginConfig = cfg
                            }
                        } finally {
                            preLoginChecking = false
                        }
                    }
                },
                downloadState = downloadState,
                onOpenInstaller = openDownloadedInstaller
            )
        } else {
            OneTimeSystemPermissionRequester(enabled = !preLoginChecking)
            AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
        }
    } else {
        OneTimeSystemPermissionRequester(enabled = true)
        val uid = user.uid
        val email = user.email?.trim()?.takeIf { it.isNotBlank() }
            ?: user.providerData
                .firstNotNullOfOrNull { it.email?.trim()?.takeIf { e -> e.isNotBlank() } }
                .orEmpty()
        key(uid) {
            ArenaShell(
                currentUserId = uid,
                currentUserEmail = email,
                pendingOpenTournamentId = pendingOpenTournamentId,
                onPendingTournamentConsumed = onPendingTournamentConsumed,
                pendingOpenAdminAlertsSignal = pendingOpenAdminAlertsSignal,
                downloadState = downloadState,
                onOpenInstaller = openDownloadedInstaller,
                pendingStartInAppUpdateSignal = pendingStartInAppUpdateSignal,
                onPendingInAppUpdateConsumed = onPendingInAppUpdateConsumed
            )
        }
    }
}

@Composable
private fun ArenaShell(
    currentUserId: String,
    currentUserEmail: String,
    pendingOpenTournamentId: String? = null,
    onPendingTournamentConsumed: () -> Unit = {},
    pendingOpenAdminAlertsSignal: Int = 0,
    downloadState: ApkDownloadState = ApkDownloadState.Idle,
    onOpenInstaller: () -> Unit = {},
    pendingStartInAppUpdateSignal: Int = 0,
    onPendingInAppUpdateConsumed: () -> Unit = {}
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
                ArenaViewModel(ArenaRepository(db), currentUserId, currentUserEmail, ArenaExtraRepository(db))
            }
        }
    )

    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val appConfig by vm.appConfig.collectAsStateWithLifecycle()
    val isCheckingUpdate by vm.isCheckingUpdate.collectAsStateWithLifecycle()
    val tournamentsState by vm.tournaments.collectAsStateWithLifecycle()
    val completedMatchesState by vm.completedMatches.collectAsStateWithLifecycle()
    val myRegistrationsState by vm.myRegistrations.collectAsStateWithLifecycle()
    val userTransactionsState by vm.userTransactions.collectAsStateWithLifecycle()
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val staffEmails by vm.staffEmails.collectAsStateWithLifecycle()
    val adminAlerts by vm.adminAlerts.collectAsStateWithLifecycle()
    val allTransactions by vm.allTransactions.collectAsStateWithLifecycle()
    val myReferrals by vm.myReferrals.collectAsStateWithLifecycle()
    val myDisputes by vm.myDisputes.collectAsStateWithLifecycle()
    val allDisputes by vm.allDisputes.collectAsStateWithLifecycle()
    val aiEmployees by vm.aiEmployees.collectAsStateWithLifecycle()
    val aiCeoPayroll by vm.aiCeoPayroll.collectAsStateWithLifecycle()
    val allUserDevices by vm.allUserDevices.collectAsStateWithLifecycle()
    val selectedRegistrations by vm.selectedRegistrations.collectAsStateWithLifecycle()
    val selectedRoomCredentials by vm.selectedRoomCredentials.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showToast: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }
    var currentTabName by rememberSaveable { mutableStateOf(ArenaTab.ARENA.name) }
    var autoOpenTournamentId by rememberSaveable { mutableStateOf<String?>(null) }
    var roomReadyAlert by remember { mutableStateOf<Pair<Tournament, Registration>?>(null) }
    var dismissedUpdateVersionCode by remember { mutableStateOf<Long?>(null) }
    val alertedRoomIds = remember(currentUserId) {
        RoomNotificationHelper.getAlertedTournamentIds(context).toMutableSet()
    }
    LaunchedEffect(Unit) {
        vm.refreshAppConfig()
        vm.recordMyDeviceInfo(context)
        RoomNotificationHelper.ensureChannel(context)
        BackgroundAlertMonitor.start(context)
        BackgroundAlertJobService.schedulePeriodic(context)
        AlertSyncForegroundService.start(context)
    }

    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshAppConfig()
                AlertSyncForegroundService.start(context)
            } else if (event == Lifecycle.Event.ON_STOP) {
                AlertSyncForegroundService.start(context)
                BackgroundAlertJobService.scheduleQuickCheck(context, 10_000L)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(profile?.userId) {
        val loadedProfile = profile ?: return@LaunchedEffect
        val pending = LoginAgreementStore.getPendingSync(context)
        if (pending != null) {
            vm.syncAgreementAcceptance(
                version = pending.version,
                signatureType = pending.signatureType,
                signatureName = pending.signatureName,
                signatureData = pending.signatureData,
                onSynced = { LoginAgreementStore.markSynced(context) }
            )
        } else if (!loadedProfile.agreementAccepted) {
            val saved = LoginAgreementStore.getSavedAcceptance(context)
            if (saved != null) {
                vm.syncAgreementAcceptance(
                    version = saved.version,
                    signatureType = saved.signatureType,
                    signatureName = saved.signatureName,
                    signatureData = saved.signatureData,
                    onSynced = { LoginAgreementStore.markSynced(context) }
                )
            }
        }
        if (loadedProfile.referralCode.isBlank()) {
            vm.ensureMyReferralCode(loadedProfile)
        }
    }

    LaunchedEffect(Unit) {
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        vm.joinedSlotEvents.collect { event ->
            if (event.isFullMap) {
                currentTabName = ArenaTab.ARENA.name
                autoOpenTournamentId = event.tournamentId
            }
        }
    }

    LaunchedEffect(pendingOpenTournamentId) {
        val targetId = pendingOpenTournamentId ?: return@LaunchedEffect
        currentTabName = ArenaTab.ARENA.name
        autoOpenTournamentId = targetId
        onPendingTournamentConsumed()
    }

    LaunchedEffect(myRegistrationsState, tournamentsState) {
        val regs = (myRegistrationsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val tours = (tournamentsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val toursById = tours.associateBy { it.id }
        regs.forEach { reg ->
            val tour = toursById[reg.tournamentId] ?: return@forEach
            MatchReminderHelper.autoScheduleForJoinedMatch(context, tour, reg)
        }
        val newlyRevealed = regs.firstOrNull { reg ->
            val tour = toursById[reg.tournamentId]
            tour != null &&
                tour.roomRevealed &&
                !reg.settled &&
                tour.parsedStatus != TournamentStatus.CANCELLED &&
                !alertedRoomIds.contains(tour.id)
        }
        if (newlyRevealed != null) {
            val tour = toursById[newlyRevealed.tournamentId] ?: return@LaunchedEffect
            alertedRoomIds.add(tour.id)
            if (!RoomNotificationHelper.getAlertedTournamentIds(context).contains(tour.id)) {
                RoomNotificationHelper.markTournamentAlerted(context, tour.id)
                RoomNotificationHelper.showRoomReadyNotification(
                    context = context,
                    tournamentId = tour.id,
                    tournamentTitle = tour.title,
                    slotNumber = newlyRevealed.slotNumber,
                    isFullMap = tour.parsedMode == TournamentMode.FULL_MAP,
                    teamType = tour.teamType
                )
            }
            vm.selectTournament(tour.id)
            roomReadyAlert = tour to newlyRevealed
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

    val updateAvailable = appConfig.isUpdateAvailableFor(
        installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
        installedVersionName = BuildConfig.VERSION_NAME
    )
    val openUpdateUrl: (String) -> Unit = { rawUrl ->
        val enqueued = ApkDownloadHelper.startInAppDownload(
            context = context,
            rawUrl = rawUrl,
            versionName = appConfig.latestVersionName
        )
        if (enqueued) {
            showToast("Downloading Fire8 v${appConfig.latestVersionName} inside the app...")
        } else {
            showToast("Opening external update link...")
        }
    }

    LaunchedEffect(pendingStartInAppUpdateSignal, updateAvailable) {
        if (pendingStartInAppUpdateSignal > 0 && updateAvailable) {
            onPendingInAppUpdateConsumed()
            val targetUrl = appConfig.normalizedUpdateDownloadUrl.ifBlank { AppConfig.OFFICIAL_APK_URL }
            openUpdateUrl(targetUrl)
        }
    }

    LaunchedEffect(pendingOpenAdminAlertsSignal, role) {
        if (pendingOpenAdminAlertsSignal > 0 && role == UserRole.ADMIN) {
            currentTabName = ArenaTab.ADMIN.name
        }
    }

    LaunchedEffect(adminAlerts, role) {
        if (role != UserRole.ADMIN) return@LaunchedEffect
        val alertedIds = RoomNotificationHelper.getAlertedAdminAlertIds(context)
        val freshUnread = adminAlerts.filter { !it.readByAdmin && !alertedIds.contains(it.id) }
        if (freshUnread.isNotEmpty()) {
            freshUnread.forEach { alert ->
                RoomNotificationHelper.markAdminAlertNotified(context, alert.id)
                RoomNotificationHelper.showAdminStaffActionNotification(
                    context = context,
                    alertId = alert.id,
                    action = alert.action,
                    txType = alert.txType,
                    amount = alert.amount,
                    playerName = alert.playerName,
                    staffName = alert.staffName,
                    note = alert.note
                )
            }
            val latest = freshUnread.first()
            val verb = if (latest.action.equals("APPROVED", ignoreCase = true)) "approved" else "rejected"
            val kind = if (latest.txType.equals("WITHDRAWAL", ignoreCase = true)) "withdrawal" else "deposit"
            showToast("Admin Alert: ${latest.staffName.ifBlank { "Staff" }} $verb ₹${latest.amount} $kind for ${latest.playerName.ifBlank { "Player" }}.")
        }
    }

    LaunchedEffect(
        updateAvailable,
        appConfig.latestVersionCode,
        appConfig.latestVersionName,
        appConfig.normalizedUpdateDownloadUrl,
        appConfig.updateForceRequired,
        appConfig.updatedAt
    ) {
        if (!updateAvailable) return@LaunchedEffect
        val versionKey = appConfig.notificationVersionKey
        if (RoomNotificationHelper.getAlertedUpdateVersionKey(context) != versionKey) {
            RoomNotificationHelper.markUpdateAlerted(context, versionKey)
            RoomNotificationHelper.showAppUpdateNotification(
                context = context,
                versionName = appConfig.latestVersionName,
                versionCode = appConfig.latestVersionCode,
                message = appConfig.updateMessage,
                downloadUrl = appConfig.normalizedUpdateDownloadUrl,
                isMandatory = true
            )
            if (role == UserRole.ADMIN) {
                showToast("New Fire8 update v${appConfig.latestVersionName} published! Tap Update Now.")
            }
        }
    }

    if (updateAvailable && role != UserRole.ADMIN) {
        MandatoryUpdateGateScreen(
            appConfig = appConfig,
            currentVersionName = BuildConfig.VERSION_NAME,
            currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
            isChecking = isCheckingUpdate,
            onUpdateNow = openUpdateUrl,
            onCheckAgain = { vm.refreshAppConfig() },
            downloadState = downloadState,
            onOpenInstaller = onOpenInstaller
        )
        return
    }

    val currentTab = remember(currentTabName, visibleTabs) {
        visibleTabs.firstOrNull { it.name == currentTabName } ?: ArenaTab.ARENA
    }

    if (currentTab != ArenaTab.ARENA) {
        BackHandler { currentTabName = ArenaTab.ARENA.name }
    } else {
        BackHandler {
            BackgroundAlertJobService.scheduleQuickCheck(context, 15_000L)
            (context as? ComponentActivity)?.moveTaskToBack(true)
        }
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
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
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

                Column(modifier = Modifier.weight(1f)) {
                    if (updateAvailable) {
                        UpdateAlertBanner(
                            appConfig = appConfig,
                            onUpdateNow = openUpdateUrl
                        )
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
                                                       csFall, csAirdrop, csAllGuns, csGuns, csHeadshotOnly ->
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
                                    createdByName = profile?.inGameName
                                        ?.ifBlank { profile.displayName }
                                        ?.ifBlank { profile.email.substringBefore("@") }
                                        ?.ifBlank { "Player" } ?: "Player",
                                    creatorRole = "user",
                                    csRounds = csRounds,
                                    csDefaultCoin = csCoin,
                                    csLimitedAmmo = csLimitedAmmo,
                                    csCharacterSkill = csSkill,
                                    csGunAttributes = csAttr,
                                    csFallDamage = csFall,
                                    csAirdrop = csAirdrop,
                                    csAllGuns = csAllGuns,
                                    csAllowedGuns = csGuns,
                                    csHeadshotOnly = csHeadshotOnly
                                )
                            },
                            onPublishRoomCredentials = vm::publishRoomCredentials,
                            onUpdateUserClashSquadSettings = vm::updateUserClashSquadSettings,
                            onCancelUserClashSquadMistake = vm::cancelUserClashSquadMistake,
                            onSubmitWinningScreenshot = vm::submitMatchWinProof,
                            onSubmitMatchLoss = { tourId -> vm.submitMatchLoss(tourId) },
                            onSaveIdentity = vm::updateIdentity,
                            onNavigateToWallet = { currentTabName = ArenaTab.WALLET.name },
                            onShowMessage = showToast,
                            autoOpenTournamentId = autoOpenTournamentId,
                            onAutoOpenConsumed = { autoOpenTournamentId = null }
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
                            onDeposit = { amount, txnRef, senderEsewaId, senderName, proofBase64, paymentMethod ->
                                if (profile != null) {
                                    vm.submitDeposit(
                                        profile = profile,
                                        amount = amount,
                                        txnRef = txnRef,
                                        senderEsewaId = senderEsewaId,
                                        senderName = senderName,
                                        minDeposit = appConfig.minDeposit,
                                        proofScreenshotBase64 = proofBase64,
                                        maxDeposit = appConfig.effectiveMaxDeposit,
                                        paymentMethod = paymentMethod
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
                                        minWithdrawal = appConfig.minWithdrawal,
                                        maxWithdrawal = appConfig.effectiveMaxWithdrawal,
                                        dailyWithdrawalLimit = appConfig.effectiveDailyWithdrawalLimit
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
                            onApplyManualPenalty = vm::applyManualPenalty,
                            completedMatchesState = completedMatchesState,
                            onCompleteAndArchiveMatch = vm::completeAndArchiveMatch,
                            allDisputes = allDisputes,
                            onUpdateDispute = vm::updateDisputeStatus,
                            onShowMessage = showToast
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
                            onRejectWithdrawal = vm::rejectWithdrawal,
                            onSettleManualKills = vm::settleManualKills,
                            onCompleteAndArchiveMatch = vm::completeAndArchiveMatch,
                            onApplyManualPenalty = vm::applyManualPenalty,
                            allDisputes = allDisputes,
                            onUpdateDispute = vm::updateDisputeStatus,
                            onDeleteDispute = vm::deleteDispute,
                            adminAlerts = adminAlerts,
                            onMarkAdminAlertRead = vm::markAdminAlertRead,
                            onClearAdminAlerts = vm::clearAdminAlerts,
                            openAlertsSignal = pendingOpenAdminAlertsSignal,
                            aiEmployees = aiEmployees,
                            aiCeoPayroll = aiCeoPayroll,
                            allUserDevices = allUserDevices,
                            onCreateAiEmployee = vm::createAiEmployee,
                            onUpdateAiEmployeeSalary = vm::updateAiEmployeeSalary,
                            onPayAiEmployeeSalary = vm::payAiEmployeeSalary,
                            onSaveAiCeoPayroll = vm::saveAiCeoPayroll,
                            onSaveAiCeoSettingsWithFeedback = vm::saveAiCeoSettingsWithFeedback,
                            onPayAiCeoSalary = vm::payAiCeoSalary,
                            onPayAllActiveAiSalaries = vm::payAllActiveAiSalaries,
                            onSaveAiEmployeeReport = vm::saveAiEmployeeReport,
                            onToggleAiEmployeeStatus = vm::toggleAiEmployeeStatus,
                            onDeleteAiEmployee = vm::deleteAiEmployee,
                            onCreateCustomRoom = { params ->
                                vm.createTournament(
                                    title = params.title,
                                    mode = params.mode,
                                    mapName = params.mapName,
                                    teamType = params.teamType,
                                    entryFee = params.entryFee,
                                    perKillReward = params.perKillReward,
                                    commissionPercent = params.commissionPercent,
                                    winningPrize = params.winningPrize,
                                    maxSlots = params.maxSlots,
                                    scheduledTimeText = params.scheduledTimeText,
                                    rulesSummary = params.rulesSummary,
                                    createdByName = "RoomOps AI",
                                    creatorRole = "admin"
                                )
                            },
                            onOpenStaffRooms = { currentTabName = ArenaTab.STAFF.name },
                            onShowMessage = showToast
                        )
                        ArenaTab.PROFILE -> ProfileAndPoliciesScreen(
                            profile = profile,
                            appConfig = appConfig,
                            myReferrals = myReferrals,
                            myDisputes = myDisputes,
                            myRegistrations = (myRegistrationsState as? UiState.Success)?.data ?: emptyList(),
                            isBusy = isBusy,
                            isCheckingUpdate = isCheckingUpdate,
                            onSaveIdentity = vm::updateIdentity,
                            onRedeemReferralCode = vm::redeemReferralCode,
                            onSubmitDispute = { category, subject, description, tourId, tourTitle, proof ->
                                val p = profile
                                if (p != null) {
                                    vm.submitDispute(p, category, subject, description, tourId, tourTitle, proof)
                                } else {
                                    vm.retryEnsureProfile()
                                    showToast("Syncing your profile, please try again.")
                                }
                            },
                            onUpdateNow = openUpdateUrl,
                            onCheckForUpdate = {
                                vm.refreshAppConfig { ok ->
                                    if (!ok) {
                                        showToast("Could not check for updates right now. Please check your internet.")
                                    } else {
                                        val latest = vm.appConfig.value
                                        val hasNew = latest.isUpdateAvailableFor(
                                            BuildConfig.VERSION_CODE.toLong(),
                                            BuildConfig.VERSION_NAME
                                        )
                                        if (hasNew) {
                                            showToast("New update v${latest.latestVersionName} (Build ${latest.latestVersionCode}) is ready!")
                                        } else {
                                            showToast("You're on the latest version (v${BuildConfig.VERSION_NAME}).")
                                        }
                                    }
                                }
                            },
                            onShowMessage = showToast,
                            downloadState = downloadState,
                            onOpenInstaller = onOpenInstaller
                        )
                    }
                    }
                }
            }
        }
    }

    roomReadyAlert?.let { (tour, reg) ->
        AlertDialog(
            onDismissRequest = { roomReadyAlert = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = SolarAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Text("Room ID & Password Ready!", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("room_ready_alert_dialog")
                ) {
                    Text(
                        text = tour.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = SolarAmber
                    )
                    Surface(
                        color = EmeraldWin.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "YOUR SLOT #${reg.slotNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldWin,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (tour.parsedMode == TournamentMode.FULL_MAP) {
                                    "Sit in Slot #${reg.slotNumber} inside the Free Fire custom room for smooth winner & kill rewards."
                                } else {
                                    "Enter the Free Fire custom room now!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                    val creds = selectedRoomCredentials
                    if (creds != null) {
                        CopyableCredentialRow("Room ID", creds.roomId, showToast)
                        CopyableCredentialRow("Room Password", creds.roomPassword, showToast)
                        if (creds.note.isNotBlank()) {
                            Text(
                                text = creds.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    } else {
                        Text(
                            text = "Loading Room ID & Password...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TacticalCyan
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        roomReadyAlert = null
                        currentTabName = ArenaTab.ARENA.name
                        autoOpenTournamentId = tour.id
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarAmber,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text(
                        if (tour.parsedMode == TournamentMode.FULL_MAP) "Open Slot Sheet" else "Open Match",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { roomReadyAlert = null }) {
                    Text("Close")
                }
            }
        )
    }

    val updateDismissKey = "${appConfig.latestVersionCode}_${appConfig.latestVersionName}"
    val needsOptionalOrAdminDialog = updateAvailable &&
        (appConfig.updateForceRequired || dismissedUpdateVersionCode != appConfig.latestVersionCode) &&
        !(role == UserRole.ADMIN && dismissedUpdateVersionCode == appConfig.latestVersionCode)

    if (needsOptionalOrAdminDialog && updateDismissKey.isNotEmpty()) {
        AppUpdateDialog(
            appConfig = appConfig,
            currentVersionName = BuildConfig.VERSION_NAME,
            currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
            isAdmin = role == UserRole.ADMIN,
            onUpdateNow = openUpdateUrl,
            onDismiss = {
                dismissedUpdateVersionCode = appConfig.latestVersionCode
            },
            downloadState = downloadState,
            onOpenInstaller = onOpenInstaller
        )
    }
}
