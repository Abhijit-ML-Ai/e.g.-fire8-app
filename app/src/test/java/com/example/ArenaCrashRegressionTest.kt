package com.example

import android.content.Context
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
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
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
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
                    onDeposit = { _, _, _, _ -> },
                    onWithdraw = { _, _, _ -> },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `ProfileAndPoliciesScreen renders cleanly without exposing support or admin Gmail`() {
        ensureTestFirebaseInitialized()
        composeRule.setContent {
            LigaArenaTheme {
                ProfileAndPoliciesScreen(
                    profile = sampleProfile(),
                    appConfig = AppConfig(supportEmail = "abhijeetgaming804@gmail.com"),
                    onSaveIdentity = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Support Email", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("abhijeetgaming804@gmail.com", substring = true).assertDoesNotExist()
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
        composeRule.onNodeWithTag("staff_disputes_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_bans_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_completed_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Verify").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Wallet (0)").performClick()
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
        composeRule.onNodeWithTag("admin_wallet_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_disputes_tab").performClick()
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
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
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
                    onDeposit = { amt, ref, _, _ ->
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

        // Enter valid ref and submit
        composeRule.onNodeWithTag("deposit_amount_input").performTextReplacement("120")
        composeRule.onNodeWithTag("deposit_utr_input").performTextInput("ESW12345")
        composeRule.onNodeWithTag("submit_deposit_button").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(120L, depositedAmount)
        org.junit.Assert.assertEquals("ESW12345", depositedRef)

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
        val staleBootstrap = sampleProfile(role = "user").copy(email = "AbhijeetGaming804@gmail.com")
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
                    onCreateUserClashSquad = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishRoomCredentials = { _, _, _, _, _ -> },
                    onUpdateUserClashSquadSettings = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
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
}
