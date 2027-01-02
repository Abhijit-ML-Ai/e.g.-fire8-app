package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminAlert
import com.example.data.model.AiEmployee
import com.example.data.model.AiEmployeeSpecialty
import com.example.data.model.AppConfig
import com.example.data.model.CompletedMatch
import com.example.data.model.DisputeCategory
import com.example.data.model.DisputeStatus
import com.example.data.model.DisputeTicket
import com.example.data.model.FreeFireWeapons
import com.example.data.model.ReferralRecord
import com.example.data.model.Registration
import com.example.data.model.RoomCredentials
import com.example.data.model.StaffEmailGrant
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WalletTransaction
import com.example.data.repository.ArenaExtraRepository
import com.example.data.repository.ArenaRepository
import com.example.data.repository.MatchOutcomeSubmission
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

@OptIn(ExperimentalCoroutinesApi::class)
class ArenaViewModel(
    private val repository: ArenaRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    private val extraRepository: ArenaExtraRepository? = null
) : ViewModel() {

    private val _selectedTournamentId = MutableStateFlow<String?>(null)
    val selectedTournamentId: StateFlow<String?> = _selectedTournamentId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    data class JoinedSlotEvent(
        val tournamentId: String,
        val slotNumber: Long,
        val isFullMap: Boolean
    )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _joinedSlotEvents = MutableSharedFlow<JoinedSlotEvent>(extraBufferCapacity = 4)
    val joinedSlotEvents: SharedFlow<JoinedSlotEvent> = _joinedSlotEvents.asSharedFlow()

    private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("ArenaVM", "Failed to load user profile")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _serverAppConfig = MutableStateFlow<AppConfig?>(null)

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    val appConfig: StateFlow<AppConfig> =
        combine(
            repository.observeAppConfig()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w("ArenaVM", "Config fallback to defaults", firestoreError ?: error)
                    emit(AppConfig())
                },
            _serverAppConfig
        ) { live, fresh ->
            when {
                fresh == null -> live
                live.updatedAt == null && fresh.updatedAt != null -> fresh
                fresh.updatedAt != null && live.updatedAt != null &&
                    fresh.updatedAt.toDate().time >= live.updatedAt.toDate().time -> fresh
                else -> live
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppConfig())

    fun refreshAppConfig(onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            try {
                val res = repository.fetchAppConfigFromServer()
                res.onSuccess { cfg ->
                    _serverAppConfig.value = cfg
                    onResult?.invoke(true)
                }.onFailure {
                    onResult?.invoke(false)
                }
            } finally {
                _isCheckingUpdate.value = false
            }
        }
    }

    private val autoCloseAttemptAt = ConcurrentHashMap<String, Long>()

    private val tickerFlow: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(3_000L)
        }
    }

    private val isBootstrapAdminEmail: Boolean =
        currentUserEmail.trim().equals(ArenaRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)

    private val isPrivilegedFlow: Flow<Boolean> = userProfile
        .map { state ->
            val role = (state as? UiState.Success)?.data?.parsedRole ?: UserRole.USER
            isBootstrapAdminEmail || role == UserRole.STAFF || role == UserRole.ADMIN
        }
        .distinctUntilChanged()

    val myRegistrations: StateFlow<UiState<List<Registration>>> =
        repository.observeMyRegistrations(currentUserId)
            .toUiState("ArenaVM", "Failed to load your matches")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val tournaments: StateFlow<UiState<List<Tournament>>> =
        combine(repository.observeTournaments(), tickerFlow, isPrivilegedFlow, myRegistrations) { list, nowMs, privileged, myRegsState ->
            val myRegs = (myRegsState as? UiState.Success)?.data ?: emptyList()
            val myRegIds = myRegs.filter { !it.settled }.map { it.tournamentId }.toSet()

            // 10-min CS auto-close & refund unless opponent joined AND host shared ID/Pass.
            // Any signed-in device viewing Arena can close an expired UPCOMING room safely;
            // participants get their entry coins refunded atomically when they trigger or open the app.
            list.forEach { tour ->
                val isParticipantOrHost = privileged || tour.createdBy == currentUserId || myRegIds.contains(tour.id)
                val needsAutoClose = tour.isAutoCloseExpired(nowMs)
                val needsClaimRefund = tour.parsedStatus == TournamentStatus.CANCELLED &&
                    myRegIds.contains(tour.id) &&
                    tour.parsedMode == TournamentMode.CLASH_SQUAD &&
                    tour.isUserCreated
                val lastAttempt = autoCloseAttemptAt[tour.id] ?: 0L
                val canRetry = (nowMs - lastAttempt) >= 5_000L
                if ((needsAutoClose || needsClaimRefund) && canRetry) {
                    autoCloseAttemptAt[tour.id] = nowMs
                    viewModelScope.launch {
                        repository.autoCloseAndRefundExpiredCsRoom(tour, currentUserId, privileged)
                            .onSuccess {
                                if (isParticipantOrHost) {
                                    if (needsAutoClose) {
                                        _events.tryEmit("10-min timer expired for ${tour.title}. Room closed & entry refunded.")
                                    } else {
                                        _events.tryEmit("Entry coins refunded for cancelled room ${tour.title}.")
                                    }
                                }
                            }
                            .onFailure {
                                // Allow quick retry in case server clock lags behind client clock by a few seconds
                                autoCloseAttemptAt[tour.id] = nowMs - 1_000L
                            }
                    }
                }
            }

            val expiredCancelled = list.filter { it.isCancelledExpired(nowMs) }
            if (expiredCancelled.isNotEmpty()) {
                expiredCancelled.forEach { expired ->
                    val canDelete = privileged || (expired.createdBy == currentUserId && expired.joinedCount <= 1L)
                    if (canDelete) {
                        viewModelScope.launch {
                            repository.deleteCancelledTournament(expired.id)
                        }
                    }
                }
            }
            list.filterNot { it.isCancelledExpired(nowMs) }
        }
            .toUiState("ArenaVM", "Failed to load tournaments")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val completedMatches: StateFlow<UiState<List<CompletedMatch>>> =
        isPrivilegedFlow
            .flatMapLatest { privileged ->
                if (privileged) repository.observeCompletedMatches()
                else repository.observeMyCompletedMatches(currentUserId)
            }
            .toUiState("ArenaVM", "Failed to load completed matches")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val userTransactions: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeUserTransactions(currentUserId)
            .toUiState("ArenaVM", "Failed to load wallet history")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allUsers: StateFlow<List<UserProfile>> =
        isPrivilegedFlow
            .flatMapLatest { privileged ->
                if (privileged) repository.observeAllUsers() else flowOf(emptyList())
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("ArenaVM", "Failed to load users list", root)
                _events.tryEmit("Users sync failed: ${root.localizedMessage ?: "Permission or network error"}")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val isAdminFlow: Flow<Boolean> = userProfile
        .map { state ->
            isBootstrapAdminEmail || (state as? UiState.Success)?.data?.parsedRole == UserRole.ADMIN
        }
        .distinctUntilChanged()

    val staffEmails: StateFlow<List<StaffEmailGrant>> =
        isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin) repository.observeStaffEmails() else flowOf(emptyList())
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("ArenaVM", "Failed to load staff emails", root)
                _events.tryEmit("Staff list sync failed: ${root.localizedMessage ?: "Permission or network error"}")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAlerts: StateFlow<List<AdminAlert>> =
        isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin) repository.observeAdminAlerts() else flowOf(emptyList())
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("ArenaVM", "Failed to load admin alerts", root)
                _events.tryEmit("Admin alerts sync failed: ${root.localizedMessage ?: "Permission or network error"}")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allTransactions: StateFlow<List<WalletTransaction>> =
        isPrivilegedFlow
            .flatMapLatest { privileged ->
                if (privileged) repository.observeAllTransactions() else flowOf(emptyList())
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("ArenaVM", "Failed to load wallet queue", root)
                _events.tryEmit("Wallet queue sync failed: ${root.localizedMessage ?: "Permission or network error"}")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myReferrals: StateFlow<List<ReferralRecord>> =
        (extraRepository?.observeMyReferrals(currentUserId) ?: flowOf(emptyList()))
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("ArenaVM", "Failed to load referrals", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myDisputes: StateFlow<List<DisputeTicket>> =
        (extraRepository?.observeMyDisputes(currentUserId) ?: flowOf(emptyList()))
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("ArenaVM", "Failed to load user disputes", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allDisputes: StateFlow<List<DisputeTicket>> =
        isPrivilegedFlow
            .flatMapLatest { privileged ->
                if (privileged && extraRepository != null) extraRepository.observeAllDisputes()
                else flowOf(emptyList())
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("ArenaVM", "Failed to load disputes queue", root)
                _events.tryEmit("Disputes sync failed: ${root.localizedMessage ?: "Permission or network error"}")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val aiEmployees: StateFlow<List<AiEmployee>> =
        isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && extraRepository != null) extraRepository.observeAiEmployees()
                else flowOf(emptyList())
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("ArenaVM", "Failed to load AI employees", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val aiCeoPayroll: StateFlow<com.example.data.model.AiCeoPayroll> =
        isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && extraRepository != null) extraRepository.observeAiCeoPayroll()
                else flowOf(com.example.data.model.AiCeoPayroll())
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("ArenaVM", "Failed to load AI CEO payroll", firestoreError ?: error)
                emit(com.example.data.model.AiCeoPayroll())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), com.example.data.model.AiCeoPayroll())

    val allUserDevices: StateFlow<List<com.example.data.model.UserDeviceInfo>> =
        isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && extraRepository != null) extraRepository.observeAllUserDevices()
                else flowOf(emptyList())
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w("ArenaVM", "Failed to load user devices", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun recordMyDeviceInfo(context: android.content.Context) {
        val repo = extraRepository ?: return
        viewModelScope.launch {
            runCatching {
                val snapshot = com.example.util.DeviceTelemetryHelper.capture(context)
                repo.recordMyDeviceInfo(snapshot)
            }
        }
    }

    val selectedRegistrations: StateFlow<List<Registration>> =
        combine(_selectedTournamentId, isPrivilegedFlow) { id, privileged ->
            if (id.isNullOrBlank() || !privileged) null else id
        }
            .distinctUntilChanged()
            .flatMapLatest { id ->
                if (id.isNullOrBlank()) flowOf(emptyList())
                else repository.observeTournamentRegistrations(id)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedRoomCredentials: StateFlow<RoomCredentials?> =
        combine(_selectedTournamentId, myRegistrations, isPrivilegedFlow) { id, regsState, privileged ->
            if (id.isNullOrBlank()) null
            else {
                val joined = (regsState as? UiState.Success)?.data?.any { it.tournamentId == id } == true
                if (privileged || joined) id else null
            }
        }
            .distinctUntilChanged()
            .flatMapLatest { allowedId ->
                if (allowedId == null) flowOf(null)
                else repository.observeRoomCredentials(allowedId)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Failed to initialize profile")
            }
        }
        viewModelScope.launch {
            combine(userProfile, tickerFlow) { state, nowMs ->
                val profile = (state as? UiState.Success)?.data
                profile to nowMs
            }.collect { (profile, nowMs) ->
                if (profile != null && profile.banned && profile.isTemporaryBan && !profile.isTemporaryBanActive(nowMs)) {
                    repository.clearExpiredTemporaryBanIfNeeded(profile)
                }
            }
        }
        if (isBootstrapAdminEmail) {
            viewModelScope.launch {
                userProfile.collect { state ->
                    val profile = (state as? UiState.Success)?.data
                    if (profile != null && profile.parsedRole != UserRole.ADMIN) {
                        repository.ensureUserProfile()
                    }
                }
            }
        }
    }

    fun selectTournament(tournamentId: String?) {
        _selectedTournamentId.value = tournamentId
    }

    private fun launchMutation(
        successMsg: String,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess { _events.tryEmit(successMsg) }
                    .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Operation failed") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun retryEnsureProfile() {
        viewModelScope.launch {
            repository.ensureUserProfile()
                .onSuccess { _events.tryEmit("Profile synced!") }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Failed to sync profile") }
        }
    }

    fun updateIdentity(displayName: String, inGameName: String, ffUid: String) {
        launchMutation("Free Fire IGN & UID saved!") {
            repository.updatePlayerIdentity(displayName, inGameName, ffUid)
        }
    }

    fun joinTournament(tournament: Tournament, profile: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.joinTournament(tournament, profile)
            _isBusy.value = false
            result
                .onSuccess { slotNumber ->
                    val isFullMap = tournament.parsedMode == TournamentMode.FULL_MAP
                    if (isFullMap) {
                        _events.tryEmit("Joined ${tournament.title}! You are in Slot #$slotNumber — Sit in Slot #$slotNumber in Free Fire custom.")
                    } else {
                        _events.tryEmit("Joined ${tournament.title}! (Slot #$slotNumber)")
                    }
                    _joinedSlotEvents.tryEmit(
                        JoinedSlotEvent(
                            tournamentId = tournament.id,
                            slotNumber = slotNumber,
                            isFullMap = isFullMap
                        )
                    )
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to join tournament")
                }
        }
    }

    fun submitDeposit(
        profile: UserProfile,
        amount: Long,
        txnRef: String,
        senderEsewaId: String,
        senderName: String,
        minDeposit: Long,
        proofScreenshotBase64: String,
        maxDeposit: Long = 10000L,
        paymentMethod: String = "ESEWA"
    ) {
        val label = if (paymentMethod.equals("BANK", ignoreCase = true)) "Bank Transfer" else "eSewa"
        launchMutation("$label deposit request submitted with payment proof for verification") {
            repository.submitDepositRequest(
                profile = profile,
                amount = amount,
                txnRef = txnRef,
                senderEsewaId = senderEsewaId,
                senderName = senderName,
                minDeposit = minDeposit,
                proofScreenshotBase64 = proofScreenshotBase64,
                maxDeposit = maxDeposit,
                paymentMethod = paymentMethod
            )
        }
    }

    fun submitWithdrawal(
        profile: UserProfile,
        amount: Long,
        esewaId: String,
        esewaName: String,
        minWithdrawal: Long,
        maxWithdrawal: Long = 10000L,
        dailyWithdrawalLimit: Long = 2L
    ) {
        launchMutation("eSewa withdrawal request submitted") {
            repository.submitWithdrawalRequest(
                profile = profile,
                amount = amount,
                esewaId = esewaId,
                esewaName = esewaName,
                minWithdrawal = minWithdrawal,
                maxWithdrawal = maxWithdrawal,
                dailyWithdrawalLimit = dailyWithdrawalLimit
            )
        }
    }

    fun createTournament(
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
        createdByName: String = "",
        creatorRole: String = "staff",
        csRounds: Long = 13L,
        csDefaultCoin: Long = 1500L,
        csLimitedAmmo: Boolean = false,
        csCharacterSkill: Boolean = true,
        csGunAttributes: Boolean = true,
        csFallDamage: Boolean = true,
        csAirdrop: Boolean = false,
        csAllGuns: Boolean = true,
        csAllowedGuns: List<String> = FreeFireWeapons.ALL_GUNS,
        csHeadshotOnly: Boolean = false
    ) {
        launchMutation("${mode.displayName} custom match created!") {
            repository.createTournament(
                title = title,
                mode = mode,
                mapName = mapName,
                teamType = teamType,
                entryFee = entryFee,
                perKillReward = perKillReward,
                commissionPercent = commissionPercent,
                winningPrize = winningPrize,
                maxSlots = maxSlots,
                scheduledTimeText = scheduledTimeText,
                rulesSummary = rulesSummary,
                createdByName = createdByName,
                creatorRole = creatorRole,
                csRounds = csRounds,
                csDefaultCoin = csDefaultCoin,
                csLimitedAmmo = csLimitedAmmo,
                csCharacterSkill = csCharacterSkill,
                csGunAttributes = csGunAttributes,
                csFallDamage = csFallDamage,
                csAirdrop = csAirdrop,
                csAllGuns = csAllGuns,
                csAllowedGuns = csAllowedGuns,
                csHeadshotOnly = csHeadshotOnly
            )
        }
    }

    fun publishRoomCredentials(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        note: String,
        reveal: Boolean
    ) {
        launchMutation(if (reveal) "Room ID & Password revealed to joined players!" else "Room credentials saved") {
            repository.publishRoomCredentials(tournamentId, roomId, roomPassword, note, reveal)
        }
    }

    fun updateTournamentStatus(tournamentId: String, status: TournamentStatus) {
        launchMutation("Match status updated to ${status.displayName}") {
            repository.updateTournamentStatus(tournamentId, status)
        }
    }

    fun cancelAndRefundTournament(tournament: Tournament) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.cancelAndRefundTournament(tournament)
                res.onSuccess {
                    _events.tryEmit("Match cancelled & refunded. Auto-removing under 2 mins.")
                    viewModelScope.launch {
                        delay(90_000L)
                        repository.deleteCancelledTournament(tournament.id)
                    }
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to cancel match")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteCancelledTournament(tournamentId: String) {
        launchMutation("Cancelled match removed") {
            repository.deleteCancelledTournament(tournamentId)
        }
    }

    fun updateTournamentByStaff(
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
        csAllowedGuns: List<String>,
        csHeadshotOnly: Boolean = false
    ) {
        launchMutation("Custom room updated!") {
            repository.updateTournamentByStaff(
                tournament = tournament,
                title = title,
                mode = mode,
                mapName = mapName,
                teamType = teamType,
                entryFee = entryFee,
                perKillReward = perKillReward,
                commissionPercent = commissionPercent,
                winningPrize = winningPrize,
                maxSlots = maxSlots,
                scheduledTimeText = scheduledTimeText,
                rulesSummary = rulesSummary,
                status = status,
                csRounds = csRounds,
                csDefaultCoin = csDefaultCoin,
                csLimitedAmmo = csLimitedAmmo,
                csCharacterSkill = csCharacterSkill,
                csGunAttributes = csGunAttributes,
                csFallDamage = csFallDamage,
                csAirdrop = csAirdrop,
                csAllGuns = csAllGuns,
                csAllowedGuns = csAllowedGuns,
                csHeadshotOnly = csHeadshotOnly
            )
        }
    }

    fun deleteTournamentByStaff(tournamentId: String) {
        launchMutation("Custom room deleted") {
            repository.deleteTournamentByStaff(tournamentId)
        }
    }

    fun updateUserClashSquadSettings(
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
        csHeadshotOnly: Boolean = false
    ) {
        launchMutation("Clash Squad room settings updated!") {
            repository.updateUserClashSquadSettings(
                tournament = tournament,
                title = title,
                mapName = mapName,
                teamType = teamType,
                winningPrize = winningPrize,
                maxSlots = maxSlots,
                scheduledTimeText = scheduledTimeText,
                rulesSummary = rulesSummary,
                csRounds = csRounds,
                csDefaultCoin = csDefaultCoin,
                csLimitedAmmo = csLimitedAmmo,
                csCharacterSkill = csCharacterSkill,
                csGunAttributes = csGunAttributes,
                csFallDamage = csFallDamage,
                csAirdrop = csAirdrop,
                csAllGuns = csAllGuns,
                csAllowedGuns = csAllowedGuns,
                csHeadshotOnly = csHeadshotOnly
            )
        }
    }

    fun cancelUserClashSquadMistake(tournament: Tournament) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.cancelUserClashSquadMistake(tournament)
                res.onSuccess {
                    _events.tryEmit("Room cancelled & coins refunded! Removing under 2 mins.")
                    viewModelScope.launch {
                        delay(90_000L)
                        repository.deleteCancelledTournament(tournament.id)
                    }
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to cancel room")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitMatchWinProof(
        tournamentId: String,
        victoryScreenshotBase64: String,
        historyScreenshotBase64: String,
        note: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.submitMatchWinProof(tournamentId, victoryScreenshotBase64, historyScreenshotBase64, note)
                    .onSuccess { outcome ->
                        val msg = when (outcome) {
                            MatchOutcomeSubmission.WAITING_OPPONENT -> "Submitted"
                            MatchOutcomeSubmission.AUTO_SETTLED -> "Submitted — Winner prize auto-credited & match closed!"
                            MatchOutcomeSubmission.DISPUTED -> "Disputed! Both sides claimed Victory — sent to Admin Panel for proof check & fake-claim penalty."
                        }
                        _events.tryEmit(msg)
                    }
                    .onFailure { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to submit win proof")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitMatchLoss(
        tournamentId: String,
        note: String = "Player confirmed I Lost the Match"
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.submitMatchLoss(tournamentId, note)
                    .onSuccess { outcome ->
                        val msg = when (outcome) {
                            MatchOutcomeSubmission.WAITING_OPPONENT -> "Loss submitted — waiting for winner's proof to auto-credit."
                            MatchOutcomeSubmission.AUTO_SETTLED -> "Loss confirmed — winner prize auto-credited & custom room closed!"
                            MatchOutcomeSubmission.DISPUTED -> "Loss recorded — disputed match remains open for Admin review."
                        }
                        _events.tryEmit(msg)
                    }
                    .onFailure { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to submit loss")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun creditFullWinnerPrize(tournament: Tournament, registration: Registration) {
        launchMutation("Winner prize ₹${tournament.winningPrize} sent to ${registration.inGameName} & custom room deleted!") {
            repository.creditFullWinnerPrize(tournament, registration)
        }
    }

    fun penalizeFakeScreenshot(
        tournament: Tournament,
        registration: Registration,
        penaltyAmount: Long,
        reason: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.penalizeFakeScreenshot(tournament, registration, penaltyAmount, reason)
                    .onSuccess { outcome ->
                        val banText = if (outcome.isPermanentBan) {
                            "PERMANENTLY BANNED (Strike ${outcome.newStrikes})"
                        } else {
                            "Temp Banned 24h (1st Strike)"
                        }
                        val prizeText = if (!outcome.distributedWinnerName.isNullOrBlank() && outcome.distributedPrize > 0L) {
                            " • ₹${outcome.distributedPrize} credited to ${outcome.distributedWinnerName}"
                        } else ""
                        _events.tryEmit("${registration.inGameName} $banText & ₹$penaltyAmount deducted$prizeText • Room deleted!")
                    }
                    .onFailure { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to process fake proof penalty")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun settleManualKills(
        tournament: Tournament,
        registration: Registration,
        kills: Long,
        placementBonus: Long
    ) {
        val total = kills * tournament.perKillReward + placementBonus
        launchMutation("Credited ₹$total to ${registration.inGameName}") {
            repository.settleManualKillCount(tournament, registration, kills, placementBonus)
        }
    }

    fun completeAndArchiveMatch(tournament: Tournament) {
        launchMutation("${tournament.title} completed & archived! Active room removed.") {
            repository.completeAndArchiveFullMapTournament(tournament)
        }
    }

    fun approveDeposit(tx: WalletTransaction) {
        launchMutation("Deposit ₹${tx.amount} approved & credited") {
            repository.approveDeposit(tx)
        }
    }

    fun rejectDeposit(tx: WalletTransaction, reason: String) {
        launchMutation("Deposit rejected") {
            repository.rejectDeposit(tx, reason)
        }
    }

    fun approveWithdrawal(tx: WalletTransaction, payoutRef: String) {
        launchMutation("Withdrawal ₹${tx.amount} marked paid") {
            repository.approveWithdrawal(tx, payoutRef)
        }
    }

    fun rejectWithdrawal(tx: WalletTransaction, reason: String) {
        launchMutation("Withdrawal rejected & refunded to Winning Cash") {
            repository.rejectWithdrawal(tx, reason)
        }
    }

    fun markAdminAlertRead(alertId: String) {
        viewModelScope.launch {
            repository.markAdminAlertRead(alertId)
        }
    }

    fun clearAdminAlerts(alertIds: List<String>) {
        launchMutation("Cleared staff action alerts") {
            repository.clearAllAdminAlerts(alertIds)
        }
    }

    fun updateAppConfig(config: AppConfig) {
        launchMutation("Platform settings & policies saved!") {
            repository.updateAppConfig(config)
        }
    }

    fun setUserRole(target: UserProfile, role: UserRole) {
        launchMutation("${target.inGameName.ifBlank { target.email }} set to ${role.label}") {
            repository.setUserRole(target, role)
        }
    }

    fun toggleUserBan(target: UserProfile, banned: Boolean) {
        val label = target.inGameName.ifBlank { target.email }
        val msg = if (banned) "$label permanently banned" else "Ban removed for $label"
        launchMutation(msg) {
            repository.toggleUserBan(target, banned)
        }
    }

    fun applyManualPenalty(
        target: UserProfile,
        penaltyType: String,
        durationHours: Long,
        penaltyAmount: Long,
        reason: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.applyManualPenalty(target, penaltyType, durationHours, penaltyAmount, reason)
                    .onSuccess { (deducted, label) ->
                        val name = target.inGameName.ifBlank { target.email }
                        val dedMsg = if (deducted > 0L) " & ₹$deducted deducted" else ""
                        _events.tryEmit("$name: $label$dedMsg applied.")
                    }
                    .onFailure { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to apply penalty")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun adjustUserWallet(target: UserProfile, playBalance: Long, winBalance: Long) {
        launchMutation("Wallet updated for ${target.inGameName.ifBlank { target.email }}") {
            repository.adjustUserWallet(target, playBalance, winBalance)
        }
    }

    fun upsertStaffEmail(oldEmail: String?, newEmail: String, label: String) {
        val msg = if (oldEmail.isNullOrBlank()) "Staff Gmail added: ${newEmail.trim().lowercase()}"
        else "Staff Gmail updated to ${newEmail.trim().lowercase()}"
        launchMutation(msg) {
            repository.upsertStaffEmail(oldEmail, newEmail, label, allUsers.value)
        }
    }

    fun removeStaffEmail(email: String) {
        launchMutation("Removed Staff Gmail: ${email.trim().lowercase()}") {
            repository.removeStaffEmail(email, allUsers.value)
        }
    }

    fun syncAgreementAcceptance(
        version: String,
        signatureType: String,
        signatureName: String,
        signatureData: String,
        onSynced: () -> Unit = {}
    ) {
        val extra = extraRepository ?: return
        viewModelScope.launch {
            extra.saveAgreementAcceptance(version, signatureType, signatureName, signatureData)
                .onSuccess { onSynced() }
        }
    }

    fun ensureMyReferralCode(profile: UserProfile) {
        val extra = extraRepository ?: return
        viewModelScope.launch {
            extra.ensureMyReferralCode(profile)
        }
    }

    fun redeemReferralCode(rawCode: String) {
        val extra = extraRepository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                extra.redeemReferralCode(rawCode)
                    .onSuccess { bonus ->
                        _events.tryEmit("Referral applied! +₹$bonus Play Cash credited to both accounts.")
                    }
                    .onFailure { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to redeem referral code")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitDispute(
        profile: UserProfile,
        category: DisputeCategory,
        subject: String,
        description: String,
        tournamentId: String,
        tournamentTitle: String,
        proofBase64: String
    ) {
        val extra = extraRepository ?: return
        launchMutation("Dispute submitted! Staff & Admin will review it shortly.") {
            extra.submitDispute(profile, category, subject, description, tournamentId, tournamentTitle, proofBase64)
        }
    }

    fun updateDisputeStatus(ticket: DisputeTicket, newStatus: DisputeStatus, responseNote: String) {
        val extra = extraRepository ?: return
        launchMutation("Dispute marked ${newStatus.label}") {
            extra.updateDisputeStatus(ticket, newStatus, responseNote)
        }
    }

    fun deleteDispute(ticket: DisputeTicket) {
        val extra = extraRepository ?: return
        launchMutation("Dispute deleted") {
            extra.deleteDispute(ticket)
        }
    }

    fun createAiEmployee(
        name: String,
        roleTitle: String,
        specialty: AiEmployeeSpecialty,
        instructions: String,
        monthlySalary: Long = 0L
    ) {
        val extra = extraRepository ?: return
        launchMutation("AI Employee '$name' hired (₹$monthlySalary/mo)!") {
            extra.createAiEmployee(name, roleTitle, specialty, instructions, monthlySalary)
        }
    }

    fun updateAiEmployeeSalary(employee: AiEmployee, monthlySalary: Long) {
        val extra = extraRepository ?: return
        launchMutation("${employee.name} salary updated to ₹$monthlySalary/mo") {
            extra.updateAiEmployeeSalary(employee, monthlySalary)
        }
    }

    fun payAiEmployeeSalary(employee: AiEmployee, monthKey: String) {
        val extra = extraRepository ?: return
        launchMutation("${employee.name} paid ₹${employee.monthlySalary} for $monthKey") {
            extra.payAiEmployeeSalary(employee, monthKey)
        }
    }

    fun saveAiCeoPayroll(payroll: com.example.data.model.AiCeoPayroll) {
        val extra = extraRepository ?: return
        viewModelScope.launch {
            extra.saveAiCeoPayroll(payroll)
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to save AI CEO settings")
                }
        }
    }

    fun saveAiCeoSettingsWithFeedback(payroll: com.example.data.model.AiCeoPayroll, successMessage: String) {
        val extra = extraRepository ?: return
        launchMutation(successMessage) {
            extra.saveAiCeoPayroll(payroll)
        }
    }

    fun payAiCeoSalary(current: com.example.data.model.AiCeoPayroll, monthKey: String) {
        val extra = extraRepository ?: return
        launchMutation("AI CEO paid ₹${current.ceoMonthlySalary} for $monthKey") {
            extra.payAiCeoSalary(current, monthKey)
        }
    }

    fun payAllActiveAiSalaries(
        currentPayroll: com.example.data.model.AiCeoPayroll,
        employees: List<AiEmployee>,
        monthKey: String
    ) {
        val extra = extraRepository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                extra.payAllActiveAiSalaries(currentPayroll, employees, monthKey)
                    .onSuccess { count ->
                        _events.tryEmit("Paid $count AI team member(s) for $monthKey!")
                    }
                    .onFailure { err ->
                        _events.tryEmit(err.localizedMessage ?: "Payroll run failed")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveAiEmployeeReport(employee: AiEmployee, report: String) {
        val extra = extraRepository ?: return
        viewModelScope.launch {
            extra.updateAiEmployeeReport(employee, report)
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to save AI report")
                }
        }
    }

    fun toggleAiEmployeeStatus(employee: AiEmployee, active: Boolean) {
        val extra = extraRepository ?: return
        launchMutation(if (active) "${employee.name} activated" else "${employee.name} paused") {
            extra.toggleAiEmployeeStatus(employee, active)
        }
    }

    fun deleteAiEmployee(employee: AiEmployee) {
        val extra = extraRepository ?: return
        launchMutation("${employee.name} removed") {
            extra.deleteAiEmployee(employee)
        }
    }
}
