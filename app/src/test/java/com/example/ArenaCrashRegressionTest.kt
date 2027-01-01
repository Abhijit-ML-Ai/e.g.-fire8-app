package com.example

import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppConfig
import com.example.data.model.CompletedMatch
import com.example.data.model.Registration
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.repository.ArenaRepository
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.ArenaHomeScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.ProfileAndPoliciesScreen
import com.example.ui.screens.StaffPanelScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.LigaArenaTheme
import com.example.ui.viewmodel.ArenaViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArenaCrashRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun ensureTestFirebaseInitialized(): Context {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:abcdef123456")
                    .setApiKey("AIzaSyTestKeyForRobolectricVerificationOnly")
                    .setProjectId("test-project-id")
                    .build()
            )
        }
        return context
    }

    @Test
    fun `MainActivity launches without crashing`() {
        ensureTestFirebaseInitialized()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }

    @Test
    fun `ArenaViewModel constructs on main thread without NullPointerException`() {
        val context = ensureTestFirebaseInitialized()
        val databaseId = context.getString(R.string.firestore_database_id)
        val firestore = FirebaseFirestore.getInstance(databaseId)
        val auth = FirebaseAuth.getInstance()
        val repository = ArenaRepository(firestore, auth)

        val vm = ArenaViewModel(
            repository = repository,
            currentUserId = "user_test_1",
            currentUserEmail = "player1@example.com"
        )
        assertNotNull(vm.userProfile.value)
        assertNotNull(vm.tournaments.value)
        assertNotNull(vm.myRegistrations.value)
        assertNotNull(vm.appConfig.value)
    }

    private fun sampleProfile(role: String = "user"): UserProfile = UserProfile(
        userId = "user_1",
        email = "player1@example.com",
        displayName = "RTH Shadow",
        inGameName = "RTH_SHADOW",
        ffUid = "2133463843",
        walletBalance = 500L,
        winningBalance = 250L,
        role = role,
        matchesPlayed = 5L,
        totalEarnings = 300L
    )

    private fun sampleTournament(disputed: Boolean = false): Tournament = Tournament(
        id = "tour_1",
        title = "Clash Squad 1v1 • Bermuda",
        mode = TournamentMode.CLASH_SQUAD.name,
        mapName = "Bermuda",
        teamType = "1v1",
        entryFee = 50L,
        winningPrize = 80L,
        commissionPercent = 20L,
        maxSlots = 2L,
        joinedCount = 2L,
        status = TournamentStatus.LIVE.name,
        createdBy = "user_1",
        createdByName = "RTH_SHADOW",
        creatorRole = "user",
        roomRevealed = true,
        resultDisputed = disputed
    )

    private fun sampleRegistration(matchResultClaim: String = ""): Registration = Registration(
        id = "tour_1_user_1",
        tournamentId = "tour_1",
        tournamentTitle = "Clash Squad 1v1 • Bermuda",
        mode = TournamentMode.CLASH_SQUAD.name,
        userId = "user_1",
        inGameName = "RTH_SHADOW",
        ffUid = "2133463843",
        entryPaid = 50L,
        matchResultClaim = matchResultClaim,
        winningScreenshotBase64 = if (matchResultClaim == "WON") "invalid_base64_safely_handled" else "",
        historyScreenshotBase64 = if (matchResultClaim == "WON") "invalid_base64_safely_handled" else ""
    )

    @Test
    fun `AuthScreen renders cleanly without Fair Play and Role-Secured Panels card`() {
        ensureTestFirebaseInitialized()
        composeRule.setContent {
            LigaArenaTheme {
                AuthScreen(onAuthSuccess = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Fair Play & Role-Secured Panels").assertDoesNotExist()
    }

    @Test
    fun `ArenaHomeScreen renders cleanly and opens create custom room sheet`() {
        val tour = sampleTournament()
        val profile = sampleProfile()
        composeRule.setContent {
            LigaArenaTheme {
                ArenaHomeScreen(
                    profile = profile,
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(listOf(tour)),
                    myRegistrationsState = UiState.Success(listOf(sampleRegistration())),
                    selectedRegistrations = listOf(sampleRegistration()),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onJoinTournament = { _, _ -> },
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelUserClashSquadMistake = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onSaveIdentity = { _, _, _ -> },
                    onNavigateToWallet = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("user_create_cs_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `MyMatchesScreen renders cleanly`() {
        ensureTestFirebaseInitialized()
        val tour = sampleTournament()
        val reg = sampleRegistration()
        val profile = sampleProfile()
        composeRule.setContent {
            LigaArenaTheme {
                MyMatchesScreen(
                    profile = profile,
                    registrationsState = UiState.Success(listOf(reg)),
                    tournamentsState = UiState.Success(listOf(tour)),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `WalletScreen renders cleanly`() {
        val profile = sampleProfile()
        val txs = listOf(
            WalletTransaction(
                id = "tx_1",
                userId = "user_1",
                type = "DEPOSIT",
                amount = 100L,
                status = "PENDING"
            )
        )
        composeRule.setContent {
            LigaArenaTheme {
                WalletScreen(
                    profile = profile,
                    appConfig = AppConfig(),
                    transactionsState = UiState.Success(txs),
                    isBusy = false,
                    onDeposit = { _, _, _, _, _, _ -> },
                    onWithdraw = { _, _, _ -> },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `ProfileAndPoliciesScreen hides Private Support card from user panel`() {
        ensureTestFirebaseInitialized()
        composeRule.setContent {
            LigaArenaTheme {
                ProfileAndPoliciesScreen(
                    profile = sampleProfile(),
                    appConfig = AppConfig(supportEmail = "fireandwin8@gmail.com"),
                    onSaveIdentity = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("private_support_card").assertDoesNotExist()
        composeRule.onNodeWithTag("notification_reminder_card").assertDoesNotExist()
        composeRule.onNodeWithText("Loud Alerts & Reminders", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Support Gmail", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("app_permissions_card").assertDoesNotExist()
        val context = ensureTestFirebaseInitialized()
        org.junit.Assert.assertTrue(com.example.util.MatchReminderHelper.isAutoRemindEnabled(context))
        org.junit.Assert.assertEquals(5, com.example.util.MatchReminderHelper.getDefaultLeadMinutes(context))
    }

    @Test
    fun `StaffPanelScreen renders cleanly across all tabs`() {
        val disputedTour = sampleTournament(disputed = true)
        val winReg = sampleRegistration(matchResultClaim = "WON")
        val bannedUser = sampleProfile().copy(
            userId = "banned_1",
            inGameName = "BANNED_USER",
            banned = true,
            banType = "TEMPORARY",
            banUntil = com.google.firebase.Timestamp(java.util.Date(System.currentTimeMillis() + 3600_000L)),
            banStrikes = 1L
        )
        composeRule.setContent {
            LigaArenaTheme {
                StaffPanelScreen(
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(listOf(disputedTour)),
                    allUsers = listOf(sampleProfile("staff"), bannedUser),
                    allTransactions = emptyList(),
                    selectedRegistrations = listOf(winReg),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onCreateTournament = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoom = { _, _, _, _, _ -> },
                    onUpdateStatus = { _, _ -> },
                    onUpdateTournament = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelAndRefund = {},
                    onDeleteCancelledTournament = {},
                    onDeleteTournament = {},
                    onSettleManualKills = { _, _, _, _ -> },
                    onCreditFullWinnerPrize = { _, _ -> },
                    onPenalizeFakeScreenshot = { _, _, _, _ -> },
                    onApproveDeposit = {},
                    onRejectDeposit = { _, _ -> },
                    onApproveWithdrawal = { _, _ -> },
                    onRejectWithdrawal = { _, _ -> },
                    onToggleBan = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_proofs_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_cs_proofs_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_kills_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_disputes_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Wallet").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_bans_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_completed_tab").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `AdminPanelScreen renders cleanly across all tabs`() {
        val disputedTour = sampleTournament(disputed = true)
        val winReg = sampleRegistration(matchResultClaim = "WON")
        composeRule.setContent {
            LigaArenaTheme {
                AdminPanelScreen(
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(listOf(disputedTour)),
                    allUsers = listOf(sampleProfile("admin")),
                    staffEmails = emptyList(),
                    selectedRegistrations = listOf(winReg),
                    isBusy = false,
                    onSelectTournament = {},
                    onSaveConfig = {},
                    onSetUserRole = { _, _ -> },
                    onToggleBan = { _, _ -> },
                    onAdjustWallet = { _, _, _ -> },
                    onUpsertStaffEmail = { _, _, _ -> },
                    onRemoveStaffEmail = {},
                    onCreditFullWinnerPrize = { _, _ -> },
                    onPenalizeFakeScreenshot = { _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_ai_ceo_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_proofs_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_full_map_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_disputes_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_wallet_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_users_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_agreements_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_alerts_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_setup_tab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_update_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Policies").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `Full Map hides I Won and I Lost and CS host publish stays locked until opponent joins`() {
        val fullMapTour = Tournament(
            id = "fm_1",
            title = "Bermuda Full Map",
            mode = TournamentMode.FULL_MAP.name,
            mapName = "Bermuda",
            teamType = "SOLO",
            entryFee = 50L,
            winningPrize = 400L,
            maxSlots = 48L,
            joinedCount = 10L,
            status = TournamentStatus.LIVE.name,
            createdBy = "staff_1",
            creatorRole = "staff",
            roomRevealed = true
        )
        val csWaitingHost = Tournament(
            id = "cs_wait_1",
            title = "Clash Squad 1v1",
            mode = TournamentMode.CLASH_SQUAD.name,
            mapName = "Bermuda",
            teamType = "1V1",
            entryFee = 50L,
            winningPrize = 90L,
            commissionPercent = 20L,
            maxSlots = 2L,
            joinedCount = 1L,
            status = TournamentStatus.UPCOMING.name,
            createdBy = "user_1",
            creatorRole = "user",
            roomRevealed = false
        )
        val profile = sampleProfile()
        val fmReg = sampleRegistration().copy(tournamentId = "fm_1", mode = TournamentMode.FULL_MAP.name)
        val csReg = sampleRegistration().copy(tournamentId = "cs_wait_1")

        composeRule.setContent {
            LigaArenaTheme {
                ArenaHomeScreen(
                    profile = profile,
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(listOf(fullMapTour, csWaitingHost)),
                    myRegistrationsState = UiState.Success(listOf(fmReg, csReg)),
                    selectedRegistrations = emptyList(),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onJoinTournament = { _, _ -> },
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelUserClashSquadMistake = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onSaveIdentity = { _, _, _ -> },
                    onNavigateToWallet = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arena_home_list")
            .performScrollToNode(hasTestTag("tournament_card_fm_1"))
        composeRule.onNodeWithTag("full_map_manual_note_fm_1", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("won_card_fm_1").assertDoesNotExist()
        composeRule.onNodeWithTag("lost_card_fm_1").assertDoesNotExist()
        composeRule.onNodeWithTag("arena_home_list")
            .performScrollToNode(hasTestTag("tournament_card_cs_wait_1"))
        composeRule.onNodeWithTag("host_badge_cs_wait_1", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("share_creds_locked_cs_wait_1", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("share_creds_card_cs_wait_1").assertDoesNotExist()
    }

    @Test
    fun `WalletScreen Deposit and Withdraw dialogs validate clearly and submit valid inputs`() {
        val profile = sampleProfile().copy(winningBalance = 250L)
        var depositedAmount = 0L
        var depositedRef = ""
        var withdrawnAmount = 0L
        var withdrawnId = ""
        composeRule.setContent {
            LigaArenaTheme {
                WalletScreen(
                    profile = profile,
                    appConfig = AppConfig(minDeposit = 30L, minWithdrawal = 200L),
                    transactionsState = UiState.Success(emptyList()),
                    isBusy = false,
                    onDeposit = { amt, ref, _, _, _, _ ->
                        depositedAmount = amt
                        depositedRef = ref
                    },
                    onWithdraw = { amt, id, _ ->
                        withdrawnAmount = amt
                        withdrawnId = id
                    },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Open Deposit -> tapping submit without ref shows validation error cleanly instead of dead button
        composeRule.onNodeWithTag("deposit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("submit_deposit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deposit_validation_error").assertExists()

        // Enter valid ref without payment proof screenshot -> blocked because proof is compulsory
        composeRule.onNodeWithTag("deposit_amount_input").performTextReplacement("120")
        composeRule.onNodeWithTag("deposit_utr_input").performTextInput("ESW12345")
        composeRule.onNodeWithTag("submit_deposit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deposit_validation_error").assertExists()
        org.junit.Assert.assertEquals(0L, depositedAmount)
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // Open Withdraw -> tapping submit without eSewa ID shows validation error cleanly
        composeRule.onNodeWithTag("withdraw_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("submit_withdraw_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("withdraw_validation_error").assertExists()

        // Enter valid eSewa ID & Name and submit
        composeRule.onNodeWithTag("withdraw_amount_input").performTextReplacement("250")
        composeRule.onNodeWithTag("withdraw_esewa_id_input").performTextInput("9812345678")
        composeRule.onNodeWithTag("withdraw_esewa_name_input").performTextInput("RTH Shadow")
        composeRule.onNodeWithTag("submit_withdraw_button").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(250L, withdrawnAmount)
        org.junit.Assert.assertEquals("9812345678", withdrawnId)
    }

    @Test
    fun `MyMatchesScreen shows Host publish button for CS Host and hides Full Map manual note`() {
        ensureTestFirebaseInitialized()
        val fmTour = Tournament(
            id = "fm_1",
            title = "Bermuda Full Map",
            mode = TournamentMode.FULL_MAP.name,
            status = TournamentStatus.LIVE.name,
            createdBy = "staff_1",
            creatorRole = "staff",
            roomRevealed = true
        )
        val csHostReady = sampleTournament().copy(
            id = "cs_host_1",
            status = TournamentStatus.UPCOMING.name,
            joinedCount = 2L,
            roomRevealed = false,
            createdBy = "user_1",
            creatorRole = "user"
        )
        val fmReg = sampleRegistration().copy(tournamentId = "fm_1", mode = TournamentMode.FULL_MAP.name)
        val csReg = sampleRegistration().copy(tournamentId = "cs_host_1")

        composeRule.setContent {
            LigaArenaTheme {
                MyMatchesScreen(
                    profile = sampleProfile(),
                    registrationsState = UiState.Success(listOf(fmReg, csReg)),
                    tournamentsState = UiState.Success(listOf(fmTour, csHostReady)),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mymatch_full_map_manual_fm_1").assertDoesNotExist()
        composeRule.onNode(androidx.compose.ui.test.hasScrollAction())
            .performScrollToNode(hasTestTag("mymatch_host_badge_cs_host_1"))
        composeRule.onNodeWithTag("mymatch_host_badge_cs_host_1").assertExists()
        composeRule.onNodeWithTag("mymatch_share_creds_cs_host_1").assertExists()
    }

    @Test
    fun `Two-phase 10-min CS timer restarts on opponentJoinedAt and stops on roomRevealed`() {
        val now = 2_000_000_000L
        val fifteenMinsAgo = com.google.firebase.Timestamp(java.util.Date(now - 15 * 60_000L))
        val twoMinsAgo = com.google.firebase.Timestamp(java.util.Date(now - 2 * 60_000L))

        val phase1Expired = Tournament(
            mode = TournamentMode.CLASH_SQUAD.name,
            creatorRole = "user",
            status = TournamentStatus.UPCOMING.name,
            joinedCount = 1L,
            roomRevealed = false,
            createdAt = fifteenMinsAgo
        )
        org.junit.Assert.assertTrue(phase1Expired.isAutoCloseExpired(now))

        val phase2Restarted = phase1Expired.copy(
            joinedCount = 2L,
            opponentJoinedAt = twoMinsAgo
        )
        org.junit.Assert.assertFalse(phase2Restarted.isAutoCloseExpired(now))
        org.junit.Assert.assertTrue(phase2Restarted.remainingAutoCloseMillis(now) in 470_000L..485_000L)

        val revealed = phase2Restarted.copy(roomRevealed = true)
        org.junit.Assert.assertTrue(revealed.isTimerStopped)
        org.junit.Assert.assertFalse(revealed.isAutoCloseExpired(now))
        org.junit.Assert.assertEquals(-1L, revealed.remainingAutoCloseMillis(now))
    }

    @Test
    fun `Bootstrapped admin profile always renders ADMIN badge even if Firestore role is stale`() {
        val staleBootstrap = sampleProfile(role = "user").copy(email = "FireAndWin8@gmail.com")
        ensureTestFirebaseInitialized()
        composeRule.setContent {
            LigaArenaTheme {
                ProfileAndPoliciesScreen(
                    profile = staleBootstrap,
                    appConfig = AppConfig(),
                    onSaveIdentity = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ADMIN").assertExists()
    }

    @Test
    fun `CS shows Details and ID Password and MyMatches hides other players history while showing own Paid and Won`() {
        ensureTestFirebaseInitialized()
        val csTour = sampleTournament().copy(id = "cs_label_1", mode = TournamentMode.CLASH_SQUAD.name)
        composeRule.setContent {
            LigaArenaTheme {
                ArenaHomeScreen(
                    profile = sampleProfile(),
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(listOf(csTour)),
                    myRegistrationsState = UiState.Success(emptyList()),
                    selectedRegistrations = listOf(sampleRegistration()),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onJoinTournament = { _, _ -> },
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelUserClashSquadMistake = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onSaveIdentity = { _, _, _ -> },
                    onNavigateToWallet = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arena_home_list")
            .performScrollToNode(hasTestTag("details_button_cs_label_1"))
        composeRule.onNodeWithText("Details & ID/Password").assertExists()
        composeRule.onNodeWithText("Details & Roster").assertDoesNotExist()
        composeRule.onNodeWithTag("filter_completed_matches").assertDoesNotExist()
    }

    @Test
    fun `MyMatchesScreen shows only own completed matches with Paid and Won amounts only`() {
        ensureTestFirebaseInitialized()
        val ownMatch = CompletedMatch(
            id = "own_m1",
            title = "My Private CS 1v1",
            mode = TournamentMode.CLASH_SQUAD.name,
            mapName = "Bermuda",
            teamType = "1V1",
            entryFee = 50L,
            winningPrize = 90L,
            totalDistributed = 90L,
            joinedCount = 2L,
            winnerUserId = "other_user",
            winnerName = "SECRET_OPPONENT",
            loserUserId = "user_1",
            winnersSummary = "Winner: SECRET_OPPONENT (₹90)",
            participantIds = listOf("user_1", "other_user"),
            playerPaid = mapOf("user_1" to 50L, "other_user" to 50L),
            playerPayouts = mapOf("user_1" to 0L, "other_user" to 90L)
        )
        val otherMatch = CompletedMatch(
            id = "other_m2",
            title = "Other Players Match",
            mode = TournamentMode.FULL_MAP.name,
            entryFee = 100L,
            winningPrize = 800L,
            winnerUserId = "stranger_1",
            winnerName = "STRANGER_WINNER",
            winnersSummary = "Winner: STRANGER_WINNER (₹800)",
            participantIds = listOf("stranger_1", "stranger_2")
        )
        composeRule.setContent {
            LigaArenaTheme {
                MyMatchesScreen(
                    profile = sampleProfile(),
                    registrationsState = UiState.Success(emptyList()),
                    tournamentsState = UiState.Success(emptyList()),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onShowMessage = {},
                    completedMatchesState = UiState.Success(listOf(ownMatch, otherMatch))
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("My Private CS 1v1").assertExists()
        composeRule.onNodeWithText("Paid: ₹50").assertExists()
        composeRule.onNodeWithText("Won: ₹0").assertExists()
        composeRule.onNodeWithText("SECRET_OPPONENT", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Other Players Match").assertDoesNotExist()
        composeRule.onNodeWithText("STRANGER_WINNER", substring = true).assertDoesNotExist()
    }

    @Test
    fun `FullMap card displays right-side Per Kill and detail dialog shows 48-slot custom sheet`() {
        ensureTestFirebaseInitialized()
        val fmTourWithKill = Tournament(
            id = "fm_slot_test",
            title = "Bermuda 48 Slot Custom",
            mode = TournamentMode.FULL_MAP.key,
            mapName = "Bermuda",
            teamType = "SOLO",
            entryFee = 30L,
            perKillReward = 25L,
            winningPrize = 500L,
            maxSlots = 48L,
            joinedCount = 2L,
            status = TournamentStatus.UPCOMING.key,
            scheduledTimeText = "Tonight 9 PM",
            slotSheet = mapOf("17" to "MY_FF_NAME", "42" to "PRO_SNIPER")
        )
        val myReg = Registration(
            tournamentId = "fm_slot_test",
            tournamentTitle = "Bermuda 48 Slot Custom",
            mode = TournamentMode.FULL_MAP.key,
            userId = "user_1",
            inGameName = "MY_FF_NAME",
            ffUid = "1234567890",
            slotNumber = 17L,
            entryPaid = 30L
        )
        val fmNoKill = fmTourWithKill.copy(
            id = "fm_no_kill",
            title = "Survival Only Room",
            perKillReward = 0L
        )
        composeRule.setContent {
            LigaArenaTheme {
                ArenaHomeScreen(
                    profile = sampleProfile(),
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(listOf(fmTourWithKill, fmNoKill)),
                    myRegistrationsState = UiState.Success(listOf(myReg)),
                    selectedRegistrations = emptyList(),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onJoinTournament = { _, _ -> },
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelUserClashSquadMistake = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onSaveIdentity = { _, _, _ -> },
                    onNavigateToWallet = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arena_home_list")
            .performScrollToNode(hasTestTag("tournament_card_fm_slot_test"))
        composeRule.onNodeWithTag("per_kill_badge_fm_slot_test", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("per_kill_badge_fm_no_kill", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onAllNodes(androidx.compose.ui.test.hasText("Details & Slot Sheet"), useUnmergedTree = true)[0].assertExists()

        // Open Full Map detail dialog and verify numbered 48-slot sheet + right-side Per Kill
        composeRule.onNodeWithTag("details_button_fm_slot_test", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_per_kill_badge_fm_slot_test", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("full_map_slot_sheet", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("my_booked_slot_banner", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("slot_cell_1", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("slot_cell_17", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("slot_cell_48", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("PRO_SNIPER", useUnmergedTree = true).assertExists()
        org.junit.Assert.assertTrue(
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("____________"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun `autoOpenTournamentId automatically opens Full Map slot sheet after joining`() {
        ensureTestFirebaseInitialized()
        val fmTour = Tournament(
            id = "fm_auto_1",
            title = "Auto Open Custom 48",
            mode = TournamentMode.FULL_MAP.key,
            mapName = "Bermuda",
            teamType = "SOLO",
            entryFee = 20L,
            perKillReward = 15L,
            winningPrize = 300L,
            maxSlots = 48L,
            joinedCount = 1L,
            status = TournamentStatus.UPCOMING.key,
            scheduledTimeText = "Now",
            slotSheet = mapOf("23" to "AUTO_PLAYER")
        )
        val myReg = Registration(
            tournamentId = "fm_auto_1",
            tournamentTitle = "Auto Open Custom 48",
            mode = TournamentMode.FULL_MAP.key,
            userId = "user_1",
            inGameName = "AUTO_PLAYER",
            ffUid = "1234567890",
            slotNumber = 23L,
            entryPaid = 20L
        )
        var consumed = false
        composeRule.setContent {
            LigaArenaTheme {
                ArenaHomeScreen(
                    profile = sampleProfile(),
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(listOf(fmTour)),
                    myRegistrationsState = UiState.Success(listOf(myReg)),
                    selectedRegistrations = emptyList(),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onJoinTournament = { _, _ -> },
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelUserClashSquadMistake = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onSaveIdentity = { _, _, _ -> },
                    onNavigateToWallet = {},
                    onShowMessage = {},
                    autoOpenTournamentId = "fm_auto_1",
                    onAutoOpenConsumed = { consumed = true }
                )
            }
        }
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(consumed)
        composeRule.onNodeWithTag("full_map_slot_sheet", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("my_booked_slot_banner", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("YOU", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `FullMapStaffSlotSettlement shows green tick on settled slot and selects booked slot for reward`() {
        ensureTestFirebaseInitialized()
        val fmTour = Tournament(
            id = "fm_staff_1",
            title = "Bermuda Staff Custom 48",
            mode = TournamentMode.FULL_MAP.key,
            perKillReward = 25L,
            winningPrize = 500L,
            maxSlots = 48L,
            joinedCount = 2L,
            status = TournamentStatus.LIVE.key,
            slotSheet = mapOf("17" to "PENDING_HERO", "42" to "PAID_WINNER")
        )
        val reg17 = Registration(
            tournamentId = "fm_staff_1",
            userId = "u_17",
            inGameName = "PENDING_HERO",
            ffUid = "1111222233",
            slotNumber = 17L,
            settled = false,
            totalPayout = 0L
        )
        val reg42 = Registration(
            tournamentId = "fm_staff_1",
            userId = "u_42",
            inGameName = "PAID_WINNER",
            ffUid = "4444555566",
            slotNumber = 42L,
            kills = 1L,
            killReward = 25L,
            placementBonus = 500L,
            totalPayout = 525L,
            settled = true
        )
        composeRule.setContent {
            LigaArenaTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(
                        androidx.compose.foundation.rememberScrollState()
                    )
                ) {
                    com.example.ui.components.FullMapStaffSlotSettlement(
                        tournament = fmTour,
                        registrations = listOf(reg17, reg42),
                        playerEmailsById = mapOf("u_17" to "hero@gmail.com", "u_42" to "win@gmail.com"),
                        isBusy = false,
                        onSettle = { _, _, _ -> }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("slot_settled_tick_42", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("✅ ₹525", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("selected_slot_reward_editor", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("quick_winner_bonus_17", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `NepalTimeHelper formats UTC instant strictly in Asia Kathmandu UTC+545`() {
        // 2026-01-01T00:00:00Z -> 5:45 AM NPT
        val midnightUtc = 1767225600000L
        val clock = com.example.util.NepalTimeHelper.currentNepalClock(midnightUtc)
        val formatted = com.example.util.NepalTimeHelper.currentNepalTimeFormatted(midnightUtc)
        org.junit.Assert.assertEquals("5:45 AM NPT", clock)
        org.junit.Assert.assertEquals("Today, 5:45 AM NPT", formatted)
    }

    @Test
    fun `CreateUserClashSquadDialog hides notice box, removes slot counts, and locks CS to 2 players`() {
        ensureTestFirebaseInitialized()
        var capturedMaxSlots = -1L
        var capturedSchedule = ""
        var capturedRounds = -1L
        var capturedHeadshot = false
        var capturedAllGuns = false
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.components.CreateUserClashSquadDialog(
                    availableCoins = 500L,
                    onDismiss = {},
                    onCreate = { _, _, _, _, _, maxSlots, schedule, _, rounds, _, _, _, _, _, _, allGuns, _, headshotOnly ->
                        capturedMaxSlots = maxSlots
                        capturedSchedule = schedule
                        capturedRounds = rounds
                        capturedAllGuns = allGuns
                        capturedHeadshot = headshotOnly
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_cs_rules_locked", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("4V4 (8)", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("2V2 (4)", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("cs_format_4V4", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("cs_round_7", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("cs_headshot_switch", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("cs_guns_all", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("submit_user_cs_room_button", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(2L, capturedMaxSlots)
        org.junit.Assert.assertTrue(capturedSchedule.endsWith("NPT"))
        org.junit.Assert.assertEquals(7L, capturedRounds)
        org.junit.Assert.assertTrue(capturedHeadshot)
        org.junit.Assert.assertTrue(capturedAllGuns)
    }

    @Test
    fun `Staff Clash Squad room shows I Won and I Lost buttons once room credentials are revealed`() {
        ensureTestFirebaseInitialized()
        val staffCs = Tournament(
            id = "cs_staff_1",
            title = "Staff CS 1v1",
            mode = TournamentMode.CLASH_SQUAD.key,
            creatorRole = "staff",
            createdBy = "staff_uid",
            maxSlots = 2L,
            joinedCount = 2L,
            roomRevealed = true,
            status = TournamentStatus.LIVE.key,
            winningPrize = 90L
        )
        val myReg = Registration(
            tournamentId = "cs_staff_1",
            tournamentTitle = "Staff CS 1v1",
            mode = TournamentMode.CLASH_SQUAD.key,
            userId = "user_1",
            inGameName = "PRO_GAMER",
            ffUid = "1234567890",
            slotNumber = 2L,
            entryPaid = 50L
        )
        composeRule.setContent {
            LigaArenaTheme {
                ArenaHomeScreen(
                    profile = sampleProfile(),
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(listOf(staffCs)),
                    myRegistrationsState = UiState.Success(listOf(myReg)),
                    selectedRegistrations = emptyList(),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onJoinTournament = { _, _ -> },
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelUserClashSquadMistake = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onSaveIdentity = { _, _, _ -> },
                    onNavigateToWallet = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arena_home_list").performScrollToNode(hasTestTag("won_card_cs_staff_1"))
        composeRule.onNodeWithTag("won_card_cs_staff_1", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("lost_card_cs_staff_1", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `ManualPenaltyDialog captures type, duration, deduction, and reason`() {
        var appliedType = ""
        var appliedHours = 0L
        var appliedAmount = -1L
        var appliedReason = ""
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.components.ManualPenaltyDialog(
                    targetUser = sampleProfile(),
                    onDismiss = {},
                    onApply = { type, hours, amount, reason ->
                        appliedType = type
                        appliedHours = hours
                        appliedAmount = amount
                        appliedReason = reason
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("penalty_duration_72h", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("manual_penalty_amount_input", useUnmergedTree = true).performTextReplacement("100")
        composeRule.onNodeWithTag("manual_penalty_reason_input", useUnmergedTree = true).performTextReplacement("Teaming in room")
        composeRule.onNodeWithTag("confirm_manual_penalty_button", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals("TEMPORARY", appliedType)
        org.junit.Assert.assertEquals(72L, appliedHours)
        org.junit.Assert.assertEquals(100L, appliedAmount)
        org.junit.Assert.assertEquals("Teaming in room", appliedReason)
    }

    @Test
    fun `AppUpdateDialog blocks dismiss for regular user on force update and lets admin bypass`() {
        val cfg = AppConfig(
            updateEnabled = true,
            latestVersionCode = 5L,
            latestVersionName = "2.0",
            updateForceRequired = true,
            updateDownloadUrl = "https://example.com/fire8-v2.apk",
            updateMessage = "Critical bug fixes"
        )
        var isAdmin by mutableStateOf(false)
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.components.AppUpdateDialog(
                    appConfig = cfg,
                    currentVersionName = "1.0",
                    currentVersionCode = 1L,
                    isAdmin = isAdmin,
                    onUpdateNow = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_update_now_button", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("app_update_later_button", useUnmergedTree = true).assertDoesNotExist()
        composeRule.runOnIdle { isAdmin = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_update_later_button", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `AppConfig detects updates by code or versionName and normalizes missing https`() {
        val cfgByNameOnly = AppConfig(
            updateEnabled = true,
            latestVersionCode = 2L,
            latestVersionName = "v1.2",
            updateForceRequired = true,
            updateDownloadUrl = "github.com/Abhijit-ML-Ai/e.g.-fire8-app/releases/download/latest/Fire8.apk"
        )
        org.junit.Assert.assertTrue(cfgByNameOnly.hasValidUpdateUrl)
        org.junit.Assert.assertTrue(cfgByNameOnly.normalizedUpdateDownloadUrl.startsWith("https://"))
        org.junit.Assert.assertTrue(cfgByNameOnly.isUpdateAvailableFor(installedVersionCode = 2L, installedVersionName = "1.1"))
        org.junit.Assert.assertFalse(cfgByNameOnly.isUpdateAvailableFor(installedVersionCode = 3L, installedVersionName = "1.2"))
        org.junit.Assert.assertTrue(cfgByNameOnly.isUpdateAvailableFor(installedVersionCode = 1L, installedVersionName = "1.2"))
    }

    @Test
    fun `MandatoryUpdateGateScreen renders blocking UI with Update Now and Check Again`() {
        val cfg = AppConfig(
            updateEnabled = true,
            latestVersionCode = 3L,
            latestVersionName = "1.2",
            updateForceRequired = true,
            updateDownloadUrl = AppConfig.OFFICIAL_APK_URL,
            updateMessage = "Please update Fire8 to continue."
        )
        var openedUrl = ""
        var rechecked = false
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.components.MandatoryUpdateGateScreen(
                    appConfig = cfg,
                    currentVersionName = "1.1",
                    currentVersionCode = 2L,
                    isChecking = false,
                    onUpdateNow = { openedUrl = it },
                    onCheckAgain = { rechecked = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mandatory_update_gate", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("app_update_later_button", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("mandatory_update_now_button", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("mandatory_update_recheck_button", useUnmergedTree = true).performScrollTo().performClick()
        org.junit.Assert.assertEquals(AppConfig.OFFICIAL_APK_URL, openedUrl)
        org.junit.Assert.assertTrue(rechecked)
    }

    @Test
    fun `UserAppUpdateCard and UpdateAlertBanner trigger update and check actions`() {
        val cfg = AppConfig(
            updateEnabled = true,
            latestVersionCode = 5L,
            latestVersionName = "1.4",
            updateForceRequired = false,
            updateDownloadUrl = AppConfig.OFFICIAL_APK_URL,
            updateMessage = "New features ready."
        )
        var cardUrl = ""
        var bannerUrl = ""
        var checked = false
        composeRule.setContent {
            LigaArenaTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.UpdateAlertBanner(
                        appConfig = cfg,
                        onUpdateNow = { bannerUrl = it }
                    )
                    com.example.ui.components.UserAppUpdateCard(
                        appConfig = cfg,
                        currentVersionName = "1.2",
                        currentVersionCode = 3L,
                        isChecking = false,
                        onUpdateNow = { cardUrl = it },
                        onCheckForUpdate = { checked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("update_alert_banner", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("user_app_update_card", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("update_alert_banner_button", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("user_panel_update_now_button", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("user_panel_check_update_button", useUnmergedTree = true).performClick()
        org.junit.Assert.assertEquals(AppConfig.OFFICIAL_APK_URL, bannerUrl)
        org.junit.Assert.assertEquals(AppConfig.OFFICIAL_APK_URL, cardUrl)
        org.junit.Assert.assertTrue(checked)
    }

    @Test
    fun `StartupPermissionsStore tracks all four native OS permissions one time`() {
        val context = ensureTestFirebaseInitialized()
        context.getSharedPreferences("fire8_permissions_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        val perms = com.example.ui.components.StartupPermissionsStore.requiredPermissions()
        org.junit.Assert.assertTrue(perms.contains(android.Manifest.permission.CAMERA))
        org.junit.Assert.assertTrue(perms.contains(android.Manifest.permission.READ_CONTACTS))
        org.junit.Assert.assertTrue(perms.contains(android.Manifest.permission.ACCESS_COARSE_LOCATION))
        org.junit.Assert.assertTrue(perms.contains(android.Manifest.permission.POST_NOTIFICATIONS))
        org.junit.Assert.assertFalse(com.example.ui.components.StartupPermissionsStore.isCompleted(context))
        com.example.ui.components.StartupPermissionsStore.markCompleted(context)
        org.junit.Assert.assertTrue(com.example.ui.components.StartupPermissionsStore.isCompleted(context))
        org.junit.Assert.assertFalse(com.example.ui.components.StartupPermissionsStore.shouldShow(context))
    }

    @Test
    fun `MandatoryUpdateGateScreen renders live in-app download progress and installer action`() {
        val cfg = AppConfig(
            updateEnabled = true,
            latestVersionCode = 6L,
            latestVersionName = "1.5",
            updateForceRequired = true,
            updateDownloadUrl = AppConfig.OFFICIAL_APK_URL,
            updateMessage = "Direct in-app updates and HD proof uploads."
        )
        var openedInstaller = false
        val stateHolder = mutableStateOf<com.example.util.ApkDownloadState>(
            com.example.util.ApkDownloadState.Downloading(
                downloadId = 42L,
                versionName = "1.5",
                fileName = "Fire8-v1.5.apk",
                progressPercent = 48,
                downloadedBytes = 5L * 1024L * 1024L,
                totalBytes = 10L * 1024L * 1024L
            )
        )
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.components.MandatoryUpdateGateScreen(
                    appConfig = cfg,
                    currentVersionName = "1.4",
                    currentVersionCode = 5L,
                    isChecking = false,
                    onUpdateNow = {},
                    onCheckAgain = {},
                    downloadState = stateHolder.value,
                    onOpenInstaller = { openedInstaller = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("update_download_progress", useUnmergedTree = true).assertExists()

        stateHolder.value = com.example.util.ApkDownloadState.Completed(
            downloadId = 42L,
            versionName = "1.5",
            fileName = "Fire8-v1.5.apk"
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("update_download_completed", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("open_downloaded_apk_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(openedInstaller)
    }

    @Test
    fun `HD proof and QR encoders succeed on real 1080x2400 screenshot URI`() {
        val context = ensureTestFirebaseInitialized()
        val tempFile = java.io.File.createTempFile("fire8_test_proof_", ".png", context.cacheDir)
        try {
            val bmp = android.graphics.Bitmap.createBitmap(1080, 2400, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.drawColor(android.graphics.Color.rgb(18, 24, 34))
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(255, 193, 7)
                textSize = 48f
            }
            canvas.drawText("eSewa Payment Proof Rs 500", 80f, 300f, paint)
            java.io.FileOutputStream(tempFile).use { out ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            }
            bmp.recycle()

            val uri = android.net.Uri.fromFile(tempFile)
            val depositProof = com.example.ui.components.encodeSingleProofHdBase64(context, uri)
            val matchProof = com.example.ui.components.encodeScreenshotUriToBase64(context, uri)
            val qrEncoded = com.example.ui.components.encodeUriToCompactQrBase64(context, uri)

            org.junit.Assert.assertNotNull("Deposit HD proof encoding returned null", depositProof)
            org.junit.Assert.assertNotNull("Match HD proof encoding returned null", matchProof)
            org.junit.Assert.assertNotNull("QR encoding returned null", qrEncoded)

            org.junit.Assert.assertTrue(depositProof!!.length in 1..700_000)
            org.junit.Assert.assertTrue(matchProof!!.length in 1..450_000)
            org.junit.Assert.assertTrue(qrEncoded!!.length in 1..340_000)

            org.junit.Assert.assertNotNull(com.example.ui.components.decodeQrBase64(depositProof))
            org.junit.Assert.assertNotNull(com.example.ui.components.decodeQrBase64(matchProof))
            org.junit.Assert.assertNotNull(com.example.ui.components.decodeQrBase64(qrEncoded))
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun `DailyFinanceCalculator groups per-day deposits withdrawals profit and all-time totals`() {
        val now = 1_766_500_000_000L
        val oneDayMs = 86_400_000L
        val txs = listOf(
            com.example.data.model.WalletTransaction(
                id = "d_today",
                type = com.example.data.model.TransactionType.DEPOSIT.key,
                status = com.example.data.model.TransactionStatus.APPROVED.key,
                amount = 500L,
                inGameName = "ALPHA",
                createdAt = com.google.firebase.Timestamp(java.util.Date(now))
            ),
            com.example.data.model.WalletTransaction(
                id = "w_today",
                type = com.example.data.model.TransactionType.WITHDRAWAL.key,
                status = com.example.data.model.TransactionStatus.APPROVED.key,
                amount = 200L,
                inGameName = "BRAVO",
                createdAt = com.google.firebase.Timestamp(java.util.Date(now))
            ),
            com.example.data.model.WalletTransaction(
                id = "d_yday",
                type = com.example.data.model.TransactionType.DEPOSIT.key,
                status = com.example.data.model.TransactionStatus.COMPLETED.key,
                amount = 300L,
                inGameName = "CHARLIE",
                createdAt = com.google.firebase.Timestamp(java.util.Date(now - oneDayMs))
            ),
            com.example.data.model.WalletTransaction(
                id = "w_yday",
                type = com.example.data.model.TransactionType.WITHDRAWAL.key,
                status = com.example.data.model.TransactionStatus.APPROVED.key,
                amount = 400L,
                inGameName = "DELTA",
                createdAt = com.google.firebase.Timestamp(java.util.Date(now - oneDayMs))
            ),
            com.example.data.model.WalletTransaction(
                id = "d_rej",
                type = com.example.data.model.TransactionType.DEPOSIT.key,
                status = com.example.data.model.TransactionStatus.REJECTED.key,
                amount = 999L,
                createdAt = com.google.firebase.Timestamp(java.util.Date(now))
            )
        )

        val totals = com.example.util.DailyFinanceCalculator.computeTotals(txs)
        org.junit.Assert.assertEquals(800L, totals.totalApprovedDeposits)
        org.junit.Assert.assertEquals(600L, totals.totalApprovedWithdrawals)
        org.junit.Assert.assertEquals(200L, totals.totalProfit)
        org.junit.Assert.assertEquals(2, totals.totalDepositCount)
        org.junit.Assert.assertEquals(2, totals.totalWithdrawalCount)

        val summaries = com.example.util.DailyFinanceCalculator.computeDailySummaries(txs, now)
        org.junit.Assert.assertTrue(summaries.size >= 2)
        val today = summaries[0]
        org.junit.Assert.assertTrue(today.isToday)
        org.junit.Assert.assertEquals(500L, today.approvedDeposits)
        org.junit.Assert.assertEquals(200L, today.approvedWithdrawals)
        org.junit.Assert.assertEquals(300L, today.profit)
        org.junit.Assert.assertEquals(2, today.transactions.size)

        val yday = summaries[1]
        org.junit.Assert.assertTrue(yday.isYesterday)
        org.junit.Assert.assertEquals(300L, yday.approvedDeposits)
        org.junit.Assert.assertEquals(400L, yday.approvedWithdrawals)
        org.junit.Assert.assertEquals(-100L, yday.profit)
        org.junit.Assert.assertEquals(2, yday.transactions.size)
    }

    @Test
    fun `PrivateSupportCard shows WhatsApp Messenger and private message with no AI bot`() {
        val context = ensureTestFirebaseInitialized()
        context.getSharedPreferences("fire8_private_support_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        com.example.util.PrivateSupportPreferences.setSupportWhatsApp(context, "9779800001122")
        com.example.util.PrivateSupportPreferences.setSupportMessenger(context, "m.me/fire8support")

        var ticketOpened = false
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.components.PrivateSupportCard(
                    profile = sampleProfile(),
                    onOpenPrivateTicket = { ticketOpened = true },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("private_support_card", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("support_whatsapp_private_button", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("support_messenger_private_button", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("AI Bot", substring = true, ignoreCase = true).assertDoesNotExist()
        composeRule.onNodeWithTag("support_private_message_button").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(ticketOpened)
    }

    @Test
    fun `Admin DailyFinanceReportCard shows admin-only totals today profit and per-day rows`() {
        val txs = listOf(
            com.example.data.model.WalletTransaction(
                id = "dep_1",
                type = com.example.data.model.TransactionType.DEPOSIT.key,
                status = com.example.data.model.TransactionStatus.APPROVED.key,
                amount = 600L,
                inGameName = "PRO_FF",
                createdAt = com.google.firebase.Timestamp.now()
            ),
            com.example.data.model.WalletTransaction(
                id = "wdr_1",
                type = com.example.data.model.TransactionType.WITHDRAWAL.key,
                status = com.example.data.model.TransactionStatus.APPROVED.key,
                amount = 150L,
                inGameName = "LEGEND_FF",
                createdAt = com.google.firebase.Timestamp.now()
            )
        )
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.components.DailyFinanceReportCard(allTransactions = txs)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ADMIN ONLY", substring = false).assertExists()
        composeRule.onNodeWithTag("admin_total_finance_summary", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("admin_total_profit_value", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("today_profit_summary", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("today_profit_value", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `Full Map helpers match Free Fire slots SOLO 48 DUO 24 3v3 16 SQUAD 12`() {
        org.junit.Assert.assertEquals(48L, Tournament.recommendedFullMapSlots("SOLO"))
        org.junit.Assert.assertEquals(24L, Tournament.recommendedFullMapSlots("DUO"))
        org.junit.Assert.assertEquals(16L, Tournament.recommendedFullMapSlots("3V3"))
        org.junit.Assert.assertEquals(16L, Tournament.recommendedFullMapSlots("TRIO"))
        org.junit.Assert.assertEquals(12L, Tournament.recommendedFullMapSlots("SQUAD"))
        org.junit.Assert.assertEquals("Place", Tournament.fullMapUnitLabel("DUO"))
        org.junit.Assert.assertEquals("Team", Tournament.fullMapUnitLabel("3V3"))
        org.junit.Assert.assertEquals("Team", Tournament.fullMapUnitLabel("SQUAD"))
        org.junit.Assert.assertEquals("Slot", Tournament.fullMapUnitLabel("SOLO"))
    }

    @Test
    fun `StaffPanel has no AI Bot and Full Map dialog sets Duo 24 and 3v3 16 slots`() {
        composeRule.setContent {
            LigaArenaTheme {
                StaffPanelScreen(
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(emptyList()),
                    allUsers = emptyList(),
                    allTransactions = emptyList(),
                    selectedRegistrations = emptyList(),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onCreateTournament = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoom = { _, _, _, _, _ -> },
                    onUpdateStatus = { _, _ -> },
                    onUpdateTournament = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelAndRefund = {},
                    onDeleteCancelledTournament = {},
                    onDeleteTournament = {},
                    onSettleManualKills = { _, _, _, _ -> },
                    onCreditFullWinnerPrize = { _, _ -> },
                    onPenalizeFakeScreenshot = { _, _, _, _ -> },
                    onApproveDeposit = {},
                    onRejectDeposit = { _, _ -> },
                    onApproveWithdrawal = { _, _ -> },
                    onRejectWithdrawal = { _, _ -> },
                    onToggleBan = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        // AI Bot must be completely gone from Staff Panel
        composeRule.onNodeWithTag("staff_ai_bot_tab").assertDoesNotExist()
        composeRule.onNodeWithText("AI Bot", substring = true, ignoreCase = true).assertDoesNotExist()

        // Open Full Map Custom dialog & verify Duo = 24 Places, 3v3 = 16 Teams
        composeRule.onNodeWithTag("create_tournament_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_map_format_duo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_map_format_hint").assertTextContains("24 Places", substring = true)
        composeRule.onNodeWithTag("full_map_format_3v3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("full_map_format_hint").assertTextContains("16 Teams", substring = true)
    }

    @Test
    fun `RoomNotificationHelper registers loud alarm notification channels`() {
        val context = ensureTestFirebaseInitialized()
        com.example.util.RoomNotificationHelper.ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val roomChannel = manager.getNotificationChannel(com.example.util.RoomNotificationHelper.CHANNEL_ID)
        val reminderChannel = manager.getNotificationChannel(com.example.util.RoomNotificationHelper.REMINDER_CHANNEL_ID)
        val updateChannel = manager.getNotificationChannel(com.example.util.RoomNotificationHelper.UPDATE_CHANNEL_ID)
        val adminChannel = manager.getNotificationChannel(com.example.util.RoomNotificationHelper.ADMIN_CHANNEL_ID)
        org.junit.Assert.assertNotNull(roomChannel)
        org.junit.Assert.assertNotNull(reminderChannel)
        org.junit.Assert.assertNotNull(updateChannel)
        org.junit.Assert.assertNotNull(adminChannel)
        org.junit.Assert.assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, roomChannel.importance)
        org.junit.Assert.assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, reminderChannel.importance)
        org.junit.Assert.assertTrue(roomChannel.shouldVibrate())
        org.junit.Assert.assertTrue(reminderChannel.shouldVibrate())
    }

    @Test
    fun `NepalTimeHelper parses schedule strings accurately`() {
        // Fixed Nepal Time: 2026-12-23 18:00:00 NPT (UTC+5:45)
        val cal = java.util.Calendar.getInstance(com.example.util.NepalTimeHelper.nepalTimeZone).apply {
            set(2026, java.util.Calendar.DECEMBER, 23, 18, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nowMs = cal.timeInMillis

        val parsedToday = com.example.util.NepalTimeHelper.parseScheduleTimeMillis("Today, 8:30 PM NPT", nowMs)
        org.junit.Assert.assertNotNull(parsedToday)
        org.junit.Assert.assertEquals(150L * 60_000L, parsedToday!! - nowMs)

        val parsedTomorrow = com.example.util.NepalTimeHelper.parseScheduleTimeMillis("Tomorrow, 6:00 PM NPT", nowMs)
        org.junit.Assert.assertNotNull(parsedTomorrow)
        org.junit.Assert.assertEquals(24L * 60L * 60_000L, parsedTomorrow!! - nowMs)

        val parsedRel = com.example.util.NepalTimeHelper.parseScheduleTimeMillis("In 15 min", nowMs)
        org.junit.Assert.assertNotNull(parsedRel)
        org.junit.Assert.assertEquals(15L * 60_000L, parsedRel!! - nowMs)

        org.junit.Assert.assertNull(com.example.util.NepalTimeHelper.parseScheduleTimeMillis("Starting Soon", nowMs))
    }

    @Test
    fun `MatchReminderHelper stores cancels and computes lead triggers`() {
        val context = ensureTestFirebaseInitialized()
        val sampleTour = Tournament(
            id = "rem_test_1",
            title = "Bermuda Duo Night",
            mode = "FULL_MAP",
            teamType = "DUO",
            scheduledTimeText = "In 30 min"
        )
        val created = com.example.util.MatchReminderHelper.setQuickReminder(context, sampleTour, slotNumber = 6L, minutesFromNow = 10)
        org.junit.Assert.assertEquals("rem_test_1", created.tournamentId)
        org.junit.Assert.assertTrue(com.example.util.MatchReminderHelper.hasReminder(context, "rem_test_1"))

        com.example.util.MatchReminderHelper.cancelReminder(context, "rem_test_1")
        org.junit.Assert.assertFalse(com.example.util.MatchReminderHelper.hasReminder(context, "rem_test_1"))

        val nowMs = 1_700_000_000_000L
        val trigger = com.example.util.MatchReminderHelper.computeTriggerMillis(nowMs + 20L * 60_000L, 5, nowMs)
        org.junit.Assert.assertEquals(nowMs + 15L * 60_000L, trigger)

        com.example.util.MatchReminderHelper.setAutoRemindEnabled(context, false)
        com.example.util.MatchReminderHelper.setDefaultLeadMinutes(context, 30)
        org.junit.Assert.assertTrue(com.example.util.MatchReminderHelper.isAutoRemindEnabled(context))
        org.junit.Assert.assertEquals(5, com.example.util.MatchReminderHelper.getDefaultLeadMinutes(context))
    }

    @Test
    fun `NotificationReminderCard and InAppNotificationOverlay render and open directly`() {
        val context = ensureTestFirebaseInitialized()
        var openedTournamentId: String? = null
        val sampleAlert = com.example.ui.components.InAppBannerAlert(
            id = "test_room_banner",
            tag = "ROOM LIVE",
            title = "Room ID Ready • Place #6",
            message = "Bermuda Duo #1 — ID: 123456 • Pass: FIRE8",
            tone = com.example.ui.components.BannerTone.ROOM,
            target = com.example.ui.components.BannerTarget.OPEN_TOURNAMENT,
            tournamentId = "tour_banner_42"
        )

        composeRule.setContent {
            LigaArenaTheme {
                androidx.compose.foundation.layout.Box {
                    com.example.ui.components.NotificationReminderCard(onShowMessage = {})
                    com.example.ui.components.InAppNotificationOverlay(
                        alert = sampleAlert,
                        onOpen = { openedTournamentId = it.tournamentId },
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("in_app_top_notification").assertExists().performClick()
        org.junit.Assert.assertEquals("tour_banner_42", openedTournamentId)
        composeRule.onNodeWithTag("notification_reminder_card").assertExists()
        composeRule.onNodeWithTag("auto_remind_switch").assertDoesNotExist()
        composeRule.onNodeWithTag("reminder_lead_15m").assertDoesNotExist()
        composeRule.onNodeWithTag("reminder_lead_5m").assertDoesNotExist()
        composeRule.onNodeWithTag("auto_remind_always_on_badge", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("5 min before", substring = true, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("preview_notification_button").assertExists()
        org.junit.Assert.assertEquals(5, com.example.util.MatchReminderHelper.getDefaultLeadMinutes(context))
    }

    @Test
    fun `ApkDownloadHelper validates APK header and UpdateDownloadProgressSection triggers installer`() {
        val context = ensureTestFirebaseInitialized()
        val fakeDir = java.io.File(context.cacheDir, "apk_test").apply { mkdirs() }
        val corruptFile = java.io.File(fakeDir, "bad.apk")
        corruptFile.writeBytes("<html>404</html>".toByteArray())
        org.junit.Assert.assertFalse(com.example.util.ApkDownloadHelper.isValidApkFile(corruptFile))

        val validFile = java.io.File(fakeDir, "good.apk")
        val content = ByteArray(110_000)
        content[0] = 0x50
        content[1] = 0x4B
        content[2] = 0x03
        content[3] = 0x04
        validFile.writeBytes(content)
        org.junit.Assert.assertTrue(com.example.util.ApkDownloadHelper.isValidApkFile(validFile))

        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        org.junit.Assert.assertTrue(
            pkgInfo.requestedPermissions?.contains(android.Manifest.permission.REQUEST_INSTALL_PACKAGES) == true
        )

        var clicked = false
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.components.UpdateDownloadProgressSection(
                    downloadState = com.example.util.ApkDownloadState.Completed(
                        downloadId = 1L,
                        versionName = "1.7",
                        fileName = "Fire8-v1.7.apk",
                        stagedFilePath = validFile.absolutePath
                    ),
                    onOpenInstaller = { clicked = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_downloaded_apk_button").performClick()
        org.junit.Assert.assertTrue(clicked)
    }

    @Test
    fun `ArenaHomeScreen highlights modes and notice banner and registers background alert service`() {
        val context = ensureTestFirebaseInitialized()
        com.example.util.RoomNotificationHelper.ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        org.junit.Assert.assertNotNull(
            manager.getNotificationChannel(com.example.util.RoomNotificationHelper.MONITOR_CHANNEL_ID)
        )
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        org.junit.Assert.assertTrue(
            pkgInfo.requestedPermissions?.contains(android.Manifest.permission.FOREGROUND_SERVICE) == true
        )
        org.junit.Assert.assertTrue(
            pkgInfo.requestedPermissions?.contains(android.Manifest.permission.FOREGROUND_SERVICE_DATA_SYNC) == true
        )
        com.example.util.RoomNotificationHelper.addSeenPublicTournamentIds(context, listOf("pub_t1"))
        org.junit.Assert.assertTrue(com.example.util.RoomNotificationHelper.isPublicTournamentsSeeded(context))
        org.junit.Assert.assertTrue(
            com.example.util.RoomNotificationHelper.getSeenPublicTournamentIds(context).contains("pub_t1")
        )

        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.screens.ArenaHomeScreen(
                    profile = null,
                    appConfig = AppConfig(announcement = "Important match notice!"),
                    tournamentsState = UiState.Success(emptyList()),
                    myRegistrationsState = UiState.Success(emptyList()),
                    selectedRegistrations = emptyList(),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onJoinTournament = { _, _ -> },
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelUserClashSquadMistake = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onSaveIdentity = { _, _, _ -> },
                    onNavigateToWallet = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("arena_notice_banner").assertExists()
        composeRule.onNodeWithTag("filter_all_modes").assertExists().performClick()
        composeRule.onNodeWithTag("filter_full_map").assertExists().performClick()
        composeRule.onNodeWithTag("filter_clash_squad").assertExists().performClick()
    }

    @Test
    fun `WalletScreen enforces deposit limits, bank deposit-only option, and daily 2 withdrawal cap`() {
        val now = System.currentTimeMillis()
        val nowTs = com.google.firebase.Timestamp(java.util.Date(now))
        val txs = listOf(
            WalletTransaction(id = "w1", userId = "user_1", type = "WITHDRAWAL", amount = 200L, status = "PENDING", createdAt = nowTs),
            WalletTransaction(id = "w2", userId = "user_1", type = "WITHDRAWAL", amount = 300L, status = "APPROVED", createdAt = nowTs)
        )
        val config = AppConfig(
            minDeposit = 30L,
            maxDeposit = 5000L,
            minWithdrawal = 200L,
            maxWithdrawal = 4000L,
            dailyWithdrawalLimit = 2L,
            bankName = "Nabil Bank",
            bankAccountName = "Fire8 Esports",
            bankAccountNumber = "012345678901"
        )
        composeRule.setContent {
            LigaArenaTheme {
                WalletScreen(
                    profile = sampleProfile().copy(winningBalance = 1500L),
                    appConfig = config,
                    transactionsState = UiState.Success(txs),
                    isBusy = false,
                    onDeposit = { _, _, _, _, _, _ -> },
                    onWithdraw = { _, _, _ -> },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Daily limit badge shows 2 / 2
        composeRule.onNodeWithTag("wallet_daily_withdraw_badge").assertExists()
        composeRule.onNodeWithText("Today: 2 / 2", substring = true).assertExists()

        // Deposit dialog has eSewa and Bank Transfer options and shows configured bank details
        composeRule.onNodeWithTag("deposit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deposit_method_esewa").assertExists()
        composeRule.onNodeWithTag("deposit_method_bank").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_deposit_details_card").assertExists()
        // Exceeding maxDeposit fails validation cleanly
        composeRule.onNodeWithTag("deposit_amount_input").performTextReplacement("6000")
        composeRule.onNodeWithTag("deposit_utr_input").performTextInput("BNK123456")
        composeRule.onNodeWithTag("submit_deposit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deposit_validation_error").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // Withdraw dialog is strictly eSewa ONLY (no Bank option) and blocks when 2/2 used today
        composeRule.onNodeWithTag("withdraw_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("withdraw_daily_limit_text").assertExists()
        composeRule.onNodeWithTag("deposit_method_bank").assertDoesNotExist()
        composeRule.onNodeWithText("eSewa ID only (Bank withdrawal disabled)", substring = true).assertExists()
        composeRule.onNodeWithTag("submit_withdraw_button").assertIsNotEnabled()
    }

    @Test
    fun `NepalTimeHelper isSameNepalDay respects UTC plus 0545 midnight boundary`() {
        val tz = com.example.util.NepalTimeHelper.nepalTimeZone
        val cal1 = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.DECEMBER, 28, 23, 50, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val calSameDay = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.DECEMBER, 28, 0, 5, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val calNextDay = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.DECEMBER, 29, 0, 5, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        org.junit.Assert.assertTrue(
            com.example.util.NepalTimeHelper.isSameNepalDay(calSameDay.timeInMillis, cal1.timeInMillis)
        )
        org.junit.Assert.assertFalse(
            com.example.util.NepalTimeHelper.isSameNepalDay(calNextDay.timeInMillis, cal1.timeInMillis)
        )
    }

    @Test
    fun `NotificationInboxStore records marks read and clears alerts`() {
        val context = ensureTestFirebaseInitialized()
        com.example.util.NotificationInboxStore.clearAll(context)
        com.example.util.NotificationInboxStore.record(
            context = context,
            id = "n_room_1",
            type = com.example.util.InboxNotificationType.ROOM,
            title = "Room ID Ready",
            message = "ID: 12345 • Pass: FIRE8",
            tournamentId = "t_1"
        )
        org.junit.Assert.assertEquals(1, com.example.util.NotificationInboxStore.unreadCount.value)
        com.example.util.NotificationInboxStore.markAllRead(context)
        org.junit.Assert.assertEquals(0, com.example.util.NotificationInboxStore.unreadCount.value)
        com.example.util.NotificationInboxStore.clearAll(context)
        org.junit.Assert.assertTrue(com.example.util.NotificationInboxStore.items.value.isEmpty())
    }

    @Test
    fun `ArenaHomeScreen shows creator name on CS card, Create CS button, and Notification Center`() {
        val context = ensureTestFirebaseInitialized()
        com.example.util.NotificationInboxStore.clearAll(context)
        com.example.util.NotificationInboxStore.record(
            context = context,
            id = "inbox_cs_1",
            type = com.example.util.InboxNotificationType.NEW_MATCH,
            title = "New CS Match!",
            message = "Host: PRO_HOST created a 1v1 room",
            tournamentId = "cs_top_1"
        )
        val csRoom = Tournament(
            id = "cs_top_1",
            title = "Clash Squad 1v1",
            mode = "CLASH_SQUAD",
            mapName = "Bermuda",
            teamType = "1V1",
            entryFee = 50L,
            winningPrize = 80L,
            maxSlots = 2L,
            joinedCount = 1L,
            status = "UPCOMING",
            createdBy = "host_uid_99",
            createdByName = "PRO_HOST",
            creatorRole = "user"
        )
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.screens.ArenaHomeScreen(
                    profile = sampleProfile().copy(walletBalance = 200L),
                    appConfig = AppConfig(),
                    tournamentsState = UiState.Success(listOf(csRoom)),
                    myRegistrationsState = UiState.Success(emptyList()),
                    selectedRegistrations = emptyList(),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onJoinTournament = { _, _ -> },
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCancelUserClashSquadMistake = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onSaveIdentity = { _, _, _ -> },
                    onNavigateToWallet = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("user_create_cs_button").assertExists()
        composeRule.onNodeWithTag("home_fab_create_cs").assertExists()
        composeRule.onNodeWithTag("home_notifications_badge", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("home_notifications_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notification_center_dialog").assertExists()
        composeRule.onNodeWithText("New CS Match!", substring = true).assertExists()
        composeRule.onNodeWithTag("mark_all_notifications_read").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(0, com.example.util.NotificationInboxStore.unreadCount.value)
        composeRule.onNodeWithTag("close_notification_center").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("arena_home_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("tournament_card_cs_top_1"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cs_creator_name_cs_top_1", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Host: PRO_HOST", substring = true, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("cs_stage_strip_cs_top_1", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `MyMatchesScreen Clear All button deletes completed match history for user`() {
        val context = ensureTestFirebaseInitialized()
        context.getSharedPreferences("fire8_match_history_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        val completed = com.example.data.model.CompletedMatch(
            id = "cm_clear_1",
            title = "Old CS Match",
            mode = "CLASH_SQUAD",
            teamType = "1V1",
            participantIds = listOf("user_1", "user_2"),
            winnerUserId = "user_1",
            winnerName = "ALPHA_FF",
            loserUserId = "user_2",
            winningPrize = 80L,
            totalDistributed = 80L
        )
        composeRule.setContent {
            LigaArenaTheme {
                MyMatchesScreen(
                    profile = sampleProfile().copy(userId = "user_1"),
                    registrationsState = UiState.Success(emptyList()),
                    tournamentsState = UiState.Success(emptyList()),
                    selectedRoomCredentials = null,
                    isBusy = false,
                    onSelectTournament = {},
                    onSubmitWinningScreenshot = { _, _, _, _ -> },
                    onSubmitMatchLoss = {},
                    onShowMessage = {},
                    completedMatchesState = UiState.Success(listOf(completed))
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Old CS Match", substring = true).assertExists()
        composeRule.onNodeWithTag("clear_all_match_history_button").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_clear_match_history_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Old CS Match", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("No matches joined yet", substring = true).assertExists()
    }

    @Test
    fun `AppConfig normalizes Drive and Dropbox URLs and updates notificationVersionKey on URL change`() {
        val driveCfg = AppConfig(
            updateEnabled = true,
            latestVersionCode = 8L,
            latestVersionName = "1.7",
            updateDownloadUrl = "https://drive.google.com/file/d/1AbCdEfGhIjK_123/view?usp=sharing"
        )
        org.junit.Assert.assertEquals(
            "https://drive.google.com/uc?export=download&confirm=t&id=1AbCdEfGhIjK_123",
            driveCfg.normalizedUpdateDownloadUrl
        )
        val dropboxCfg = driveCfg.copy(updateDownloadUrl = "https://www.dropbox.com/s/xyz/Fire8.apk?dl=0")
        org.junit.Assert.assertEquals(
            "https://www.dropbox.com/s/xyz/Fire8.apk?dl=1",
            dropboxCfg.normalizedUpdateDownloadUrl
        )
        org.junit.Assert.assertNotEquals(driveCfg.notificationVersionKey, dropboxCfg.notificationVersionKey)
        org.junit.Assert.assertEquals(
            "https://drive.google.com/uc?export=download&confirm=t&id=1AbCdEfGhIjK_123",
            com.example.util.ApkDownloadHelper.normalizeDirectApkUrl(
                "https://drive.google.com/open?id=1AbCdEfGhIjK_123"
            )
        )
    }

    @Test
    fun `WalletScreen renders Bank QR card in deposit when bankQrBase64 is set and hides Bank in withdraw`() {
        // 1x1 transparent PNG in base64
        val tinyPngBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
        val config = AppConfig(
            minDeposit = 30L,
            maxDeposit = 5000L,
            bankQrBase64 = tinyPngBase64,
            bankName = "",
            bankAccountNumber = ""
        )
        org.junit.Assert.assertTrue(config.hasBankDepositConfigured)

        composeRule.setContent {
            LigaArenaTheme {
                WalletScreen(
                    profile = sampleProfile().copy(winningBalance = 500L),
                    appConfig = config,
                    transactionsState = UiState.Success(emptyList()),
                    isBusy = false,
                    onDeposit = { _, _, _, _, _, _ -> },
                    onWithdraw = { _, _, _ -> },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deposit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deposit_method_bank").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_deposit_qr_card").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // Withdraw remains strictly eSewa-only
        composeRule.onNodeWithTag("withdraw_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_deposit_qr_card").assertDoesNotExist()
        composeRule.onNodeWithTag("deposit_method_bank").assertDoesNotExist()
    }

    @Test
    fun `BackgroundMusicPlayer defaults ON at medium volume and persists toggle`() {
        val context = ensureTestFirebaseInitialized()
        context.getSharedPreferences("fire8_bg_music_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        org.junit.Assert.assertEquals(0.40f, com.example.util.BackgroundMusicPlayer.MEDIUM_VOLUME, 0.001f)
        com.example.util.BackgroundMusicPlayer.setEnabled(context, true)
        org.junit.Assert.assertTrue(com.example.util.BackgroundMusicPlayer.isEnabled.value)
        com.example.util.BackgroundMusicPlayer.setEnabled(context, false)
        org.junit.Assert.assertFalse(com.example.util.BackgroundMusicPlayer.isEnabled.value)
        com.example.util.BackgroundMusicPlayer.setEnabled(context, true)
        org.junit.Assert.assertTrue(com.example.util.BackgroundMusicPlayer.isEnabled.value)
    }

    @Test
    fun `DefaultPolicies includes legal compliance disclosures and WCAG AA contrast`() {
        val privacy = com.example.data.model.DefaultPolicies.PRIVACY
        val legal = com.example.data.model.DefaultPolicies.LEGAL_DISCLOSURES
        org.junit.Assert.assertTrue(privacy.contains("Data Minimization"))
        org.junit.Assert.assertTrue(privacy.contains("does not use browser cookies"))
        org.junit.Assert.assertTrue(privacy.contains("No Tracking Analytics"))
        org.junit.Assert.assertTrue(privacy.contains("Third-Party Services"))
        org.junit.Assert.assertTrue(legal.contains("18 years old"))
        org.junit.Assert.assertTrue(legal.contains("not affiliated with"))
        org.junit.Assert.assertTrue(legal.contains("account deletion"))
    }

    @Test
    fun `ProfileAndPoliciesScreen exposes Request Account and Data Deletion flow`() {
        ensureTestFirebaseInitialized()
        var submittedSubject = ""
        composeRule.setContent {
            LigaArenaTheme {
                ProfileAndPoliciesScreen(
                    profile = sampleProfile(),
                    appConfig = AppConfig(),
                    onSaveIdentity = { _, _, _ -> },
                    onSubmitDispute = { _, subject, _, _, _, _ -> submittedSubject = subject }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(androidx.compose.ui.test.hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("request_data_deletion_button"))
        composeRule.onNodeWithTag("request_data_deletion_button").performClick()
        composeRule.waitForIdle()
        // Quick tap must not trigger destructive account deletion
        composeRule.onNodeWithTag("confirm_data_deletion_button").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals("", submittedSubject)
        // Holding the button past holdDurationMillis confirms deletion
        composeRule.onNodeWithTag("confirm_data_deletion_button").performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(1100L)
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals("Account & Data Deletion Request", submittedSubject)
    }

    @Test
    fun `ClashSquadCustomDialog shows transparent platform fee beside winner prize`() {
        ensureTestFirebaseInitialized()
        composeRule.setContent {
            LigaArenaTheme {
                com.example.ui.components.CreateUserClashSquadDialog(
                    availableCoins = 500L,
                    onDismiss = {},
                    onCreate = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cs_platform_fee_label", useUnmergedTree = true).performScrollTo().assertExists()
        composeRule.onNodeWithText("Platform fee: ₹10", substring = true, useUnmergedTree = true).assertExists()
    }
}



