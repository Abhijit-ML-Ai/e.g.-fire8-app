package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import java.util.Locale
import com.example.R
import com.example.data.model.AppConfig
import com.example.data.model.Registration
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.ArenaTournamentSkeletonList
import com.example.ui.components.ClashSquadSettingsCard
import com.example.ui.components.ConfirmMatchLossDialog
import com.example.ui.components.CopyableCredentialRow
import com.example.ui.components.CreateUserClashSquadDialog
import com.example.ui.components.CreatorRoomCredentialsDialog
import com.example.ui.components.CsMatchStageStrip
import com.example.ui.components.EditIdentityDialog
import com.example.ui.components.EmptyArenaBox
import com.example.ui.components.ExpandableSearchBar
import com.example.ui.components.FullMapSlotSheet
import com.example.ui.components.GlidingModeTabBar
import com.example.ui.components.GlidingTabItem
import com.example.ui.components.LiquidHeartButton
import com.example.ui.components.ManageUserClashSquadDialog
import com.example.ui.components.MatchReminderPickerDialog
import com.example.ui.components.ModeBadge
import com.example.ui.components.MorphButtonState
import com.example.ui.components.NotificationCenterDialog
import com.example.ui.components.OriginAwareMenuButton
import com.example.ui.components.OriginMenuAction
import com.example.ui.components.PlayerIdentityPill
import com.example.ui.components.ProgressMorphButton
import com.example.ui.components.TournamentStatusBadge
import com.example.ui.components.WinningScreenshotUploadDialog
import com.example.ui.components.decodeQrBase64
import com.example.ui.components.magneticPress
import com.example.ui.components.velocityTilt
import com.example.util.MatchReminderHelper
import com.example.util.NepalTimeHelper
import com.example.util.NotificationInboxStore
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

@Composable
fun ArenaHomeScreen(
    profile: UserProfile?,
    appConfig: AppConfig,
    tournamentsState: UiState<List<Tournament>>,
    myRegistrationsState: UiState<List<Registration>>,
    selectedRegistrations: List<Registration>,
    selectedRoomCredentials: RoomCredentials?,
    isBusy: Boolean,
    onSelectTournament: (String?) -> Unit,
    onJoinTournament: (Tournament, UserProfile) -> Unit,
    onCreateUserClashSquad: (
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
        csAllowedGuns: List<String>,
        csHeadshotOnly: Boolean
    ) -> Unit,
    onPublishRoomCredentials: (tournamentId: String, roomId: String, password: String, note: String, reveal: Boolean) -> Unit,
    onUpdateUserClashSquadSettings: (
        tournament: Tournament,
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
    onCancelUserClashSquadMistake: (Tournament) -> Unit,
    onSubmitWinningScreenshot: (tournamentId: String, victoryScreenshotBase64: String, historyScreenshotBase64: String, note: String) -> Unit,
    onSubmitMatchLoss: (tournamentId: String) -> Unit,
    onSaveIdentity: (String, String, String) -> Unit,
    onNavigateToWallet: () -> Unit,
    onShowMessage: (String) -> Unit,
    autoOpenTournamentId: String? = null,
    onAutoOpenConsumed: () -> Unit = {}
) {
    var modeFilter by remember { mutableStateOf<TournamentMode?>(null) }
    var statusFilter by remember { mutableStateOf<TournamentStatus?>(null) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showQuickMenu by remember { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var joiningTournamentId by remember { mutableStateOf<String?>(null) }
    var detailTournament by remember { mutableStateOf<Tournament?>(null) }
    var showEditIdentity by remember { mutableStateOf(false) }
    var showCreateUserCs by remember { mutableStateOf(false) }
    var hostRoomTournament by remember { mutableStateOf<Tournament?>(null) }
    var manageCsTournament by remember { mutableStateOf<Tournament?>(null) }
    val context = LocalContext.current
    val favPrefs = remember(context) {
        context.getSharedPreferences("fire8_favorite_rooms", android.content.Context.MODE_PRIVATE)
    }
    var favoriteIds by remember {
        mutableStateOf(favPrefs.getStringSet("ids", emptySet())?.toSet() ?: emptySet())
    }
    val toggleFavorite: (String) -> Unit = { id ->
        val next = if (favoriteIds.contains(id)) favoriteIds - id else favoriteIds + id
        favoriteIds = next
        favPrefs.edit().putStringSet("ids", next).apply()
    }
    val activeReminders by MatchReminderHelper.remindersFlow.collectAsStateWithLifecycle()
    var reminderTarget by remember { mutableStateOf<Pair<Tournament, Long>?>(null) }
    var screenshotTarget by remember { mutableStateOf<Pair<Tournament, Registration>?>(null) }
    var lossTargetTournament by remember { mutableStateOf<Tournament?>(null) }
    var showNotifications by remember { mutableStateOf(false) }
    val inboxNotifications by NotificationInboxStore.items.collectAsStateWithLifecycle()
    val unreadNotifCount by NotificationInboxStore.unreadCount.collectAsStateWithLifecycle()
    LaunchedEffect(isBusy) {
        if (!isBusy) joiningTournamentId = null
    }
    LaunchedEffect(Unit) {
        MatchReminderHelper.getActiveReminders(context)
        NotificationInboxStore.ensureLoaded(context)
    }
    val openCreateCsAction: () -> Unit = {
        when {
            profile == null -> onShowMessage("Loading your profile, please wait a moment.")
            !profile.hasCompleteGameIdentity -> {
                onShowMessage("Set your Free Fire IGN & UID before creating a custom room.")
                showEditIdentity = true
            }
            profile.totalCombinedBalance <= 0L -> {
                onShowMessage("You need coins in your wallet to create a custom room. Deposit first.")
                onNavigateToWallet()
            }
            else -> showCreateUserCs = true
        }
    }

    val myRegistrationsByTourId = remember(myRegistrationsState) {
        (myRegistrationsState as? UiState.Success)?.data?.associateBy { it.tournamentId } ?: emptyMap()
    }
    val joinedIds = myRegistrationsByTourId.keys
    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(1000L)
            value = System.currentTimeMillis()
        }
    }

    LaunchedEffect(autoOpenTournamentId, tournamentsState) {
        val targetId = autoOpenTournamentId ?: return@LaunchedEffect
        val tourList = (tournamentsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val target = tourList.firstOrNull { it.id == targetId }
        if (target != null) {
            onSelectTournament(target.id)
            detailTournament = target
            onAutoOpenConsumed()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("arena_home_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        // Top Header + Notification Bell + Wallet Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "FIRE8",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SolarAmber,
                            fontWeight = FontWeight.Black
                        )
                        Surface(
                            color = TacticalCyan.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = NepalTimeHelper.currentNepalClock(nowMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalCyan,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("home_nepal_clock")
                            )
                        }
                    }
                    Text(
                        text = "Free Fire Custom Arena",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box {
                        Surface(
                            onClick = { showNotifications = true },
                            color = SlateCard,
                            border = BorderStroke(
                                1.dp,
                                if (unreadNotifCount > 0) SolarAmber.copy(alpha = 0.7f) else BorderSteel
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notifications",
                                    tint = if (unreadNotifCount > 0) SolarAmber else TextSecondary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        if (unreadNotifCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 2.dp, end = 2.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonFire)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                    .testTag("home_notifications_badge"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadNotifCount > 9) "9+" else unreadNotifCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onNavigateToWallet,
                        color = SlateCard,
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("header_wallet_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = "Wallet Balance",
                                tint = SolarAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "₹${profile?.totalCombinedBalance ?: 0}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    OriginAwareMenuButton(
                        expanded = showQuickMenu,
                        onExpandedChange = { showQuickMenu = it },
                        badgeCount = unreadNotifCount,
                        actions = listOf(
                            OriginMenuAction(
                                label = if (favoritesOnly) "Show All Rooms" else "Saved Rooms (${favoriteIds.size})",
                                icon = Icons.Default.Favorite,
                                tint = if (favoritesOnly) CrimsonFire else SolarAmber,
                                testTag = "menu_toggle_favorites",
                                onClick = { favoritesOnly = !favoritesOnly }
                            ),
                            OriginMenuAction(
                                label = "Notifications",
                                icon = Icons.Default.Notifications,
                                tint = SolarAmber,
                                badge = if (unreadNotifCount > 0) unreadNotifCount.toString() else null,
                                onClick = { showNotifications = true }
                            ),
                            OriginMenuAction(
                                label = "Wallet (₹${profile?.totalCombinedBalance ?: 0})",
                                icon = Icons.Default.AccountBalanceWallet,
                                tint = EmeraldWin,
                                onClick = onNavigateToWallet
                            ),
                            OriginMenuAction(
                                label = "Create Clash Squad",
                                icon = Icons.Default.Add,
                                tint = TacticalCyan,
                                onClick = openCreateCsAction
                            )
                        )
                    )
                }
            }
        }

        // Player IGN + UID + Gmail Pill
        if (profile != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerIdentityPill(profile = profile)
                    if (profile.isEffectivelyBanned(nowMs)) {
                        val isPerm = profile.isPermanentBan
                        val remMs = profile.remainingBanMillis(nowMs)
                        val totalMins = (remMs / 60_000L).coerceAtLeast(1L)
                        val hrs = totalMins / 60L
                        val mins = totalMins % 60L
                        Surface(
                            color = CrimsonFire.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.75f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ban_status_banner")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isPerm) {
                                        "ACCOUNT PERMANENTLY BANNED (Strike ${profile.banStrikes}/2)"
                                    } else {
                                        "TEMPORARILY BANNED (1st Strike • ${hrs}h ${mins}m left)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CrimsonFire
                                )
                                Text(
                                    text = buildString {
                                        if (profile.banReason.isNotBlank()) append("Reason: ${profile.banReason}. ")
                                        if (!isPerm) {
                                            append("Warning: Repeating a fake claim triggers a PERMANENT BAN.")
                                        } else {
                                            append("Contact Staff/Admin to review or remove ban.")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                    if (!profile.hasCompleteGameIdentity) {
                        Surface(
                            onClick = { showEditIdentity = true },
                            color = CrimsonFire.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_identity_banner")
                        ) {
                            Text(
                                text = "Tap here to set your Free Fire IGN & UID before joining custom rooms!",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrimsonFire,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Notices Strip — sleek left-accent esports style
        item {
            Surface(
                color = SlateCard,
                border = BorderStroke(1.dp, BorderSteel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("arena_notice_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(CrimsonFire)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "ANNOUNCEMENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonFire,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = appConfig.announcement.ifBlank { "Booyah Custom Rooms • Full Map & Clash Squad" },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Always-visible Clash Squad Custom Room Creation Card
        item {
            val hasCoins = (profile?.totalCombinedBalance ?: 0L) > 0L
            val accentColor = if (hasCoins) TacticalCyan else SolarAmber
            Surface(
                color = Color.Transparent,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    SlateCard,
                                    accentColor.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Create Clash Squad Room",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = when {
                                profile == null -> "Loading wallet balance..."
                                hasCoins -> "Host 1v1–4v4 • Balance ₹${profile.totalCombinedBalance}"
                                else -> "Deposit coins (min ₹${appConfig.minDeposit}) to host"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasCoins || profile == null) TextSecondary else SolarAmber
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = openCreateCsAction,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .magneticPress(7f)
                            .testTag("user_create_cs_button")
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (hasCoins || profile == null) "Create" else "Add Coins", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Highlighted Mode Selector (Tab Pill Glide) + Search Expand + Status Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val selectedModeIndex = when (modeFilter) {
                    null -> 0
                    TournamentMode.FULL_MAP -> 1
                    TournamentMode.CLASH_SQUAD -> 2
                }
                GlidingModeTabBar(
                    items = listOf(
                        GlidingTabItem("All Modes", Icons.Default.SportsEsports, SolarAmber, "filter_all_modes"),
                        GlidingTabItem("Full Map", Icons.Default.Groups, EmeraldWin, "filter_full_map"),
                        GlidingTabItem("Clash Squad", Icons.Default.Bolt, TacticalCyan, "filter_clash_squad")
                    ),
                    selectedIndex = selectedModeIndex,
                    onSelect = { index ->
                        modeFilter = when (index) {
                            1 -> if (modeFilter == TournamentMode.FULL_MAP) null else TournamentMode.FULL_MAP
                            2 -> if (modeFilter == TournamentMode.CLASH_SQUAD) null else TournamentMode.CLASH_SQUAD
                            else -> null
                        }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!searchExpanded) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = statusFilter == null && !favoritesOnly,
                                    onClick = {
                                        statusFilter = null
                                        favoritesOnly = false
                                    },
                                    label = { Text("All Status") }
                                )
                            }
                            if (favoriteIds.isNotEmpty() || favoritesOnly) {
                                item {
                                    FilterChip(
                                        selected = favoritesOnly,
                                        onClick = { favoritesOnly = !favoritesOnly },
                                        label = { Text("Saved (${favoriteIds.size})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CrimsonFire.copy(alpha = 0.22f),
                                            selectedLabelColor = CrimsonFire
                                        )
                                    )
                                }
                            }
                            TournamentStatus.entries
                                .filter { it != TournamentStatus.COMPLETED }
                                .forEach { st ->
                                    item {
                                        FilterChip(
                                            selected = statusFilter == st,
                                            onClick = { statusFilter = if (statusFilter == st) null else st },
                                            label = { Text(st.displayName) }
                                        )
                                    }
                                }
                        }
                    }
                    ExpandableSearchBar(
                        query = searchQuery,
                        expanded = searchExpanded,
                        onExpandedChange = { searchExpanded = it },
                        onQueryChange = { searchQuery = it },
                        modifier = if (searchExpanded) Modifier.fillMaxWidth() else Modifier
                    )
                }
            }
        }

        // Tournament List with Skeleton Handoff
        when (tournamentsState) {
            is UiState.Loading -> {
                item {
                    ArenaTournamentSkeletonList(count = 3)
                }
            }
            is UiState.Error -> {
                item {
                    EmptyArenaBox(
                        icon = { Icon(Icons.Default.SportsEsports, null, tint = CrimsonFire, modifier = Modifier.size(36.dp)) },
                        title = "Unable to load tournaments",
                        subtitle = tournamentsState.message
                    )
                }
            }
            is UiState.Success -> {
                val cleanQuery = searchQuery.trim().lowercase(Locale.ROOT)
                val filtered = tournamentsState.data.filter { tour ->
                    val matchesMode = modeFilter == null || tour.parsedMode == modeFilter
                    val matchesStatus = statusFilter == null || tour.parsedStatus == statusFilter
                    val matchesFav = !favoritesOnly || favoriteIds.contains(tour.id)
                    val matchesSearch = cleanQuery.isEmpty() ||
                        tour.title.lowercase(Locale.ROOT).contains(cleanQuery) ||
                        tour.mapName.lowercase(Locale.ROOT).contains(cleanQuery) ||
                        tour.teamType.lowercase(Locale.ROOT).contains(cleanQuery) ||
                        tour.createdByName.lowercase(Locale.ROOT).contains(cleanQuery)
                    matchesMode && matchesStatus && matchesFav && matchesSearch
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyArenaBox(
                            icon = { Icon(Icons.Default.SportsEsports, null, tint = SolarAmber, modifier = Modifier.size(40.dp)) },
                            title = if (cleanQuery.isNotEmpty() || favoritesOnly) "No matching rooms found" else "No custom rooms open yet",
                            subtitle = if (cleanQuery.isNotEmpty()) {
                                "Try another room title, map, or clear your search."
                            } else if (favoritesOnly) {
                                "Tap the heart icon on any room to save it here."
                            } else {
                                "Staff or Admin can create Full Map and Clash Squad rooms, or players can create Clash Squad."
                            }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { tournament ->
                        val myReg = myRegistrationsByTourId[tournament.id]
                        TournamentCard(
                            tournament = tournament,
                            nowMs = nowMs,
                            alreadyJoined = joinedIds.contains(tournament.id),
                            mySettled = myReg?.settled == true,
                            myProofSubmitted = myReg?.hasSubmittedResult == true,
                            myClaim = myReg?.matchResultClaim ?: "",
                            isCreator = profile?.userId != null && tournament.createdBy == profile.userId,
                            isFavorited = favoriteIds.contains(tournament.id),
                            isJoining = isBusy && joiningTournamentId == tournament.id,
                            onToggleFavorite = { toggleFavorite(tournament.id) },
                            onOpenDetails = {
                                onSelectTournament(tournament.id)
                                detailTournament = tournament
                            },
                            onManageSettings = { manageCsTournament = tournament },
                            onShareCredentials = {
                                onSelectTournament(tournament.id)
                                hostRoomTournament = tournament
                            },
                            onCompleteMatch = {
                                if (myReg != null) {
                                    screenshotTarget = tournament to myReg
                                }
                            },
                            onLoseMatch = {
                                lossTargetTournament = tournament
                            },
                            onQuickJoin = {
                                if (profile == null) return@TournamentCard
                                if (!profile.hasCompleteGameIdentity) {
                                    showEditIdentity = true
                                } else {
                                    joiningTournamentId = tournament.id
                                    onJoinTournament(tournament, profile)
                                }
                            },
                            hasReminder = activeReminders.any { it.tournamentId == tournament.id },
                            onToggleReminder = {
                                reminderTarget = tournament to (myReg?.slotNumber ?: 0L)
                            }
                        )
                    }
                }
            }
        }
        }

        if (modeFilter != TournamentMode.FULL_MAP) {
            ExtendedFloatingActionButton(
                onClick = openCreateCsAction,
                icon = { Icon(Icons.Default.Add, contentDescription = "Create CS Room") },
                text = { Text("Create CS", fontWeight = FontWeight.Bold) },
                containerColor = SolarAmber,
                contentColor = ObsidianBg,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .magneticPress(7f)
                    .testTag("home_fab_create_cs")
            )
        }
    }

    if (showNotifications) {
        NotificationCenterDialog(
            notifications = inboxNotifications,
            onMarkAllRead = { NotificationInboxStore.markAllRead(context) },
            onClearAll = { NotificationInboxStore.clearAll(context) },
            onOpenNotification = { item ->
                NotificationInboxStore.markRead(context, item.id)
                showNotifications = false
                val targetId = item.tournamentId
                if (!targetId.isNullOrBlank()) {
                    val tour = (tournamentsState as? UiState.Success)?.data?.firstOrNull { it.id == targetId }
                    if (tour != null) {
                        onSelectTournament(tour.id)
                        detailTournament = tour
                    }
                }
            },
            onSendTestAlert = {
                RoomNotificationHelper.showPreviewStyledNotification(context)
                onShowMessage("Test notification sent!")
            },
            onDismiss = { showNotifications = false }
        )
    }

    if (showEditIdentity && profile != null) {
        EditIdentityDialog(
            initialDisplayName = profile.displayName,
            initialIgn = profile.inGameName,
            initialFfUid = profile.ffUid,
            email = profile.email,
            onDismiss = { showEditIdentity = false },
            onSave = { name, ign, uid ->
                onSaveIdentity(name, ign, uid)
                showEditIdentity = false
            }
        )
    }

    if (showCreateUserCs && profile != null) {
        CreateUserClashSquadDialog(
            availableCoins = profile.totalCombinedBalance,
            onDismiss = { showCreateUserCs = false },
            onCreate = { title, mapName, teamType, entryFee, winPrize, maxSlots, schedule, rules,
                         csRounds, csCoin, csLimitedAmmo, csSkill, csAttr, csFall, csAirdrop, csAllGuns, csGuns, csHeadshotOnly ->
                onCreateUserClashSquad(
                    title, mapName, teamType, entryFee, winPrize, maxSlots, schedule, rules,
                    csRounds, csCoin, csLimitedAmmo, csSkill, csAttr, csFall, csAirdrop, csAllGuns, csGuns, csHeadshotOnly
                )
                showCreateUserCs = false
            }
        )
    }

    hostRoomTournament?.let { tour ->
        CreatorRoomCredentialsDialog(
            tournament = tour,
            existingCreds = selectedRoomCredentials,
            onDismiss = { hostRoomTournament = null },
            onSave = { roomId, pass, note, reveal ->
                onPublishRoomCredentials(tour.id, roomId, pass, note, reveal)
                hostRoomTournament = null
            }
        )
    }

    screenshotTarget?.let { (tour, reg) ->
        WinningScreenshotUploadDialog(
            tournamentTitle = tour.title,
            existingRegistration = reg,
            isBusy = isBusy,
            onDismiss = { screenshotTarget = null },
            onShowMessage = onShowMessage,
            onSubmit = { victoryB64, historyB64, note ->
                onSubmitWinningScreenshot(tour.id, victoryB64, historyB64, note)
                screenshotTarget = null
            }
        )
    }

    lossTargetTournament?.let { tour ->
        ConfirmMatchLossDialog(
            tournamentTitle = tour.title,
            winningPrize = tour.winningPrize,
            isBusy = isBusy,
            onDismiss = { lossTargetTournament = null },
            onConfirmLoss = {
                onSubmitMatchLoss(tour.id)
                lossTargetTournament = null
            }
        )
    }

    manageCsTournament?.let { tour ->
        ManageUserClashSquadDialog(
            tournament = tour,
            isBusy = isBusy,
            onDismiss = { manageCsTournament = null },
            onSaveSettings = { title, mapName, teamType, winPrize, maxSlots, schedule, rules,
                               csRounds, csCoin, csLimitedAmmo, csSkill, csAttr, csFall, csAirdrop, csAllGuns, csGuns, csHeadshotOnly ->
                onUpdateUserClashSquadSettings(
                    tour, title, mapName, teamType, winPrize, maxSlots, schedule, rules,
                    csRounds, csCoin, csLimitedAmmo, csSkill, csAttr, csFall, csAirdrop, csAllGuns, csGuns, csHeadshotOnly
                )
                manageCsTournament = null
            },
            onCancelMistakeRoom = {
                onCancelUserClashSquadMistake(tour)
                manageCsTournament = null
                if (detailTournament?.id == tour.id) {
                    detailTournament = null
                    onSelectTournament(null)
                }
            }
        )
    }

    LaunchedEffect(tournamentsState, detailTournament?.id) {
        val tour = detailTournament ?: return@LaunchedEffect
        val loadedList = (tournamentsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (loadedList.none { it.id == tour.id }) {
            detailTournament = null
            onSelectTournament(null)
        }
    }

    detailTournament?.let { tour ->
        val listLoaded = tournamentsState is UiState.Success
        val latestTour = (tournamentsState as? UiState.Success)?.data?.firstOrNull { it.id == tour.id }
        if (listLoaded && latestTour == null) {
            return@let
        }
        val activeTour = latestTour ?: tour
        val isCreator = profile?.userId != null && activeTour.createdBy == profile.userId
        val myRegistration = myRegistrationsByTourId[activeTour.id]
        TournamentDetailDialog(
            tournament = activeTour,
            nowMs = nowMs,
            alreadyJoined = joinedIds.contains(activeTour.id),
            myRegistration = myRegistration,
            isCreator = isCreator,
            registrations = selectedRegistrations,
            roomCredentials = selectedRoomCredentials,
            isBusy = isBusy,
            onJoin = {
                if (profile != null) {
                    if (!profile.hasCompleteGameIdentity) {
                        showEditIdentity = true
                    } else {
                        onJoinTournament(activeTour, profile)
                    }
                }
            },
            onOpenHostRoomEditor = { hostRoomTournament = activeTour },
            onOpenManageSettings = { manageCsTournament = activeTour },
            onOpenScreenshotUpload = {
                if (myRegistration != null) {
                    screenshotTarget = activeTour to myRegistration
                }
            },
            onOpenLoseConfirm = {
                lossTargetTournament = activeTour
            },
            onShowMessage = onShowMessage,
            onDismiss = {
                detailTournament = null
                onSelectTournament(null)
            }
        )
    }

    reminderTarget?.let { (tour, slotNum) ->
        MatchReminderPickerDialog(
            tournament = tour,
            slotNumber = slotNum,
            onDismiss = { reminderTarget = null },
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun TournamentCard(
    tournament: Tournament,
    nowMs: Long,
    alreadyJoined: Boolean,
    mySettled: Boolean,
    myProofSubmitted: Boolean,
    myClaim: String,
    isCreator: Boolean,
    isFavorited: Boolean = false,
    isJoining: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onOpenDetails: () -> Unit,
    onManageSettings: () -> Unit,
    onShareCredentials: () -> Unit,
    onCompleteMatch: () -> Unit,
    onLoseMatch: () -> Unit,
    onQuickJoin: () -> Unit,
    hasReminder: Boolean = false,
    onToggleReminder: () -> Unit = {}
) {
    val bannerRes = if (tournament.parsedMode == TournamentMode.FULL_MAP) {
        R.drawable.img_full_map_classy_1798039380608
    } else {
        R.drawable.img_clash_squad_classy_1798039381852
    }
    val progress = if (tournament.maxSlots > 0) {
        (tournament.joinedCount.toFloat() / tournament.maxSlots.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onOpenDetails,
        color = SlateCard,
        border = BorderStroke(1.dp, if (alreadyJoined) EmeraldWin.copy(alpha = 0.6f) else BorderSteel),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .velocityTilt(4f)
            .testTag("tournament_card_${tournament.id}")
    ) {
        Column {
            // Artwork Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(138.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            ) {
                Image(
                    painter = painterResource(id = bannerRes),
                    contentDescription = tournament.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to ObsidianBg.copy(alpha = 0.42f),
                                    0.48f to SlateCard.copy(alpha = 0.56f),
                                    1f to SlateCard.copy(alpha = 0.98f)
                                )
                            )
                        )
                )
                // Top Creator strip on CS Custom / User rooms (always visible to all players)
                if (tournament.parsedMode == TournamentMode.CLASH_SQUAD || tournament.isUserCreated) {
                    val creatorLabel = tournament.createdByName.ifBlank {
                        if (isCreator) "You" else "Player"
                    }
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isCreator) TacticalCyan.copy(alpha = 0.7f) else SolarAmber.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 8.dp)
                            .testTag("cs_creator_name_${tournament.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Host",
                                tint = if (isCreator) TacticalCyan else SolarAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isCreator) "Host: $creatorLabel (You)" else "Host: $creatorLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCreator) TacticalCyan else SolarAmber,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 10.dp,
                            end = 10.dp,
                            top = if (tournament.parsedMode == TournamentMode.CLASH_SQUAD || tournament.isUserCreated) 34.dp else 10.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModeBadge(tournament.parsedMode)
                        StatusBadge(
                            text = "${tournament.mapName.uppercase()} • ${tournament.teamType}",
                            color = TextPrimary
                        )
                        if (isCreator && tournament.parsedMode == TournamentMode.CLASH_SQUAD) {
                            StatusBadge(
                                text = "HOST",
                                color = TacticalCyan,
                                modifier = Modifier.testTag("host_badge_${tournament.id}")
                            )
                        }
                    }
                    TournamentStatusBadge(tournament.parsedStatus)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, end = 58.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Schedule, null, tint = SolarAmber, modifier = Modifier.size(14.dp))
                        Text(
                            text = tournament.scheduledTimeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                LiquidHeartButton(
                    favorited = isFavorited,
                    onToggle = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 4.dp)
                        .testTag("favorite_room_${tournament.id}")
                )
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Metrics Grid (Winner Prize, Entry Fee, Slots, and right-side Per Kill for Full Map)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val showPerKill = tournament.parsedMode == TournamentMode.FULL_MAP && tournament.perKillReward > 0L
                    MetricChip(
                        label = "WIN PRIZE",
                        value = "₹${tournament.winningPrize}",
                        color = SolarGold,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = "ENTRY",
                        value = if (tournament.entryFee == 0L) "FREE" else "₹${tournament.entryFee}",
                        color = TacticalCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricChip(
                        label = "SLOTS",
                        value = "${tournament.joinedCount}/${tournament.maxSlots}",
                        color = EmeraldWin,
                        modifier = Modifier.weight(1f)
                    )
                    if (showPerKill) {
                        MetricChip(
                            label = "PER KILL",
                            value = "₹${tournament.perKillReward}",
                            color = CrimsonFire,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("per_kill_badge_${tournament.id}")
                        )
                    }
                }
                if (tournament.parsedMode == TournamentMode.CLASH_SQUAD) {
                    val ammoText = if (!tournament.csLimitedAmmo) "Unlimited Ammo" else "Limited Ammo"
                    val gunsText = if (tournament.csAllGuns) "All Guns" else "${tournament.effectiveAllowedGuns.size} Guns"
                    val hsText = if (tournament.csHeadshotOnly) " • Headshot" else ""
                    Text(
                        text = "${tournament.csRounds} Rds • Coin ${tournament.csDefaultCoin} • $ammoText • $gunsText$hsText",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    CsMatchStageStrip(
                        tournament = tournament,
                        myProofSubmitted = myProofSubmitted,
                        mySettled = mySettled
                    )
                }

                // Slots Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Groups, null, tint = TextSecondary, modifier = Modifier.size(15.dp))
                            Text(
                                text = "${tournament.joinedCount}/${tournament.maxSlots} Joined",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "${tournament.seatsLeft} slots left",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (tournament.seatsLeft > 0) EmeraldWin else CrimsonFire
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (tournament.parsedMode == TournamentMode.FULL_MAP) SolarAmber else TacticalCyan,
                        trackColor = BorderSteel
                    )
                }

                if (tournament.resultDisputed) {
                    Surface(
                        color = CrimsonFire.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Warning, null, tint = CrimsonFire, modifier = Modifier.size(15.dp))
                            Text(
                                text = "DISPUTE: Both claimed 'I Won' — Staff checking proofs (Result in 10 mins). Fake claim = BAN + Wallet Penalty.",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonFire
                            )
                        }
                    }
                } else if (tournament.parsedMode == TournamentMode.CLASH_SQUAD && tournament.roomRevealed && tournament.parsedStatus == TournamentStatus.LIVE) {
                    Surface(
                        color = EmeraldWin.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = EmeraldWin, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Auto-LIVE • Room ID & Password Public — Submit 'I Won' or 'I Lost' after match",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldWin
                            )
                        }
                    }
                } else if (tournament.isUserCreated && tournament.parsedMode == TournamentMode.CLASH_SQUAD && tournament.parsedStatus == TournamentStatus.UPCOMING) {
                    val remainingMs = tournament.remainingAutoCloseMillis(nowMs)
                    if (tournament.hasParticipantAndCredentials) {
                        Surface(
                            color = EmeraldWin.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = EmeraldWin, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Timer Stopped • Player Joined & ID/Pass Shared",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldWin
                                )
                            }
                        }
                    } else if (remainingMs >= 0L) {
                        val isExpiredNow = tournament.isAutoCloseExpired(nowMs)
                        val totalSec = (remainingMs / 1000L).toInt()
                        val mm = totalSec / 60
                        val ss = totalSec % 60
                        val urgent = isExpiredNow || totalSec < 120
                        val badgeColor = if (urgent) CrimsonFire else SolarAmber
                        val timerText = when {
                            isExpiredNow -> "Timer Finished • Closing Room & Refunding Entry"
                            tournament.joinedCount < 2L -> String.format(
                                Locale.US,
                                "Auto-Close in %02d:%02d • Waiting for opponent (ID/Pass locked)",
                                mm,
                                ss
                            )
                            else -> String.format(
                                Locale.US,
                                "Opponent Joined! Host ID/Pass Timer: %02d:%02d (Auto-refund if missed)",
                                mm,
                                ss
                            )
                        }
                        Surface(
                            color = badgeColor.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Schedule, null, tint = badgeColor, modifier = Modifier.size(14.dp))
                                Text(
                                    text = timerText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onOpenDetails,
                        colors = ButtonDefaults.buttonColors(containerColor = CarbonSurface, contentColor = TextPrimary),
                        border = BorderStroke(1.dp, BorderSteel),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("details_button_${tournament.id}")
                    ) {
                        Text(
                            if (tournament.parsedMode == TournamentMode.CLASH_SQUAD) {
                                "Details & ID/Password"
                            } else {
                                "Details & Slot Sheet"
                            }
                        )
                    }
                    if (isCreator && tournament.parsedMode == TournamentMode.CLASH_SQUAD && tournament.parsedStatus == TournamentStatus.UPCOMING) {
                        Button(
                            onClick = onManageSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TacticalCyan.copy(alpha = 0.18f),
                                contentColor = TacticalCyan
                            ),
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manage_card_${tournament.id}")
                        ) {
                            Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Manage", fontWeight = FontWeight.Bold)
                        }
                    } else if (alreadyJoined) {
                        Surface(
                            color = EmeraldWin.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldWin),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = EmeraldWin, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        mySettled -> "SETTLED"
                                        myProofSubmitted -> "Submitted"
                                        else -> "JOINED"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldWin
                                )
                            }
                        }
                    } else {
                        val isExpiredNow = tournament.isAutoCloseExpired(nowMs)
                        val joinLabel = when {
                            isExpiredNow -> "CLOSED"
                            tournament.seatsLeft == 0L -> "FULL"
                            else -> "Join ₹${tournament.entryFee}"
                        }
                        ProgressMorphButton(
                            text = joinLabel,
                            state = if (isJoining) MorphButtonState.LOADING else MorphButtonState.IDLE,
                            enabled = tournament.parsedStatus == TournamentStatus.UPCOMING &&
                                tournament.seatsLeft > 0 &&
                                !isExpiredNow,
                            onClick = onQuickJoin,
                            containerColor = SolarAmber,
                            contentColor = ObsidianBg,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("join_button_${tournament.id}")
                        )
                    }
                    if (tournament.parsedStatus == TournamentStatus.UPCOMING) {
                        Surface(
                            color = if (hasReminder) TacticalCyan.copy(alpha = 0.2f) else CarbonSurface,
                            border = BorderStroke(
                                1.dp,
                                if (hasReminder) TacticalCyan else BorderSteel
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            IconButton(
                                onClick = onToggleReminder,
                                modifier = Modifier.testTag("remind_button_${tournament.id}")
                            ) {
                                Icon(
                                    imageVector = if (hasReminder) Icons.Default.AlarmOn else Icons.Default.Alarm,
                                    contentDescription = if (hasReminder) "Reminder active" else "Set match reminder",
                                    tint = if (hasReminder) TacticalCyan else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (isCreator && tournament.parsedMode == TournamentMode.CLASH_SQUAD &&
                    tournament.parsedStatus in listOf(TournamentStatus.UPCOMING, TournamentStatus.LIVE) &&
                    !tournament.roomRevealed
                ) {
                    if (tournament.joinedCount >= 2L) {
                        Button(
                            onClick = onShareCredentials,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SolarAmber.copy(alpha = 0.18f),
                                contentColor = SolarAmber
                            ),
                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("share_creds_card_${tournament.id}")
                        ) {
                            Icon(Icons.Default.Key, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Host: Publish Room ID & Password (Auto-LIVE)", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            color = CarbonSurface,
                            border = BorderStroke(1.dp, BorderSteel),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("share_creds_locked_${tournament.id}")
                        ) {
                            Text(
                                text = "You are Host • Room ID & Password locked until an opponent joins (${tournament.joinedCount}/${tournament.maxSlots})",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // "I Won" & "I Lost" ONLY for User Clash Squad after Room ID & Password is public. Full Map has no self-claim or public manual notice.
                if (alreadyJoined && !mySettled &&
                    tournament.supportsSelfResultSubmission &&
                    tournament.parsedStatus in listOf(TournamentStatus.UPCOMING, TournamentStatus.LIVE)
                ) {
                    if (myProofSubmitted) {
                        Surface(
                            color = (if (myClaim == "LOST") CrimsonFire else EmeraldWin).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, (if (myClaim == "LOST") CrimsonFire else EmeraldWin).copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (myClaim == "WON") "Submitted • Waiting opponent 'I Lost' for auto-payout"
                                    else "Submitted",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (myClaim == "LOST") CrimsonFire else EmeraldWin,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else if (!tournament.roomRevealed) {
                        Surface(
                            color = CarbonSurface,
                            border = BorderStroke(1.dp, BorderSteel),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Waiting for Host to publish Room ID & Password before result unlocks",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onCompleteMatch,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldWin,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("won_card_${tournament.id}")
                            ) {
                                Icon(Icons.Default.EmojiEvents, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("I Won", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onLoseMatch,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonFire.copy(alpha = 0.18f),
                                    contentColor = CrimsonFire
                                ),
                                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lost_card_${tournament.id}")
                            ) {
                                Text("I Lost", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSteel),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = color,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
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
private fun TournamentDetailDialog(
    tournament: Tournament,
    nowMs: Long,
    alreadyJoined: Boolean,
    myRegistration: Registration?,
    isCreator: Boolean,
    registrations: List<Registration>,
    roomCredentials: RoomCredentials?,
    isBusy: Boolean,
    onJoin: () -> Unit,
    onOpenHostRoomEditor: () -> Unit,
    onOpenManageSettings: () -> Unit,
    onOpenScreenshotUpload: () -> Unit,
    onOpenLoseConfirm: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tournament.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${tournament.parsedMode.displayName} • ${tournament.mapName} • ${tournament.teamType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarAmber
                )
                if (tournament.parsedMode == TournamentMode.CLASH_SQUAD || tournament.isUserCreated) {
                    val hostLabel = tournament.createdByName.ifBlank { if (isCreator) "You" else "Player" }
                    Text(
                        text = if (isCreator) "Host: $hostLabel (You)" else "Host: $hostLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalCyan,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("detail_creator_name_${tournament.id}")
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tournament.parsedMode == TournamentMode.CLASH_SQUAD) {
                    CsMatchStageStrip(
                        tournament = tournament,
                        myProofSubmitted = myRegistration?.hasSubmittedResult == true,
                        mySettled = myRegistration?.settled == true
                    )
                }
                if (tournament.isUserCreated && tournament.parsedMode == TournamentMode.CLASH_SQUAD && tournament.parsedStatus == TournamentStatus.UPCOMING) {
                    val remainingMs = tournament.remainingAutoCloseMillis(nowMs)
                    val stopped = tournament.hasParticipantAndCredentials
                    Surface(
                        color = (if (stopped) EmeraldWin else SolarAmber).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, (if (stopped) EmeraldWin else SolarAmber).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val isExpiredNow = tournament.isAutoCloseExpired(nowMs)
                        val totalSec = (remainingMs.coerceAtLeast(0L) / 1000L).toInt()
                        val mm = totalSec / 60
                        val ss = totalSec % 60
                        val text = when {
                            stopped -> "10-Min Timer Stopped • Player Joined & Room ID/Pass Shared"
                            isExpiredNow -> "Timer Finished • Closing room & refunding entry automatically."
                            tournament.joinedCount < 2L -> String.format(
                                Locale.US,
                                "Phase 1 Timer: %02d:%02d left waiting for a player to join (Auto-refund if no joiner)",
                                mm,
                                ss
                            )
                            else -> String.format(
                                Locale.US,
                                "Phase 2 Timer: Opponent joined! %02d:%02d left for Host to share Room ID & Password",
                                mm,
                                ss
                            )
                        }
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                stopped -> EmeraldWin
                                isExpiredNow -> CrimsonFire
                                else -> SolarAmber
                            },
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Match Prize Summary (Commission hidden from users; Per Kill shown on right for Full Map)
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Match Entry & Winner Prize", style = MaterialTheme.typography.titleSmall, color = SolarGold)
                            Text("• Entry Fee: ₹${tournament.entryFee}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            Text("• Winner / Booyah Prize: ₹${tournament.winningPrize}", style = MaterialTheme.typography.bodySmall, color = EmeraldWin)
                        }
                        if (tournament.parsedMode == TournamentMode.FULL_MAP && tournament.perKillReward > 0L) {
                            Surface(
                                color = CrimsonFire.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("detail_per_kill_badge_${tournament.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("PER KILL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(
                                        "₹${tournament.perKillReward}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CrimsonFire,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (tournament.parsedMode == TournamentMode.FULL_MAP) {
                    FullMapSlotSheet(
                        tournament = tournament,
                        mySlotNumber = myRegistration?.slotNumber,
                        myInGameName = myRegistration?.inGameName
                    )
                }

                if (tournament.parsedMode == TournamentMode.CLASH_SQUAD) {
                    ClashSquadSettingsCard(tournament = tournament)
                    if (isCreator && tournament.parsedStatus == TournamentStatus.UPCOMING) {
                        Button(
                            onClick = onOpenManageSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TacticalCyan.copy(alpha = 0.18f),
                                contentColor = TacticalCyan
                            ),
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_manage_settings_button")
                        ) {
                            Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Manage Room Settings / Fix Mistake", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Custom Room ID & Password (for joined players or creator)
                if (alreadyJoined || isCreator) {
                    Surface(
                        color = TacticalCyan.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Key, null, tint = TacticalCyan, modifier = Modifier.size(18.dp))
                                    Text("Custom Room Access", style = MaterialTheme.typography.titleSmall, color = TacticalCyan)
                                }
                                if (isCreator && (!tournament.isUserCreated || tournament.joinedCount >= 2L)) {
                                    TextButton(onClick = onOpenHostRoomEditor) {
                                        Text("Set Room ID/Pass", color = SolarAmber)
                                    }
                                }
                            }
                            if ((tournament.roomRevealed || isCreator) && roomCredentials != null) {
                                CopyableCredentialRow("Room ID", roomCredentials.roomId, onShowMessage)
                                CopyableCredentialRow("Room Password", roomCredentials.roomPassword, onShowMessage)
                                if (roomCredentials.note.isNotBlank()) {
                                    Text(roomCredentials.note, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            } else {
                                Text(
                                    when {
                                        isCreator && tournament.isUserCreated && tournament.joinedCount < 2L ->
                                            "Wait for an opponent to join first (${tournament.joinedCount}/${tournament.maxSlots}) before Room ID & Password unlocks."
                                        isCreator ->
                                            "Tap 'Set Room ID/Pass' to share your custom room credentials with joined players."
                                        else ->
                                            "Room ID & Password will be revealed here once shared before match start."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Match Result Submission (I Won / I Lost ONLY for User CS after reveal; Full Map is Staff manual only)
                if (alreadyJoined && myRegistration != null && tournament.parsedStatus != TournamentStatus.CANCELLED) {
                    if (!tournament.supportsSelfResultSubmission) {
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Full Map Manual Verification", style = MaterialTheme.typography.titleSmall, color = SolarAmber)
                                Text(
                                    "Full Map matches do not use 'I Won' / 'I Lost'. Staff verifies the scoreboard manually and credits Kills + Booyah coins.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        val victoryBitmap = remember(myRegistration.winningScreenshotBase64) {
                            decodeQrBase64(myRegistration.winningScreenshotBase64)
                        }
                        val historyBitmap = remember(myRegistration.historyScreenshotBase64) {
                            decodeQrBase64(myRegistration.historyScreenshotBase64)
                        }
                        Surface(
                            color = (if (tournament.resultDisputed) CrimsonFire else EmeraldWin).copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, (if (tournament.resultDisputed) CrimsonFire else EmeraldWin).copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(
                                            imageVector = if (tournament.resultDisputed) Icons.Default.Warning else Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = if (tournament.resultDisputed) CrimsonFire else EmeraldWin,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (tournament.resultDisputed) "Match Disputed (10-Min Review)" else "Match Result (I Won / I Lost)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (tournament.resultDisputed) CrimsonFire else EmeraldWin
                                        )
                                    }
                                    if (myRegistration.hasSubmittedResult && !myRegistration.settled) {
                                        StatusBadge("Submitted", EmeraldWin)
                                    }
                                }
                                if (tournament.resultDisputed) {
                                    Text(
                                        "DISPUTE: Both claimed 'I Won' — Staff checking proofs (Result in 10 mins). Fake claim = Permanent BAN + Wallet Penalty!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonFire
                                    )
                                } else {
                                    Text(
                                        if (myRegistration.settled) "Match settled (₹${myRegistration.totalPayout} credited)."
                                        else if (myRegistration.hasSubmittedResult) "Submitted"
                                        else if (!tournament.roomRevealed) "Host must share Room ID & Password first before submitting I Won / I Lost."
                                        else "After match ends: Winner taps 'I Won' & uploads 2 proofs; Loser taps 'I Lost' -> prize auto-credits & moves to Completed! Fake Win claims = BAN + Wallet Penalty.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (myRegistration.hasSubmittedResult && !myRegistration.settled) EmeraldWin else TextSecondary
                                    )
                                }
                                if (victoryBitmap != null || historyBitmap != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        victoryBitmap?.let { bmp ->
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = "In-Game Victory Proof",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(92.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        }
                                        historyBitmap?.let { bmp ->
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = "Game History Proof",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(92.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        }
                                    }
                                }
                                if (tournament.roomRevealed && !myRegistration.settled && !myRegistration.hasSubmittedResult) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onOpenScreenshotUpload,
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("detail_upload_screenshot_button")
                                        ) {
                                            Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("I Won", fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = onOpenLoseConfirm,
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CrimsonFire.copy(alpha = 0.2f),
                                                contentColor = CrimsonFire
                                            ),
                                            border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("detail_lose_match_button")
                                        ) {
                                            Text("I Lost", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (tournament.rulesSummary.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Match Rules", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(tournament.rulesSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }

                if (tournament.parsedMode != TournamentMode.FULL_MAP) {
                    HorizontalDivider(color = BorderSteel)
                    // Privacy-preserving Clash Squad room slots info (no other player PII or payouts revealed)
                    Text(
                        text = "Room Slots & Privacy (${tournament.joinedCount}/${tournament.maxSlots})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderSteel),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_roster_notice")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${tournament.joinedCount}/${tournament.maxSlots} Slots Filled • Other players' IGN, UID & match history are kept private.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            if (myRegistration != null) {
                                Text(
                                    text = "Your Slot #${myRegistration.slotNumber} • Paid: ₹${myRegistration.entryPaid}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TacticalCyan
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!alreadyJoined && tournament.parsedStatus == TournamentStatus.UPCOMING && tournament.seatsLeft > 0) {
                Button(
                    onClick = onJoin,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg)
                ) {
                    Text("Join • ₹${tournament.entryFee}", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
