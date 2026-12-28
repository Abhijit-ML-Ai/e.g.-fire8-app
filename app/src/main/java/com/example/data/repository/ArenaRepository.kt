package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminAlert
import com.example.data.model.AppConfig
import com.example.data.model.CompletedMatch
import com.example.data.model.DefaultPolicies
import com.example.data.model.FreeFireWeapons
import com.example.data.model.Registration
import com.example.data.model.RoomCredentials
import com.example.data.model.StaffEmailGrant
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

enum class MatchOutcomeSubmission {
    WAITING_OPPONENT,
    AUTO_SETTLED,
    DISPUTED
}

data class PenaltyOutcome(
    val isPermanentBan: Boolean,
    val newStrikes: Long,
    val distributedWinnerName: String?,
    val distributedPrize: Long
)

class ArenaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "fireandwin8@gmail.com"
        private const val LEGACY_ADMIN_EMAIL = "abhijeetgaming804@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun resolveUserEmail(user: FirebaseUser): String {
        val direct = user.email?.trim().orEmpty()
        if (direct.isNotBlank()) return direct
        return user.providerData
            .firstNotNullOfOrNull { it.email?.trim()?.takeIf { email -> email.isNotBlank() } }
            .orEmpty()
    }

    private fun isBootstrappedAdminSession(): Boolean {
        val user = auth.currentUser ?: return false
        return resolveUserEmail(user).equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    }

    // --- BOOTSTRAP PROFILE & SETTINGS ---

    suspend fun ensureUserProfile(): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = currentUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val resolvedEmail = resolveUserEmail(currentUser)
            val expectedBootstrapAdmin = isBootstrappedAdminSession()
            val normalizedEmail = resolvedEmail.lowercase()
            val expectedWhitelistedStaff = if (!expectedBootstrapAdmin && normalizedEmail.contains("@")) {
                val hasEmailGrant = try {
                    db.collection("staff_emails").document(normalizedEmail).get().await().exists()
                } catch (_: Exception) {
                    false
                }
                val hasUidGrant = if (!hasEmailGrant) {
                    try {
                        db.collection("staff").document(uid).get().await().exists()
                    } catch (_: Exception) {
                        false
                    }
                } else false
                hasEmailGrant || hasUidGrant
            } else false

            if (!snap.exists()) {
                val initialRole = when {
                    expectedBootstrapAdmin -> "admin"
                    expectedWhitelistedStaff -> "staff"
                    else -> "user"
                }
                val payload = mapOf(
                    "userId" to uid,
                    "email" to resolvedEmail,
                    "displayName" to (currentUser.displayName ?: "Player").take(80),
                    "inGameName" to "",
                    "ffUid" to "",
                    "role" to initialRole,
                    "walletBalance" to 0L,
                    "winningBalance" to 0L,
                    "totalKills" to 0L,
                    "matchesPlayed" to 0L,
                    "totalEarnings" to 0L,
                    "banned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else if (expectedBootstrapAdmin && (snap.getString("role") != "admin" || snap.getString("email").isNullOrBlank())) {
                val updates = mutableMapOf<String, Any>(
                    "role" to "admin",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (snap.getString("email").isNullOrBlank() && resolvedEmail.isNotBlank()) {
                    updates["email"] = resolvedEmail
                }
                docRef.update(updates).await()
            } else if (expectedWhitelistedStaff && snap.getString("role") == "user") {
                docRef.update(
                    mapOf(
                        "role" to "staff",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (expectedBootstrapAdmin) {
                try {
                    ensureDefaultConfigInternal(uid)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, "app_config/settings")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureDefaultConfigInternal(uid: String) {
        val configRef = db.collection("app_config").document("settings")
        val snap = configRef.get().await()
        if (!snap.exists()) {
            val payload = mapOf(
                "perKillReward" to 25L,
                "commissionPercent" to 20L,
                "minDeposit" to 30L,
                "maxDeposit" to 10000L,
                "minWithdrawal" to 200L,
                "maxWithdrawal" to 10000L,
                "dailyWithdrawalLimit" to 2L,
                "referralBonus" to 5L,
                "upiId" to "9800000000",
                "upiDisplayName" to "Fire8 Esports",
                "esewaId" to "9800000000",
                "esewaAccountName" to "Fire8 Esports",
                "esewaQrBase64" to "",
                "bankName" to "",
                "bankAccountName" to "",
                "bankAccountNumber" to "",
                "bankBranch" to "",
                "bankQrBase64" to "",
                "supportEmail" to AppConfig.DEFAULT_SUPPORT_EMAIL,
                "announcement" to "Fire8 Full Map & Clash Squad Custom Rooms • Fast eSewa Payouts",
                "fairPlayPolicy" to DefaultPolicies.FAIR_PLAY,
                "roomRulesPolicy" to DefaultPolicies.ROOM_RULES,
                "commissionPolicy" to DefaultPolicies.COMMISSION,
                "walletPolicy" to DefaultPolicies.WALLET,
                "refundPolicy" to DefaultPolicies.REFUND,
                "privacyPolicy" to DefaultPolicies.PRIVACY,
                "updateEnabled" to false,
                "latestVersionCode" to 7L,
                "latestVersionName" to "1.6",
                "updateForceRequired" to true,
                "updateDownloadUrl" to AppConfig.OFFICIAL_APK_URL,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            configRef.set(payload).await()
        } else {
            val updates = mutableMapOf<String, Any>()
            if (snap.getLong("minDeposit") == 20L && snap.getLong("minWithdrawal") == 50L) {
                updates["minDeposit"] = 30L
                updates["minWithdrawal"] = 200L
            }
            if (snap.getLong("maxDeposit") == null) {
                updates["maxDeposit"] = 10000L
            }
            if (snap.getLong("maxWithdrawal") == null) {
                updates["maxWithdrawal"] = 10000L
            }
            if (snap.getLong("dailyWithdrawalLimit") == null) {
                updates["dailyWithdrawalLimit"] = 2L
            }
            if (snap.getLong("referralBonus") == null || snap.getLong("referralBonus") == 10L) {
                updates["referralBonus"] = 5L
            }
            val storedSupport = (snap.getString("supportEmail") ?: "").trim()
            if (storedSupport.isBlank() || storedSupport.equals(LEGACY_ADMIN_EMAIL, ignoreCase = true)) {
                updates["supportEmail"] = AppConfig.DEFAULT_SUPPORT_EMAIL
            }
            if (updates.isNotEmpty()) {
                updates["updatedBy"] = uid
                updates["updatedAt"] = FieldValue.serverTimestamp()
                configRef.update(updates).await()
            }
        }
    }

    // --- REALTIME STREAMS ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots().map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        )
    }

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("settings")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppConfig()
                } else {
                    AppConfig()
                }
            }

    suspend fun fetchAppConfigFromServer(): Result<AppConfig> {
        val path = "app_config/settings"
        return try {
            val snap = db.collection("app_config").document("settings")
                .get(Source.SERVER)
                .await()
            val cfg = if (snap.exists()) {
                snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppConfig()
            } else {
                AppConfig()
            }
            Result.success(cfg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeTournaments(): Flow<List<Tournament>> =
        db.collection("tournaments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeCompletedMatches(): Flow<List<CompletedMatch>> =
        db.collection("completed_matches")
            .orderBy("completedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CompletedMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeMyCompletedMatches(userId: String): Flow<List<CompletedMatch>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("completed_matches")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CompletedMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.completedAt?.seconds ?: 0L }
                }
        )
    }

    fun observeMyRegistrations(userId: String): Flow<List<Registration>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collectionGroup("registrations")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.joinedAt?.seconds ?: 0L }
                }
        )
    }

    fun observeTournamentRegistrations(tournamentId: String): Flow<List<Registration>> = flow {
        if (tournamentId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("tournaments").document(tournamentId).collection("registrations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.slotNumber }
                }
        )
    }

    fun observeRoomCredentials(tournamentId: String): Flow<RoomCredentials?> = flow {
        if (tournamentId.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("room_credentials").document("access")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(RoomCredentials::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
        )
    }

    fun observeUserTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAllTransactions(): Flow<List<WalletTransaction>> =
        db.collection("transactions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeStaffEmails(): Flow<List<StaffEmailGrant>> =
        db.collection("staff_emails")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StaffEmailGrant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    // --- USER ACTIONS ---

    suspend fun updatePlayerIdentity(
        displayName: String,
        inGameName: String,
        ffUid: String
    ): Result<Unit> {
        val cleanDisplay = displayName.trim()
        val cleanIgn = inGameName.trim()
        val cleanUid = ffUid.trim()
        if (cleanIgn.length !in 2..32) {
            return Result.failure(IllegalArgumentException("Free Fire IGN must be 2–32 characters."))
        }
        if (cleanUid.length !in 4..24 || !cleanUid.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Free Fire UID must be 4–24 digits."))
        }
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanDisplay.ifBlank { cleanIgn }.take(80),
                    "inGameName" to cleanIgn,
                    "ffUid" to cleanUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTournament(
        tournament: Tournament,
        profile: UserProfile
    ): Result<Long> {
        if (!profile.hasCompleteGameIdentity) {
            return Result.failure(IllegalArgumentException("Set your Free Fire IGN and UID in Profile first."))
        }
        if (profile.isEffectivelyBanned()) {
            val msg = if (profile.isTemporaryBanActive()) {
                "Your account is temporarily banned (1st fake-proof strike). Try again after ban expires or contact Staff."
            } else {
                "Your account is permanently banned from joining matches."
            }
            return Result.failure(IllegalStateException(msg))
        }
        if (tournament.parsedStatus != TournamentStatus.UPCOMING) {
            return Result.failure(IllegalStateException("Only upcoming matches can be joined."))
        }
        if (tournament.joinedCount >= tournament.maxSlots) {
            return Result.failure(IllegalStateException("This custom room is already full."))
        }
        if (tournament.isAutoCloseExpired()) {
            return Result.failure(IllegalStateException("This custom room timer has finished and is closing."))
        }
        if (profile.totalCombinedBalance < tournament.entryFee) {
            return Result.failure(IllegalArgumentException("Insufficient balance. Deposit ₹${tournament.entryFee - profile.totalCombinedBalance} more."))
        }

        val path = "tournaments/${tournament.id}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val tourRef = db.collection("tournaments").document(tournament.id)
            val regRef = tourRef.collection("registrations").document(uid)
            val txRef = db.collection("transactions").document()

            val assignedSlot = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val tourSnap = tx.get(tourRef)
                val existingReg = tx.get(regRef)

                if (existingReg.exists()) {
                    throw IllegalStateException("You have already joined this tournament.")
                }
                val currentStatus = tourSnap.getString("status") ?: "UPCOMING"
                if (currentStatus != "UPCOMING") {
                    throw IllegalStateException("Tournament is no longer accepting entries.")
                }
                val joined = tourSnap.getLong("joinedCount") ?: 0L
                val maxSlots = tourSnap.getLong("maxSlots") ?: 0L
                if (joined >= maxSlots) {
                    throw IllegalStateException("All slots are filled.")
                }
                val snapMode = tourSnap.getString("mode") ?: tournament.mode
                val snapCreatorRole = tourSnap.getString("creatorRole") ?: "staff"
                val snapRevealed = tourSnap.getBoolean("roomRevealed") ?: false
                if (snapMode == TournamentMode.CLASH_SQUAD.key && snapCreatorRole == "user" && !snapRevealed) {
                    val anchorMs = if (joined >= 2L) {
                        (tourSnap.getTimestamp("opponentJoinedAt")
                            ?: tourSnap.getTimestamp("updatedAt")
                            ?: tourSnap.getTimestamp("createdAt"))?.toDate()?.time
                    } else {
                        tourSnap.getTimestamp("createdAt")?.toDate()?.time
                    }
                    if (anchorMs != null && (System.currentTimeMillis() - anchorMs) >= Tournament.CS_AUTO_CLOSE_MILLIS) {
                        throw IllegalStateException("This custom room timer has finished and is closing.")
                    }
                }

                val entryFee = tourSnap.getLong("entryFee") ?: 0L
                val playCash = userSnap.getLong("walletBalance") ?: 0L
                val winCash = userSnap.getLong("winningBalance") ?: 0L
                if (playCash + winCash < entryFee) {
                    throw IllegalStateException("Insufficient wallet balance.")
                }

                val deductFromPlay = minOf(playCash, entryFee)
                val deductFromWin = entryFee - deductFromPlay
                val newPlay = playCash - deductFromPlay
                val newWin = winCash - deductFromWin
                val prevMatches = userSnap.getLong("matchesPlayed") ?: 0L
                val modeKey = tourSnap.getString("mode") ?: tournament.mode
                val isFullMap = modeKey == TournamentMode.FULL_MAP.key
                val existingSheetRaw = tourSnap.get("slotSheet") as? Map<*, *>
                val existingSheet = buildMap<String, String> {
                    existingSheetRaw?.forEach { (k, v) ->
                        val ks = k?.toString()?.trim().orEmpty()
                        val vs = v?.toString()?.trim().orEmpty()
                        if (ks.isNotEmpty() && vs.isNotEmpty()) put(ks, vs)
                    }
                }
                val nextJoinedCount = joined + 1L
                val slotNumber = if (isFullMap) {
                    val maxCount = maxSlots.toInt().coerceAtLeast(1)
                    val openSlots = (1..maxCount).filter { !existingSheet.containsKey(it.toString()) }
                    if (openSlots.isEmpty()) {
                        throw IllegalStateException("All slots are filled.")
                    }
                    openSlots.random().toLong()
                } else {
                    nextJoinedCount
                }

                if (entryFee > 0L) {
                    tx.update(
                        userRef,
                        mapOf(
                            "walletBalance" to newPlay,
                            "winningBalance" to newWin,
                            "matchesPlayed" to prevMatches + 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val tourUpdates = mutableMapOf<String, Any>(
                    "joinedCount" to nextJoinedCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isFullMap) {
                    val cleanIgn = profile.inGameName.trim().take(32)
                    val updatedSheet = existingSheet.toMutableMap().apply {
                        put(slotNumber.toString(), cleanIgn)
                    }
                    tourUpdates["slotSheet"] = updatedSheet
                }
                val isUserCsSecondSlot = modeKey == TournamentMode.CLASH_SQUAD.key &&
                    tourSnap.getString("creatorRole") == "user" &&
                    nextJoinedCount == 2L &&
                    tourSnap.getTimestamp("opponentJoinedAt") == null
                if (isUserCsSecondSlot) {
                    tourUpdates["opponentJoinedAt"] = FieldValue.serverTimestamp()
                }
                tx.update(tourRef, tourUpdates)

                tx.set(
                    regRef,
                    mapOf(
                        "tournamentId" to tournament.id,
                        "tournamentTitle" to (tourSnap.getString("title") ?: tournament.title),
                        "mode" to (tourSnap.getString("mode") ?: tournament.mode),
                        "userId" to uid,
                        "inGameName" to profile.inGameName.trim(),
                        "ffUid" to profile.ffUid.trim(),
                        "slotNumber" to slotNumber,
                        "entryPaid" to entryFee,
                        "kills" to 0L,
                        "killReward" to 0L,
                        "placementBonus" to 0L,
                        "totalPayout" to 0L,
                        "settled" to false,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (entryFee > 0L) {
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "userEmail" to profile.email,
                            "inGameName" to profile.inGameName.trim(),
                            "ffUid" to profile.ffUid.trim(),
                            "type" to "ENTRY_FEE",
                            "amount" to entryFee,
                            "status" to "COMPLETED",
                            "tournamentId" to tournament.id,
                            "note" to "Joined ${tournament.title} (Slot #$slotNumber)",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                slotNumber
            }.await()
            Result.success(assignedSlot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDepositRequest(
        profile: UserProfile,
        amount: Long,
        txnRef: String,
        senderEsewaId: String,
        senderName: String,
        minDeposit: Long,
        proofScreenshotBase64: String,
        maxDeposit: Long = 10000L,
        paymentMethod: String = "ESEWA"
    ): Result<Unit> {
        val cleanRef = txnRef.trim()
        val cleanSenderId = senderEsewaId.trim()
        val cleanName = senderName.trim()
        val cleanProof = proofScreenshotBase64.trim()
        val normalizedMethod = paymentMethod.trim().uppercase().let { if (it == "BANK") "BANK" else "ESEWA" }
        val effectiveMaxDeposit = maxOf(minDeposit, maxDeposit)
        if (amount < minDeposit) {
            return Result.failure(IllegalArgumentException("Minimum deposit is ₹$minDeposit."))
        }
        if (amount > effectiveMaxDeposit) {
            return Result.failure(IllegalArgumentException("Maximum deposit is ₹$effectiveMaxDeposit per request."))
        }
        if (cleanRef.length < 4 || cleanRef.length > 60) {
            val label = if (normalizedMethod == "BANK") "Bank Transfer Reference / Receipt ID" else "eSewa Transaction / Reference ID"
            return Result.failure(IllegalArgumentException("Enter a valid $label."))
        }
        if (cleanProof.isBlank()) {
            return Result.failure(IllegalArgumentException("Payment proof screenshot is required for deposit."))
        }
        if (cleanProof.length > 720_000) {
            return Result.failure(IllegalArgumentException("Payment proof image is too large. Please choose a smaller screenshot."))
        }
        val path = "transactions"
        return try {
            val uid = requireUserId()
            val txRef = db.collection("transactions").document()
            val depositNote = if (normalizedMethod == "BANK") {
                "Bank Transfer Deposit • Ref $cleanRef"
            } else {
                "eSewa QR Deposit • Ref $cleanRef"
            }
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to profile.email.trim().take(150),
                "inGameName" to profile.inGameName.trim().take(32),
                "ffUid" to profile.ffUid.trim().take(24),
                "type" to "DEPOSIT",
                "amount" to amount,
                "status" to "PENDING",
                "paymentMethod" to normalizedMethod,
                "esewaId" to cleanSenderId.take(100).ifBlank { null },
                "esewaName" to cleanName.take(80).ifBlank { null },
                "utrNumber" to cleanRef.take(60),
                "proofScreenshotBase64" to cleanProof,
                "note" to depositNote.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            txRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawalRequest(
        profile: UserProfile,
        amount: Long,
        esewaId: String,
        esewaName: String,
        minWithdrawal: Long,
        maxWithdrawal: Long = 10000L,
        dailyWithdrawalLimit: Long = 2L
    ): Result<Unit> {
        val cleanId = esewaId.trim()
        val cleanName = esewaName.trim()
        val effectiveMaxWithdrawal = maxOf(minWithdrawal, maxWithdrawal)
        val effectiveDailyLimit = dailyWithdrawalLimit.coerceIn(1L, 20L)
        if (profile.isEffectivelyBanned()) {
            return Result.failure(IllegalStateException("Banned accounts cannot request withdrawals. Contact Staff/Admin."))
        }
        if (amount < minWithdrawal) {
            return Result.failure(IllegalArgumentException("Minimum withdrawal is ₹$minWithdrawal."))
        }
        if (amount > effectiveMaxWithdrawal) {
            return Result.failure(IllegalArgumentException("Maximum withdrawal is ₹$effectiveMaxWithdrawal per request."))
        }
        if (cleanId.length < 4 || cleanId.length > 100) {
            return Result.failure(IllegalArgumentException("Enter a valid eSewa ID (phone or email)."))
        }
        if (cleanName.length < 2 || cleanName.length > 80) {
            return Result.failure(IllegalArgumentException("Enter the eSewa account holder name."))
        }
        if (profile.winningBalance < amount) {
            return Result.failure(IllegalArgumentException("Insufficient Winning Balance (₹${profile.winningBalance})."))
        }
        val path = "transactions"
        return try {
            val uid = requireUserId()
            // Enforce daily withdrawal cap in Nepal Time (excluding REJECTED requests).
            // Single-field equality query on userId avoids requiring a composite index.
            val existingUserTxs = db.collection("transactions")
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val nowMs = System.currentTimeMillis()
            val todayUsed = existingUserTxs.documents.count { doc ->
                val txType = (doc.getString("type") ?: "").uppercase()
                val txStatus = (doc.getString("status") ?: "").uppercase()
                val createdMs = doc.getTimestamp("createdAt")?.toDate()?.time
                txType == "WITHDRAWAL" &&
                    txStatus != "REJECTED" &&
                    createdMs != null &&
                    com.example.util.NepalTimeHelper.isSameNepalDay(createdMs, nowMs)
            }
            if (todayUsed >= effectiveDailyLimit) {
                return Result.failure(
                    IllegalStateException("Daily withdrawal limit reached ($effectiveDailyLimit/$effectiveDailyLimit today). Try again tomorrow (NPT).")
                )
            }

            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("transactions").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val isBanned = userSnap.getBoolean("banned") == true
                val banType = (userSnap.getString("banType") ?: "").uppercase()
                val banUntilMs = userSnap.getTimestamp("banUntil")?.toDate()?.time
                val effectivelyBanned = isBanned && (banType != "TEMPORARY" || banUntilMs == null || nowMs < banUntilMs)
                if (effectivelyBanned) {
                    throw IllegalStateException("Banned accounts cannot request withdrawals. Contact Staff/Admin.")
                }
                val currentWin = userSnap.getLong("winningBalance") ?: 0L
                if (currentWin < amount) {
                    throw IllegalStateException("Insufficient Winning Balance (₹$currentWin).")
                }
                tx.update(
                    userRef,
                    mapOf(
                        "winningBalance" to (currentWin - amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "userEmail" to profile.email.trim().take(150),
                        "inGameName" to profile.inGameName.trim().take(32),
                        "ffUid" to profile.ffUid.trim().take(24),
                        "type" to "WITHDRAWAL",
                        "amount" to amount,
                        "status" to "PENDING",
                        "paymentMethod" to "ESEWA",
                        "esewaId" to cleanId.take(100),
                        "esewaName" to cleanName.take(80),
                        "note" to "eSewa Withdrawal to $cleanName ($cleanId)".take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- STAFF & ADMIN ACTIONS ---

    suspend fun createTournament(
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
    ): Result<Unit> {
        val cleanTitle = title.trim()
        if (cleanTitle.length !in 3..100) {
            return Result.failure(IllegalArgumentException("Title must be 3–100 characters."))
        }
        if (maxSlots !in 2L..100L) {
            return Result.failure(IllegalArgumentException("Max slots must be between 2 and 100."))
        }
        val isUser = creatorRole == "user"
        val effectiveMode = if (isUser) TournamentMode.CLASH_SQUAD else mode
        val effectiveMaxSlots = if (effectiveMode == TournamentMode.CLASH_SQUAD) 2L else maxSlots
        val effectiveCommission = if (isUser) 20L else commissionPercent
        if (effectiveCommission !in 0L..50L) {
            return Result.failure(IllegalArgumentException("Commission must be 0%–50%."))
        }
        val cleanGuns = if (csAllGuns || csAllowedGuns.isEmpty()) {
            FreeFireWeapons.ALL_GUNS
        } else {
            csAllowedGuns.map { it.trim().take(32) }.filter { it.isNotBlank() }.distinct().take(60)
        }
        val validRounds = if (csRounds in listOf(7L, 11L, 13L, 15L)) csRounds else 13L
        val cleanEntryFee = entryFee.coerceIn(0L, 50000L)
        if (isUser && cleanEntryFee < 1L) {
            return Result.failure(IllegalArgumentException("Minimum Entry ₹1 is required to create a Clash Squad room."))
        }
        val autoUserWinPrize = Tournament.computeClashSquadWinnerPrize(cleanEntryFee, 20L)
        val effectiveWinningPrize = if (isUser) autoUserWinPrize else winningPrize.coerceIn(0L, 1000000L)

        val path = "tournaments"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("tournaments").document()
            val basePayload = mapOf(
                "title" to cleanTitle,
                "mode" to effectiveMode.key,
                "mapName" to mapName.trim().ifBlank { "Bermuda CS" }.take(40),
                "teamType" to teamType.trim().ifBlank { "4V4" }.take(20),
                "entryFee" to cleanEntryFee,
                "perKillReward" to perKillReward.coerceIn(0L, 10000L),
                "commissionPercent" to effectiveCommission,
                "winningPrize" to effectiveWinningPrize,
                "maxSlots" to effectiveMaxSlots,
                "joinedCount" to if (isUser) 1L else 0L,
                "status" to TournamentStatus.UPCOMING.key,
                "scheduledTimeText" to scheduledTimeText.trim().ifBlank { "Tonight 9:00 PM" }.take(80),
                "roomRevealed" to false,
                "rulesSummary" to rulesSummary.trim().take(1500),
                "createdBy" to uid,
                "createdByName" to createdByName.trim().take(40),
                "creatorRole" to if (creatorRole in listOf("user", "staff", "admin")) creatorRole else "staff",
                "csRounds" to validRounds,
                "csDefaultCoin" to csDefaultCoin.coerceIn(0L, 20000L),
                "csLimitedAmmo" to csLimitedAmmo,
                "csCharacterSkill" to csCharacterSkill,
                "csGunAttributes" to csGunAttributes,
                "csFallDamage" to csFallDamage,
                "csAirdrop" to csAirdrop,
                "csHeadshotOnly" to csHeadshotOnly,
                "csAllGuns" to csAllGuns,
                "csAllowedGuns" to cleanGuns,
                "slotSheet" to emptyMap<String, String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isUser) {
                val userRef = db.collection("users").document(uid)
                val regRef = docRef.collection("registrations").document(uid)
                val txRef = db.collection("transactions").document()

                db.runTransaction { tx ->
                    val userSnap = tx.get(userRef)
                    val bannedFlag = userSnap.getBoolean("banned") ?: false
                    val banType = userSnap.getString("banType") ?: ""
                    val banUntilMs = userSnap.getTimestamp("banUntil")?.toDate()?.time
                    val stillBanned = bannedFlag && (
                        !banType.equals("TEMPORARY", ignoreCase = true) ||
                            banUntilMs == null ||
                            System.currentTimeMillis() < banUntilMs
                    )
                    if (stillBanned) {
                        throw IllegalStateException("Your account is banned from creating custom rooms.")
                    }
                    val ign = (userSnap.getString("inGameName") ?: createdByName).trim()
                    val ffUid = (userSnap.getString("ffUid") ?: "").trim()
                    if (ign.length !in 2..32 || ffUid.length !in 4..24) {
                        throw IllegalArgumentException("Set your Free Fire IGN and UID before creating a custom room.")
                    }
                    val playCoins = userSnap.getLong("walletBalance") ?: 0L
                    val winCoins = userSnap.getLong("winningBalance") ?: 0L
                    val totalCoins = playCoins + winCoins
                    if (totalCoins <= 0L) {
                        throw IllegalStateException("You need coins in your wallet to create a Clash Squad room. Deposit first.")
                    }
                    if (totalCoins < cleanEntryFee) {
                        throw IllegalArgumentException("Insufficient coins (₹$totalCoins available) for ₹$cleanEntryFee entry room.")
                    }

                    val deductFromPlay = minOf(playCoins, cleanEntryFee)
                    val deductFromWin = cleanEntryFee - deductFromPlay
                    val prevMatches = userSnap.getLong("matchesPlayed") ?: 0L
                    val userEmail = userSnap.getString("email") ?: ""

                    tx.update(
                        userRef,
                        mapOf(
                            "walletBalance" to (playCoins - deductFromPlay),
                            "winningBalance" to (winCoins - deductFromWin),
                            "matchesPlayed" to (prevMatches + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(docRef, basePayload)
                    tx.set(
                        regRef,
                        mapOf(
                            "tournamentId" to docRef.id,
                            "tournamentTitle" to cleanTitle,
                            "mode" to effectiveMode.key,
                            "userId" to uid,
                            "inGameName" to ign,
                            "ffUid" to ffUid,
                            "slotNumber" to 1L,
                            "entryPaid" to cleanEntryFee,
                            "kills" to 0L,
                            "killReward" to 0L,
                            "placementBonus" to 0L,
                            "totalPayout" to 0L,
                            "settled" to false,
                            "joinedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "userEmail" to userEmail,
                            "inGameName" to ign,
                            "ffUid" to ffUid,
                            "type" to "ENTRY_FEE",
                            "amount" to cleanEntryFee,
                            "status" to "COMPLETED",
                            "tournamentId" to docRef.id,
                            "note" to "Created & Joined CS Room $cleanTitle (Slot #1)",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            } else {
                docRef.set(basePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserClashSquadSettings(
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
    ): Result<Unit> {
        val cleanTitle = title.trim()
        if (cleanTitle.length !in 3..100) {
            return Result.failure(IllegalArgumentException("Title must be 3–100 characters."))
        }
        val effectiveMaxSlots = maxOf(2L, tournament.joinedCount)
        val cleanGuns = if (csAllGuns || csAllowedGuns.isEmpty()) {
            FreeFireWeapons.ALL_GUNS
        } else {
            csAllowedGuns.map { it.trim().take(32) }.filter { it.isNotBlank() }.distinct().take(60)
        }
        val validRounds = if (csRounds in listOf(7L, 11L, 13L, 15L)) csRounds else 13L
        val autoWinPrize = Tournament.computeClashSquadWinnerPrize(tournament.entryFee, 20L)

        val path = "tournaments/${tournament.id}"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournament.id).update(
                mapOf(
                    "mapName" to mapName.trim().ifBlank { "Bermuda" }.take(40),
                    "teamType" to teamType.trim().ifBlank { "4V4" }.take(20),
                    "maxSlots" to effectiveMaxSlots,
                    "winningPrize" to autoWinPrize,
                    "scheduledTimeText" to scheduledTimeText.trim().ifBlank { "Tonight 9:00 PM" }.take(80),
                    "csRounds" to validRounds,
                    "csDefaultCoin" to csDefaultCoin.coerceIn(0L, 20000L),
                    "csLimitedAmmo" to csLimitedAmmo,
                    "csCharacterSkill" to csCharacterSkill,
                    "csGunAttributes" to csGunAttributes,
                    "csFallDamage" to csFallDamage,
                    "csAirdrop" to csAirdrop,
                    "csHeadshotOnly" to csHeadshotOnly,
                    "csAllGuns" to csAllGuns,
                    "csAllowedGuns" to cleanGuns,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelUserClashSquadMistake(tournament: Tournament): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            val uid = requireUserId()
            val tourRef = db.collection("tournaments").document(tournament.id)
            val regRef = tourRef.collection("registrations").document(uid)
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("transactions").document()

            db.runTransaction { tx ->
                val tourSnap = tx.get(tourRef)
                val regSnap = tx.get(regRef)
                val userSnap = tx.get(userRef)

                if (tourSnap.getString("createdBy") != uid) {
                    throw IllegalStateException("Only the room creator can cancel this room.")
                }
                val curStatus = tourSnap.getString("status") ?: TournamentStatus.UPCOMING.key
                if (curStatus !in listOf(TournamentStatus.UPCOMING.key, TournamentStatus.LIVE.key)) {
                    throw IllegalStateException("Only UPCOMING or LIVE rooms can be cancelled.")
                }
                val joinedCount = tourSnap.getLong("joinedCount") ?: 0L
                if (joinedCount > 1L) {
                    throw IllegalStateException("Other players have joined. Ask Staff to cancel & refund everyone.")
                }

                if (regSnap.exists() && !(regSnap.getBoolean("settled") ?: false)) {
                    val refundAmt = regSnap.getLong("entryPaid") ?: 0L
                    val curPlay = userSnap.getLong("walletBalance") ?: 0L
                    val userEmail = userSnap.getString("email") ?: ""
                    val ign = regSnap.getString("inGameName") ?: ""
                    val ffUid = regSnap.getString("ffUid") ?: ""

                    tx.update(
                        regRef,
                        mapOf(
                            "settled" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (refundAmt > 0L) {
                        tx.update(
                            userRef,
                            mapOf(
                                "walletBalance" to (curPlay + refundAmt),
                                "lastRefundTourId" to tournament.id,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            txRef,
                            mapOf(
                                "userId" to uid,
                                "userEmail" to userEmail,
                                "inGameName" to ign,
                                "ffUid" to ffUid,
                                "type" to "REFUND",
                                "amount" to refundAmt,
                                "status" to "COMPLETED",
                                "tournamentId" to tournament.id,
                                "note" to "Cancelled CS Room ${tournament.title} (Refund)",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                tx.update(
                    tourRef,
                    mapOf(
                        "status" to TournamentStatus.CANCELLED.key,
                        "cancelledAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishRoomCredentials(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        note: String,
        reveal: Boolean
    ): Result<Unit> {
        val cleanId = roomId.trim()
        val cleanPass = roomPassword.trim()
        if (cleanId.isEmpty() || cleanId.length > 40) {
            return Result.failure(IllegalArgumentException("Room ID must be 1–40 characters."))
        }
        if (cleanPass.isEmpty() || cleanPass.length > 40) {
            return Result.failure(IllegalArgumentException("Room Password must be 1–40 characters."))
        }
        val path = "tournaments/$tournamentId/room_credentials/access"
        return try {
            val uid = requireUserId()
            val tourRef = db.collection("tournaments").document(tournamentId)
            val tourSnap = tourRef.get().await()
            val isUserCs = tourSnap.getString("creatorRole") == "user" &&
                tourSnap.getString("mode") == TournamentMode.CLASH_SQUAD.key
            val joinedCount = tourSnap.getLong("joinedCount") ?: 0L
            if (isUserCs && reveal && joinedCount < 2L) {
                return Result.failure(IllegalStateException("Wait for an opponent to join first before sharing Room ID & Password."))
            }
            val isUserCsUpcoming = isUserCs &&
                tourSnap.getString("status") == TournamentStatus.UPCOMING.key

            val batch = db.batch()
            val credRef = tourRef.collection("room_credentials").document("access")

            batch.set(
                credRef,
                mapOf(
                    "roomId" to cleanId,
                    "roomPassword" to cleanPass,
                    "note" to note.trim().take(200),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val tourUpdates = mutableMapOf<String, Any>(
                "roomRevealed" to reveal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (reveal && isUserCsUpcoming) {
                tourUpdates["status"] = TournamentStatus.LIVE.key
            }
            batch.update(tourRef, tourUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentStatus(
        tournamentId: String,
        status: TournamentStatus
    ): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournamentId).update(
                mapOf(
                    "status" to status.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelAndRefundTournament(tournament: Tournament): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            val staffUid = requireUserId()
            val tourRef = db.collection("tournaments").document(tournament.id)
            val regsSnap = tourRef.collection("registrations").get().await()
            val regs = regsSnap.toObjects(Registration::class.java)

            for (reg in regs) {
                if (reg.entryPaid > 0L && !reg.settled) {
                    val userRef = db.collection("users").document(reg.userId)
                    val regRef = tourRef.collection("registrations").document(reg.userId)
                    val txRef = db.collection("transactions").document()
                    db.runTransaction { tx ->
                        val userSnap = tx.get(userRef)
                        val curPlay = userSnap.getLong("walletBalance") ?: 0L
                        val email = userSnap.getString("email") ?: ""
                        tx.update(
                            userRef,
                            mapOf(
                                "walletBalance" to (curPlay + reg.entryPaid),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(
                            regRef,
                            mapOf(
                                "settled" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            txRef,
                            mapOf(
                                "userId" to reg.userId,
                                "userEmail" to email,
                                "inGameName" to reg.inGameName,
                                "ffUid" to reg.ffUid,
                                "type" to "REFUND",
                                "amount" to reg.entryPaid,
                                "status" to "COMPLETED",
                                "tournamentId" to tournament.id,
                                "note" to "Refund for cancelled ${tournament.title}",
                                "processedBy" to staffUid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }.await()
                }
            }
            tourRef.update(
                mapOf(
                    "status" to TournamentStatus.CANCELLED.key,
                    "cancelledAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCancelledTournament(tournamentId: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            val tourRef = db.collection("tournaments").document(tournamentId)
            val tourSnap = tourRef.get().await()
            if (!tourSnap.exists()) return Result.success(Unit)
            if (tourSnap.getString("status") != TournamentStatus.CANCELLED.key) {
                return Result.failure(IllegalStateException("Only cancelled matches can be auto-removed."))
            }

            val regsSnap = tourRef.collection("registrations").get().await()
            val hasUnsettledPaidEntry = regsSnap.documents.any { doc ->
                val paid = doc.getLong("entryPaid") ?: 0L
                val settled = doc.getBoolean("settled") ?: false
                paid > 0L && !settled
            }
            if (hasUnsettledPaidEntry) {
                return Result.success(Unit)
            }
            val batch = db.batch()
            regsSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(tourRef.collection("room_credentials").document("access"))
            batch.delete(tourRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentByStaff(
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
    ): Result<Unit> {
        val cleanTitle = title.trim()
        if (cleanTitle.length !in 3..100) {
            return Result.failure(IllegalArgumentException("Title must be 3–100 characters."))
        }
        val minAllowedSlots = maxOf(2L, tournament.joinedCount)
        if (maxSlots < minAllowedSlots || maxSlots > 100L) {
            return Result.failure(IllegalArgumentException("Slots must be between $minAllowedSlots and 100."))
        }

        val effectiveMode = if (tournament.isUserCreated) TournamentMode.CLASH_SQUAD else mode
        val effectiveMaxSlots = if (effectiveMode == TournamentMode.CLASH_SQUAD) minAllowedSlots else maxSlots
        val effectiveComm = if (tournament.isUserCreated) 20L else commissionPercent.coerceIn(0L, 50L)
        val cleanEntry = entryFee.coerceIn(0L, 50000L)
        val cleanPerKill = if (effectiveMode == TournamentMode.CLASH_SQUAD) 0L else perKillReward.coerceIn(0L, 10000L)
        val effectiveWinPrize = if (effectiveMode == TournamentMode.CLASH_SQUAD) {
            Tournament.computeClashSquadWinnerPrize(cleanEntry, effectiveComm)
        } else {
            winningPrize.coerceIn(0L, 1000000L)
        }
        val cleanGuns = if (csAllGuns || csAllowedGuns.isEmpty()) {
            FreeFireWeapons.ALL_GUNS
        } else {
            csAllowedGuns.map { it.trim().take(32) }.filter { it.isNotBlank() }.distinct().take(60)
        }
        val validRounds = if (csRounds in listOf(7L, 11L, 13L, 15L)) csRounds else 13L

        val path = "tournaments/${tournament.id}"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournament.id).update(
                mapOf(
                    "title" to cleanTitle,
                    "mode" to effectiveMode.key,
                    "mapName" to mapName.trim().ifBlank { "Bermuda" }.take(40),
                    "teamType" to teamType.trim().ifBlank { if (effectiveMode == TournamentMode.CLASH_SQUAD) "1V1" else "SOLO" }.take(20),
                    "entryFee" to cleanEntry,
                    "perKillReward" to cleanPerKill,
                    "commissionPercent" to effectiveComm,
                    "winningPrize" to effectiveWinPrize,
                    "maxSlots" to effectiveMaxSlots,
                    "status" to status.key,
                    "scheduledTimeText" to scheduledTimeText.trim().ifBlank { "Tonight 9:00 PM" }.take(80),
                    "rulesSummary" to rulesSummary.trim().take(1500),
                    "csRounds" to validRounds,
                    "csDefaultCoin" to csDefaultCoin.coerceIn(0L, 20000L),
                    "csLimitedAmmo" to csLimitedAmmo,
                    "csCharacterSkill" to csCharacterSkill,
                    "csGunAttributes" to csGunAttributes,
                    "csFallDamage" to csFallDamage,
                    "csAirdrop" to csAirdrop,
                    "csHeadshotOnly" to csHeadshotOnly,
                    "csAllGuns" to csAllGuns,
                    "csAllowedGuns" to cleanGuns,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournamentByStaff(tournamentId: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            val tourRef = db.collection("tournaments").document(tournamentId)
            val tourSnap = tourRef.get().await()
            if (!tourSnap.exists()) return Result.success(Unit)

            val regsSnap = tourRef.collection("registrations").get().await()
            val batch = db.batch()
            regsSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(tourRef.collection("room_credentials").document("access"))
            batch.delete(tourRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCompletedTournament(tournamentId: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            val tourRef = db.collection("tournaments").document(tournamentId)
            val tourSnap = tourRef.get().await()
            if (!tourSnap.exists()) return Result.success(Unit)
            val status = tourSnap.getString("status") ?: ""
            if (status != TournamentStatus.COMPLETED.key) return Result.success(Unit)

            val regsSnap = tourRef.collection("registrations").get().await()
            val batch = db.batch()
            regsSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(tourRef.collection("room_credentials").document("access"))
            batch.delete(tourRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWinningScreenshot(
        tournamentId: String,
        victoryScreenshotBase64: String,
        historyScreenshotBase64: String,
        note: String
    ): Result<Unit> =
        submitMatchWinProof(tournamentId, victoryScreenshotBase64, historyScreenshotBase64, note).map { }

    suspend fun submitMatchWinProof(
        tournamentId: String,
        victoryScreenshotBase64: String,
        historyScreenshotBase64: String,
        note: String
    ): Result<MatchOutcomeSubmission> {
        val cleanVictory = victoryScreenshotBase64.trim()
        val cleanHistory = historyScreenshotBase64.trim()
        if (cleanVictory.isEmpty() || cleanVictory.length > 460_000) {
            return Result.failure(IllegalArgumentException("Please upload Proof 1 (In-Game Victory Scoreboard)."))
        }
        if (cleanHistory.isEmpty() || cleanHistory.length > 460_000) {
            return Result.failure(IllegalArgumentException("Please upload Proof 2 (Game History BOOYAH! Screen)."))
        }
        val cleanNote = note.trim().take(200)
        val path = "tournaments/$tournamentId/registrations"
        return try {
            val uid = requireUserId()
            val tourRef = db.collection("tournaments").document(tournamentId)
            val myRegRef = tourRef.collection("registrations").document(uid)
            val myUserRef = db.collection("users").document(uid)
            val regsSnap = tourRef.collection("registrations").get().await()
            val otherIds = regsSnap.documents.map { it.id }.filter { it != uid }

            val outcome = db.runTransaction { tx ->
                // All reads MUST happen before any writes
                val tourSnap = tx.get(tourRef)
                if (!tourSnap.exists()) throw IllegalStateException("Match no longer exists.")
                val modeKey = tourSnap.getString("mode") ?: TournamentMode.FULL_MAP.key
                if (modeKey != TournamentMode.CLASH_SQUAD.key) {
                    throw IllegalStateException("I Won / I Lost is only for Clash Squad matches. Full Map matches are checked manually by Staff.")
                }
                if (tourSnap.getBoolean("roomRevealed") != true) {
                    throw IllegalStateException("Host must share Room ID & Password first before submitting match result.")
                }
                val curStatus = tourSnap.getString("status") ?: TournamentStatus.UPCOMING.key
                if (curStatus !in listOf(TournamentStatus.UPCOMING.key, TournamentStatus.LIVE.key)) {
                    throw IllegalStateException("This match is already closed.")
                }

                val myRegSnap = tx.get(myRegRef)
                if (!myRegSnap.exists()) throw IllegalStateException("You have not joined this match.")
                if (myRegSnap.getBoolean("settled") == true) {
                    throw IllegalStateException("Your slot is already settled.")
                }
                val myUserSnap = tx.get(myUserRef)
                val otherRegSnaps = otherIds.associateWith { otherId ->
                    tx.get(tourRef.collection("registrations").document(otherId))
                }

                val existingWinnerId = tourSnap.getString("winnerUserId") ?: ""
                val existingLoserId = tourSnap.getString("loserUserId") ?: ""
                val alreadyDisputed = tourSnap.getBoolean("resultDisputed") ?: false
                val otherWonClaimers = otherRegSnaps.values.filter { it.getString("matchResultClaim") == "WON" }
                val otherLosers = otherRegSnaps.values.filter { it.getString("matchResultClaim") == "LOST" }

                val isConflict = alreadyDisputed ||
                    (existingWinnerId.isNotBlank() && existingWinnerId != uid) ||
                    otherWonClaimers.isNotEmpty()

                if (isConflict) {
                    tx.update(
                        myRegRef,
                        mapOf(
                            "matchResultClaim" to "WON",
                            "winningScreenshotBase64" to cleanVictory,
                            "historyScreenshotBase64" to cleanHistory,
                            "screenshotNote" to cleanNote,
                            "screenshotSubmittedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        tourRef,
                        mapOf(
                            "resultDisputed" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    return@runTransaction MatchOutcomeSubmission.DISPUTED
                }

                val allOthersLost = otherRegSnaps.isNotEmpty() && otherLosers.size == otherRegSnaps.size
                if (allOthersLost) {
                    val prize = (tourSnap.getLong("winningPrize") ?: 0L).coerceAtLeast(0L)
                    val tourTitle = tourSnap.getString("title") ?: "Custom Match"
                    val mapName = tourSnap.getString("mapName") ?: "Bermuda"
                    val teamType = tourSnap.getString("teamType") ?: "1v1"
                    val entryFee = (tourSnap.getLong("entryFee") ?: 0L).coerceAtLeast(0L)
                    val joinedCount = (tourSnap.getLong("joinedCount") ?: (otherRegSnaps.size + 1).toLong()).coerceAtLeast(0L)
                    val resolvedLoserId = existingLoserId.ifBlank { otherLosers.first().id }
                    val curWin = myUserSnap.getLong("winningBalance") ?: 0L
                    val curEarn = myUserSnap.getLong("totalEarnings") ?: 0L
                    val playerEmail = myUserSnap.getString("email") ?: ""
                    val ign = myRegSnap.getString("inGameName") ?: ""
                    val ffUid = myRegSnap.getString("ffUid") ?: ""
                    val allParticipants = (listOf(uid) + otherIds).distinct().take(100)
                    val cleanWinnerName = ign.ifBlank { "Winner" }.take(60)
                    val playerPaidMap = buildMap<String, Long> {
                        put(uid, (myRegSnap.getLong("entryPaid") ?: entryFee).coerceAtLeast(0L))
                        otherRegSnaps.forEach { (otherId, snap) ->
                            put(otherId, (snap.getLong("entryPaid") ?: entryFee).coerceAtLeast(0L))
                        }
                    }
                    val playerPayoutsMap = allParticipants.associateWith { pId ->
                        if (pId == uid) prize else 0L
                    }

                    tx.update(
                        myRegRef,
                        mapOf(
                            "matchResultClaim" to "WON",
                            "winningScreenshotBase64" to cleanVictory,
                            "historyScreenshotBase64" to cleanHistory,
                            "screenshotNote" to cleanNote,
                            "screenshotSubmittedAt" to FieldValue.serverTimestamp(),
                            "placementBonus" to prize,
                            "totalPayout" to prize,
                            "settled" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        myUserRef,
                        mapOf(
                            "winningBalance" to (curWin + prize),
                            "totalEarnings" to (curEarn + prize),
                            "lastWinTourId" to tournamentId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        tourRef,
                        mapOf(
                            "status" to TournamentStatus.COMPLETED.key,
                            "winnerUserId" to uid,
                            "loserUserId" to resolvedLoserId,
                            "resultDisputed" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        db.collection("completed_matches").document(tournamentId),
                        mapOf(
                            "title" to tourTitle.take(100),
                            "mode" to modeKey,
                            "mapName" to mapName.take(40),
                            "teamType" to teamType.take(20),
                            "entryFee" to entryFee,
                            "winningPrize" to prize,
                            "totalDistributed" to prize,
                            "joinedCount" to joinedCount,
                            "winnerUserId" to uid,
                            "winnerName" to cleanWinnerName,
                            "loserUserId" to resolvedLoserId,
                            "winnersSummary" to "Winner: $cleanWinnerName (₹$prize)".take(600),
                            "participantIds" to allParticipants,
                            "playerPaid" to playerPaidMap,
                            "playerPayouts" to playerPayoutsMap,
                            "completedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val txRef = db.collection("transactions").document()
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "userEmail" to playerEmail,
                            "inGameName" to ign,
                            "ffUid" to ffUid,
                            "type" to "WINNING",
                            "amount" to prize,
                            "status" to "COMPLETED",
                            "tournamentId" to tournamentId,
                            "note" to "Auto-Payout Winner Prize: $tourTitle".take(300),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    return@runTransaction MatchOutcomeSubmission.AUTO_SETTLED
                }

                // First WON claim — waiting for opponent to submit Loss/Win
                tx.update(
                    myRegRef,
                    mapOf(
                        "matchResultClaim" to "WON",
                        "winningScreenshotBase64" to cleanVictory,
                        "historyScreenshotBase64" to cleanHistory,
                        "screenshotNote" to cleanNote,
                        "screenshotSubmittedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (existingWinnerId.isBlank()) {
                    tx.update(
                        tourRef,
                        mapOf(
                            "winnerUserId" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                MatchOutcomeSubmission.WAITING_OPPONENT
            }.await()
            if (outcome == MatchOutcomeSubmission.AUTO_SETTLED) {
                deleteCompletedTournament(tournamentId)
            }
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitMatchLoss(
        tournamentId: String,
        note: String = "Player confirmed I Lost the Match"
    ): Result<MatchOutcomeSubmission> {
        val cleanNote = note.trim().ifBlank { "Player confirmed I Lost the Match" }.take(200)
        val path = "tournaments/$tournamentId/registrations"
        return try {
            val uid = requireUserId()
            val tourRef = db.collection("tournaments").document(tournamentId)
            val myRegRef = tourRef.collection("registrations").document(uid)
            val regsSnap = tourRef.collection("registrations").get().await()
            val otherIds = regsSnap.documents.map { it.id }.filter { it != uid }

            val outcome = db.runTransaction { tx ->
                // All reads MUST happen before any writes
                val tourSnap = tx.get(tourRef)
                if (!tourSnap.exists()) throw IllegalStateException("Match no longer exists.")
                val modeKey = tourSnap.getString("mode") ?: TournamentMode.FULL_MAP.key
                if (modeKey != TournamentMode.CLASH_SQUAD.key) {
                    throw IllegalStateException("I Won / I Lost is only for Clash Squad matches. Full Map matches are checked manually by Staff.")
                }
                if (tourSnap.getBoolean("roomRevealed") != true) {
                    throw IllegalStateException("Host must share Room ID & Password first before submitting match result.")
                }
                val curStatus = tourSnap.getString("status") ?: TournamentStatus.UPCOMING.key
                if (curStatus !in listOf(TournamentStatus.UPCOMING.key, TournamentStatus.LIVE.key)) {
                    throw IllegalStateException("This match is already closed.")
                }

                val myRegSnap = tx.get(myRegRef)
                if (!myRegSnap.exists()) throw IllegalStateException("You have not joined this match.")
                if (myRegSnap.getBoolean("settled") == true) {
                    throw IllegalStateException("Your slot is already settled.")
                }

                val otherRegSnaps = otherIds.associateWith { otherId ->
                    tx.get(tourRef.collection("registrations").document(otherId))
                }

                val existingWinnerId = tourSnap.getString("winnerUserId") ?: ""
                val resolvedWinnerId = existingWinnerId
                    .takeIf { it.isNotBlank() && it != uid && otherRegSnaps.containsKey(it) }
                    ?: otherRegSnaps.entries
                        .firstOrNull { (_, snap) -> snap.getString("matchResultClaim") == "WON" }
                        ?.key
                        .orEmpty()
                val resultDisputed = tourSnap.getBoolean("resultDisputed") ?: false
                val candidateWinnerReg = if (resolvedWinnerId.isNotBlank()) otherRegSnaps[resolvedWinnerId] else null

                val winnerHasBothProofs = candidateWinnerReg != null &&
                    candidateWinnerReg.getString("matchResultClaim") == "WON" &&
                    candidateWinnerReg.getBoolean("settled") != true &&
                    !candidateWinnerReg.getString("winningScreenshotBase64").isNullOrBlank() &&
                    !candidateWinnerReg.getString("historyScreenshotBase64").isNullOrBlank()

                val allOtherParticipantsLost = otherRegSnaps.entries
                    .filter { it.key != resolvedWinnerId }
                    .all { it.value.getString("matchResultClaim") == "LOST" }

                val shouldAutoSettleWinner = !resultDisputed && winnerHasBothProofs && allOtherParticipantsLost

                // NOTE: Do NOT call tx.get(winnerUserRef) because players cannot read another user's /users doc.
                // Writes start after all reads
                tx.update(
                    myRegRef,
                    mapOf(
                        "matchResultClaim" to "LOST",
                        "settled" to true,
                        "screenshotNote" to cleanNote,
                        "screenshotSubmittedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (shouldAutoSettleWinner && resolvedWinnerId.isNotBlank()) {
                    val prize = (tourSnap.getLong("winningPrize") ?: 0L).coerceAtLeast(0L)
                    val tourTitle = tourSnap.getString("title") ?: "Custom Match"
                    val mapName = tourSnap.getString("mapName") ?: "Bermuda"
                    val teamType = tourSnap.getString("teamType") ?: "1v1"
                    val entryFee = (tourSnap.getLong("entryFee") ?: 0L).coerceAtLeast(0L)
                    val joinedCount = (tourSnap.getLong("joinedCount") ?: (otherRegSnaps.size + 1).toLong()).coerceAtLeast(0L)
                    val winnerRegRef = tourRef.collection("registrations").document(resolvedWinnerId)
                    val winnerUserRef = db.collection("users").document(resolvedWinnerId)
                    val wIgn = candidateWinnerReg.getString("inGameName") ?: ""
                    val wFfUid = candidateWinnerReg.getString("ffUid") ?: ""
                    val cleanWinnerName = wIgn.ifBlank { "Winner" }.take(60)
                    val allParticipants = (listOf(uid, resolvedWinnerId) + otherIds).distinct().take(100)
                    val playerPaidMap = buildMap<String, Long> {
                        put(uid, (myRegSnap.getLong("entryPaid") ?: entryFee).coerceAtLeast(0L))
                        otherRegSnaps.forEach { (otherId, snap) ->
                            put(otherId, (snap.getLong("entryPaid") ?: entryFee).coerceAtLeast(0L))
                        }
                    }
                    val playerPayoutsMap = allParticipants.associateWith { pId ->
                        if (pId == resolvedWinnerId) prize else 0L
                    }

                    tx.update(
                        winnerRegRef,
                        mapOf(
                            "placementBonus" to prize,
                            "totalPayout" to prize,
                            "settled" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        winnerUserRef,
                        mapOf(
                            "winningBalance" to FieldValue.increment(prize),
                            "totalEarnings" to FieldValue.increment(prize),
                            "lastWinTourId" to tournamentId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        tourRef,
                        mapOf(
                            "status" to TournamentStatus.COMPLETED.key,
                            "winnerUserId" to resolvedWinnerId,
                            "loserUserId" to uid,
                            "resultDisputed" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        db.collection("completed_matches").document(tournamentId),
                        mapOf(
                            "title" to tourTitle.take(100),
                            "mode" to modeKey,
                            "mapName" to mapName.take(40),
                            "teamType" to teamType.take(20),
                            "entryFee" to entryFee,
                            "winningPrize" to prize,
                            "totalDistributed" to prize,
                            "joinedCount" to joinedCount,
                            "winnerUserId" to resolvedWinnerId,
                            "winnerName" to cleanWinnerName,
                            "loserUserId" to uid,
                            "winnersSummary" to "Winner: $cleanWinnerName (₹$prize)".take(600),
                            "participantIds" to allParticipants,
                            "playerPaid" to playerPaidMap,
                            "playerPayouts" to playerPayoutsMap,
                            "completedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val txRef = db.collection("transactions").document()
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to resolvedWinnerId,
                            "userEmail" to "",
                            "inGameName" to wIgn,
                            "ffUid" to wFfUid,
                            "type" to "WINNING",
                            "amount" to prize,
                            "status" to "COMPLETED",
                            "tournamentId" to tournamentId,
                            "note" to "Auto-Payout Winner Prize: $tourTitle".take(300),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    return@runTransaction MatchOutcomeSubmission.AUTO_SETTLED
                }

                val existingLoserId = tourSnap.getString("loserUserId") ?: ""
                if (existingLoserId.isBlank()) {
                    tx.update(
                        tourRef,
                        mapOf(
                            "loserUserId" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                MatchOutcomeSubmission.WAITING_OPPONENT
            }.await()
            if (outcome == MatchOutcomeSubmission.AUTO_SETTLED) {
                deleteCompletedTournament(tournamentId)
            }
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun autoCloseAndRefundExpiredCsRoom(
        tournament: Tournament,
        currentUserId: String,
        isPrivileged: Boolean
    ): Result<Unit> {
        if (isPrivileged && tournament.parsedStatus == TournamentStatus.UPCOMING) {
            return cancelAndRefundTournament(tournament)
        }
        val path = "tournaments/${tournament.id}"
        return try {
            val uid = requireUserId()
            if (uid != currentUserId) return Result.success(Unit)
            val tourRef = db.collection("tournaments").document(tournament.id)
            val regRef = tourRef.collection("registrations").document(uid)
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("transactions").document()

            db.runTransaction { tx ->
                val tourSnap = tx.get(tourRef)
                if (!tourSnap.exists()) return@runTransaction
                val status = tourSnap.getString("status") ?: "UPCOMING"
                val mode = tourSnap.getString("mode") ?: "FULL_MAP"
                if (mode != TournamentMode.CLASH_SQUAD.key) return@runTransaction
                val joinedCount = tourSnap.getLong("joinedCount") ?: 0L
                val revealed = tourSnap.getBoolean("roomRevealed") ?: false
                if (joinedCount >= 2L && revealed) return@runTransaction
                if (status != TournamentStatus.UPCOMING.key && status != TournamentStatus.CANCELLED.key) return@runTransaction

                val regSnap = tx.get(regRef)
                val needsSelfRefund = regSnap.exists() && !(regSnap.getBoolean("settled") ?: false)

                if (needsSelfRefund) {
                    val userSnap = tx.get(userRef)
                    val refundAmt = regSnap.getLong("entryPaid") ?: 0L
                    val curPlay = userSnap.getLong("walletBalance") ?: 0L
                    val userEmail = userSnap.getString("email") ?: ""
                    val ign = regSnap.getString("inGameName") ?: ""
                    val ffUid = regSnap.getString("ffUid") ?: ""

                    tx.update(
                        regRef,
                        mapOf(
                            "settled" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (refundAmt > 0L) {
                        tx.update(
                            userRef,
                            mapOf(
                                "walletBalance" to (curPlay + refundAmt),
                                "lastRefundTourId" to tournament.id,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            txRef,
                            mapOf(
                                "userId" to uid,
                                "userEmail" to userEmail,
                                "inGameName" to ign,
                                "ffUid" to ffUid,
                                "type" to "REFUND",
                                "amount" to refundAmt,
                                "status" to "COMPLETED",
                                "tournamentId" to tournament.id,
                                "note" to "10-Min Timeout Auto-Close Refund (${tournament.title})",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                if (status == TournamentStatus.UPCOMING.key) {
                    tx.update(
                        tourRef,
                        mapOf(
                            "status" to TournamentStatus.CANCELLED.key,
                            "cancelledAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun creditFullWinnerPrize(
        tournament: Tournament,
        registration: Registration
    ): Result<Unit> {
        val prize = tournament.winningPrize.coerceAtLeast(0L)
        val path = "tournaments/${tournament.id}/registrations/${registration.userId}"
        return try {
            val staffUid = requireUserId()
            val tourRef = db.collection("tournaments").document(tournament.id)
            val regRef = tourRef.collection("registrations").document(registration.userId)
            val userRef = db.collection("users").document(registration.userId)
            val txRef = db.collection("transactions").document()

            val regsSnap = tourRef.collection("registrations").get().await()
            val participantIds = regsSnap.documents.map { it.id }
                .ifEmpty { listOf(registration.userId) }
                .distinct()
                .take(100)

            db.runTransaction { tx ->
                val tourSnap = tx.get(tourRef)
                val prevReg = tx.get(regRef)
                val prevUser = tx.get(userRef)

                val oldPayout = prevReg.getLong("totalPayout") ?: 0L
                val deltaPayout = prize - oldPayout

                val curWin = prevUser.getLong("winningBalance") ?: 0L
                val curEarnings = prevUser.getLong("totalEarnings") ?: 0L
                val playerEmail = prevUser.getString("email") ?: ""
                val cleanWinnerName = registration.inGameName.ifBlank { "Winner" }.take(60)
                val loserId = tourSnap.getString("loserUserId")
                    ?.takeIf { it.isNotBlank() && it != registration.userId }
                    ?: participantIds.firstOrNull { it != registration.userId }.orEmpty()

                tx.update(
                    regRef,
                    mapOf(
                        "kills" to (prevReg.getLong("kills") ?: 0L),
                        "killReward" to 0L,
                        "placementBonus" to prize,
                        "totalPayout" to prize,
                        "settled" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "winningBalance" to (curWin + deltaPayout).coerceAtLeast(0L),
                        "totalEarnings" to (curEarnings + deltaPayout).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    tourRef,
                    mapOf(
                        "status" to TournamentStatus.COMPLETED.key,
                        "winnerUserId" to registration.userId,
                        "resultDisputed" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val fallbackFee = tournament.entryFee.coerceAtLeast(0L)
                val playerPaidMap = regsSnap.documents.associate { doc ->
                    doc.id to (doc.getLong("entryPaid") ?: fallbackFee).coerceAtLeast(0L)
                }.ifEmpty { mapOf(registration.userId to fallbackFee) }
                val playerPayoutsMap = participantIds.associateWith { pId ->
                    if (pId == registration.userId) prize else 0L
                }

                tx.set(
                    db.collection("completed_matches").document(tournament.id),
                    mapOf(
                        "title" to tournament.title.take(100),
                        "mode" to tournament.parsedMode.key,
                        "mapName" to tournament.mapName.take(40),
                        "teamType" to tournament.teamType.take(20),
                        "entryFee" to tournament.entryFee.coerceAtLeast(0L),
                        "winningPrize" to prize,
                        "totalDistributed" to prize,
                        "joinedCount" to (tourSnap.getLong("joinedCount") ?: tournament.joinedCount).coerceAtLeast(0L),
                        "winnerUserId" to registration.userId,
                        "winnerName" to cleanWinnerName,
                        "loserUserId" to loserId,
                        "winnersSummary" to "Winner: $cleanWinnerName (₹$prize)".take(600),
                        "participantIds" to participantIds,
                        "playerPaid" to playerPaidMap,
                        "playerPayouts" to playerPayoutsMap,
                        "completedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (deltaPayout > 0L) {
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to registration.userId,
                            "userEmail" to playerEmail,
                            "inGameName" to registration.inGameName,
                            "ffUid" to registration.ffUid,
                            "type" to "WINNING",
                            "amount" to deltaPayout,
                            "status" to "COMPLETED",
                            "tournamentId" to tournament.id,
                            "note" to "Verified Winner Full Prize: ${tournament.title}",
                            "processedBy" to staffUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            deleteCompletedTournament(tournament.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun penalizeFakeScreenshot(
        tournament: Tournament,
        registration: Registration,
        penaltyAmount: Long,
        reason: String
    ): Result<PenaltyOutcome> {
        val cleanPenalty = penaltyAmount.coerceIn(0L, 1000000L)
        val cleanReason = reason.trim().ifBlank { "Fake winning screenshot proof submitted" }.take(200)
        val path = "users/${registration.userId}"
        return try {
            val staffUid = requireUserId()
            val tourRef = db.collection("tournaments").document(tournament.id)
            val regRef = tourRef.collection("registrations").document(registration.userId)
            val userRef = db.collection("users").document(registration.userId)
            val penaltyTxRef = db.collection("transactions").document()
            val winTxRef = db.collection("transactions").document()

            val regsSnap = tourRef.collection("registrations").get().await()
            val otherIds = regsSnap.documents.map { it.id }.filter { it != registration.userId }

            val outcome = db.runTransaction { tx ->
                // Reads first
                val tourSnap = tx.get(tourRef)
                val fakeRegSnap = tx.get(regRef)
                val userSnap = tx.get(userRef)
                val otherRegSnaps = otherIds.associateWith { otherId ->
                    tx.get(tourRef.collection("registrations").document(otherId))
                }

                // Identify honest unsettled winner (another WON claimant in dispute, or solo unsettled opponent in 2-player CS)
                val honestWinnerEntry = otherRegSnaps.entries.firstOrNull { (_, snap) ->
                    snap.getBoolean("settled") != true && snap.getString("matchResultClaim") == "WON"
                } ?: if (tournament.parsedMode == TournamentMode.CLASH_SQUAD && otherRegSnaps.size == 1) {
                    otherRegSnaps.entries.firstOrNull { (_, snap) ->
                        snap.getBoolean("settled") != true && snap.getString("matchResultClaim") != "LOST"
                    }
                } else null

                val honestWinnerId = honestWinnerEntry?.key
                val honestWinnerRegSnap = honestWinnerEntry?.value
                val honestWinnerUserRef = honestWinnerId?.let { db.collection("users").document(it) }
                val honestWinnerUserSnap = honestWinnerUserRef?.let { tx.get(it) }

                // 2-Strike progressive ban logic: 1st offense = Temp Ban 24h, 2nd+ offense = Permanent Ban
                val curStrikes = userSnap.getLong("banStrikes") ?: 0L
                val newStrikes = curStrikes + 1L
                val isPermanent = newStrikes >= 2L
                val banType = if (isPermanent) "PERMANENT" else "TEMPORARY"
                val banUntil = if (isPermanent) {
                    null
                } else {
                    Timestamp(Date(System.currentTimeMillis() + UserProfile.TEMP_BAN_DURATION_MILLIS))
                }

                val curPlay = userSnap.getLong("walletBalance") ?: 0L
                val curWin = userSnap.getLong("winningBalance") ?: 0L
                val email = userSnap.getString("email") ?: ""

                val deductPlay = minOf(curPlay, cleanPenalty)
                val remaining = cleanPenalty - deductPlay
                val deductWin = minOf(curWin, remaining)
                val actualDeducted = deductPlay + deductWin

                // Writes
                tx.update(
                    userRef,
                    mapOf(
                        "walletBalance" to (curPlay - deductPlay).coerceAtLeast(0L),
                        "winningBalance" to (curWin - deductWin).coerceAtLeast(0L),
                        "banned" to true,
                        "banStrikes" to newStrikes,
                        "banType" to banType,
                        "banUntil" to banUntil,
                        "banReason" to cleanReason,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (fakeRegSnap.exists()) {
                    tx.update(
                        regRef,
                        mapOf(
                            "kills" to 0L,
                            "killReward" to 0L,
                            "placementBonus" to 0L,
                            "totalPayout" to 0L,
                            "settled" to true,
                            "screenshotNote" to "FAKE PROOF ($banType BAN): $cleanReason".take(200),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val banLabel = if (isPermanent) "Permanent Ban (2nd Strike)" else "Temp 24h Ban (1st Strike)"
                tx.set(
                    penaltyTxRef,
                    mapOf(
                        "userId" to registration.userId,
                        "userEmail" to email,
                        "inGameName" to registration.inGameName,
                        "ffUid" to registration.ffUid,
                        "type" to "PENALTY",
                        "amount" to actualDeducted,
                        "status" to "COMPLETED",
                        "tournamentId" to tournament.id,
                        "note" to "$banLabel & Wallet Deducted: $cleanReason".take(300),
                        "processedBy" to staffUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val prize = (tourSnap.getLong("winningPrize") ?: tournament.winningPrize).coerceAtLeast(0L)
                var distributedName: String? = null
                var distributedAmt = 0L

                if (honestWinnerId != null && honestWinnerRegSnap != null && honestWinnerUserRef != null && honestWinnerUserSnap != null) {
                    val oldPayout = honestWinnerRegSnap.getLong("totalPayout") ?: 0L
                    val deltaPayout = (prize - oldPayout).coerceAtLeast(0L)
                    val wCurWin = honestWinnerUserSnap.getLong("winningBalance") ?: 0L
                    val wCurEarn = honestWinnerUserSnap.getLong("totalEarnings") ?: 0L
                    val wEmail = honestWinnerUserSnap.getString("email") ?: ""
                    val wIgn = honestWinnerRegSnap.getString("inGameName") ?: "Winner"
                    val wFfUid = honestWinnerRegSnap.getString("ffUid") ?: ""

                    tx.update(
                        tourRef.collection("registrations").document(honestWinnerId),
                        mapOf(
                            "kills" to (honestWinnerRegSnap.getLong("kills") ?: 0L),
                            "killReward" to 0L,
                            "placementBonus" to prize,
                            "totalPayout" to prize,
                            "settled" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        honestWinnerUserRef,
                        mapOf(
                            "winningBalance" to (wCurWin + deltaPayout).coerceAtLeast(0L),
                            "totalEarnings" to (wCurEarn + deltaPayout).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (deltaPayout > 0L) {
                        tx.set(
                            winTxRef,
                            mapOf(
                                "userId" to honestWinnerId,
                                "userEmail" to wEmail,
                                "inGameName" to wIgn,
                                "ffUid" to wFfUid,
                                "type" to "WINNING",
                                "amount" to deltaPayout,
                                "status" to "COMPLETED",
                                "tournamentId" to tournament.id,
                                "note" to "Verified Winner Full Prize (Fake Opponent Rejected): ${tournament.title}".take(300),
                                "processedBy" to staffUid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (tourSnap.exists()) {
                        tx.update(
                            tourRef,
                            mapOf(
                                "status" to TournamentStatus.COMPLETED.key,
                                "winnerUserId" to honestWinnerId,
                                "loserUserId" to registration.userId,
                                "resultDisputed" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    distributedName = wIgn
                    distributedAmt = prize
                } else if (tourSnap.exists()) {
                    tx.update(
                        tourRef,
                        mapOf(
                            "status" to TournamentStatus.COMPLETED.key,
                            "loserUserId" to registration.userId,
                            "resultDisputed" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (tourSnap.exists()) {
                    val allParticipants = (listOf(registration.userId) + otherIds).distinct().take(100)
                    val cleanWinnerName = (distributedName ?: "").take(60)
                    val fallbackFee = (tourSnap.getLong("entryFee") ?: tournament.entryFee).coerceAtLeast(0L)
                    val playerPaidMap = buildMap<String, Long> {
                        put(registration.userId, (fakeRegSnap.getLong("entryPaid") ?: fallbackFee).coerceAtLeast(0L))
                        otherRegSnaps.forEach { (otherId, snap) ->
                            put(otherId, (snap.getLong("entryPaid") ?: fallbackFee).coerceAtLeast(0L))
                        }
                    }
                    val playerPayoutsMap = allParticipants.associateWith { pId ->
                        if (honestWinnerId != null && pId == honestWinnerId) distributedAmt else 0L
                    }
                    val summaryText = if (distributedName != null && distributedAmt > 0L) {
                        "Winner: $cleanWinnerName (₹$distributedAmt) • Fraud Penalized: ${registration.inGameName}"
                    } else {
                        "Fake Proof Penalized: ${registration.inGameName}"
                    }
                    tx.set(
                        db.collection("completed_matches").document(tournament.id),
                        mapOf(
                            "title" to tournament.title.take(100),
                            "mode" to tournament.parsedMode.key,
                            "mapName" to tournament.mapName.take(40),
                            "teamType" to tournament.teamType.take(20),
                            "entryFee" to tournament.entryFee.coerceAtLeast(0L),
                            "winningPrize" to prize,
                            "totalDistributed" to distributedAmt,
                            "joinedCount" to (tourSnap.getLong("joinedCount") ?: tournament.joinedCount).coerceAtLeast(0L),
                            "winnerUserId" to (honestWinnerId ?: ""),
                            "winnerName" to cleanWinnerName,
                            "loserUserId" to registration.userId,
                            "winnersSummary" to summaryText.take(600),
                            "participantIds" to allParticipants,
                            "playerPaid" to playerPaidMap,
                            "playerPayouts" to playerPayoutsMap,
                            "completedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                PenaltyOutcome(
                    isPermanentBan = isPermanent,
                    newStrikes = newStrikes,
                    distributedWinnerName = distributedName,
                    distributedPrize = distributedAmt
                )
            }.await()

            deleteCompletedTournament(tournament.id)
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun settleManualKillCount(
        tournament: Tournament,
        registration: Registration,
        manualKills: Long,
        placementBonus: Long
    ): Result<Unit> {
        if (manualKills !in 0L..100L) {
            return Result.failure(IllegalArgumentException("Kills must be between 0 and 100."))
        }
        if (placementBonus !in 0L..1000000L) {
            return Result.failure(IllegalArgumentException("Placement bonus must be ₹0–₹10,00,000."))
        }
        val path = "tournaments/${tournament.id}/registrations/${registration.userId}"
        return try {
            val staffUid = requireUserId()
            val killReward = manualKills * tournament.perKillReward
            val totalPayout = killReward + placementBonus

            val regRef = db.collection("tournaments").document(tournament.id)
                .collection("registrations").document(registration.userId)
            val userRef = db.collection("users").document(registration.userId)
            val txRef = db.collection("transactions").document()

            db.runTransaction { tx ->
                val prevReg = tx.get(regRef)
                val prevUser = tx.get(userRef)

                val oldKills = prevReg.getLong("kills") ?: 0L
                val oldPayout = prevReg.getLong("totalPayout") ?: 0L
                val deltaKills = manualKills - oldKills
                val deltaPayout = totalPayout - oldPayout

                val curWin = prevUser.getLong("winningBalance") ?: 0L
                val curKills = prevUser.getLong("totalKills") ?: 0L
                val curEarnings = prevUser.getLong("totalEarnings") ?: 0L
                val playerEmail = prevUser.getString("email") ?: ""

                tx.update(
                    regRef,
                    mapOf(
                        "kills" to manualKills,
                        "killReward" to killReward,
                        "placementBonus" to placementBonus,
                        "totalPayout" to totalPayout,
                        "settled" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "winningBalance" to (curWin + deltaPayout).coerceAtLeast(0L),
                        "totalKills" to (curKills + deltaKills).coerceAtLeast(0L),
                        "totalEarnings" to (curEarnings + deltaPayout).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (deltaPayout > 0L) {
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to registration.userId,
                            "userEmail" to playerEmail,
                            "inGameName" to registration.inGameName,
                            "ffUid" to registration.ffUid,
                            "type" to "WINNING",
                            "amount" to deltaPayout,
                            "status" to "COMPLETED",
                            "tournamentId" to tournament.id,
                            "note" to "${tournament.title}: $manualKills Kills × ₹${tournament.perKillReward} + ₹$placementBonus Bonus",
                            "processedBy" to staffUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeAndArchiveFullMapTournament(tournament: Tournament): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            requireUserId()
            val tourRef = db.collection("tournaments").document(tournament.id)
            val tourSnap = tourRef.get().await()
            if (!tourSnap.exists()) return Result.success(Unit)

            val regsSnap = tourRef.collection("registrations").get().await()
            val participantIds = regsSnap.documents.map { it.id }.distinct().take(100)
            val totalDistributed = regsSnap.documents.sumOf { (it.getLong("totalPayout") ?: 0L).coerceAtLeast(0L) }
            val topPaidRegs = regsSnap.documents
                .filter { (it.getLong("totalPayout") ?: 0L) > 0L }
                .sortedByDescending { it.getLong("totalPayout") ?: 0L }

            val primaryWinner = topPaidRegs.firstOrNull()
            val winnerUserId = primaryWinner?.id ?: (tourSnap.getString("winnerUserId") ?: "")
            val winnerName = (primaryWinner?.getString("inGameName") ?: "").take(60)
            val winnersSummary = if (topPaidRegs.isEmpty()) {
                "Completed & archived by Staff (${participantIds.size} players)"
            } else {
                topPaidRegs.take(6).joinToString(" • ") { doc ->
                    val ign = doc.getString("inGameName")?.ifBlank { "Player" } ?: "Player"
                    val payout = doc.getLong("totalPayout") ?: 0L
                    val kills = doc.getLong("kills") ?: 0L
                    if (kills > 0L) "$ign: ₹$payout (${kills}K)" else "$ign: ₹$payout"
                }
            }.take(600)

            val batch = db.batch()
            batch.update(
                tourRef,
                mapOf(
                    "status" to TournamentStatus.COMPLETED.key,
                    "winnerUserId" to winnerUserId,
                    "resultDisputed" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val fallbackFee = (tourSnap.getLong("entryFee") ?: tournament.entryFee).coerceAtLeast(0L)
            val playerPaidMap = regsSnap.documents.associate { doc ->
                doc.id to (doc.getLong("entryPaid") ?: fallbackFee).coerceAtLeast(0L)
            }
            val playerPayoutsMap = regsSnap.documents.associate { doc ->
                doc.id to (doc.getLong("totalPayout") ?: 0L).coerceAtLeast(0L)
            }
            batch.set(
                db.collection("completed_matches").document(tournament.id),
                mapOf(
                    "title" to (tourSnap.getString("title") ?: tournament.title).take(100),
                    "mode" to (tourSnap.getString("mode") ?: tournament.parsedMode.key),
                    "mapName" to (tourSnap.getString("mapName") ?: tournament.mapName).take(40),
                    "teamType" to (tourSnap.getString("teamType") ?: tournament.teamType).take(20),
                    "entryFee" to fallbackFee,
                    "winningPrize" to (tourSnap.getLong("winningPrize") ?: tournament.winningPrize).coerceAtLeast(0L),
                    "totalDistributed" to totalDistributed.coerceIn(0L, 5000000L),
                    "joinedCount" to (tourSnap.getLong("joinedCount") ?: participantIds.size.toLong()).coerceAtLeast(0L),
                    "winnerUserId" to winnerUserId,
                    "winnerName" to winnerName,
                    "loserUserId" to (tourSnap.getString("loserUserId") ?: ""),
                    "winnersSummary" to winnersSummary,
                    "participantIds" to participantIds,
                    "playerPaid" to playerPaidMap,
                    "playerPayouts" to playerPayoutsMap,
                    "completedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            deleteCompletedTournament(tournament.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun approveDeposit(transaction: WalletTransaction): Result<Unit> {
        val path = "transactions/${transaction.id}"
        return try {
            val staffUid = requireUserId()
            val txRef = db.collection("transactions").document(transaction.id)
            val userRef = db.collection("users").document(transaction.userId)
            db.runTransaction { tx ->
                val txSnap = tx.get(txRef)
                if (txSnap.getString("status") != "PENDING") {
                    throw IllegalStateException("Transaction already processed.")
                }
                val userSnap = tx.get(userRef)
                val curWallet = userSnap.getLong("walletBalance") ?: 0L
                tx.update(
                    userRef,
                    mapOf(
                        "walletBalance" to (curWallet + transaction.amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    txRef,
                    mapOf(
                        "status" to "APPROVED",
                        "processedBy" to staffUid,
                        "note" to "Deposit Approved by Staff",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            emitStaffActionAdminAlert(
                staffUid = staffUid,
                tx = transaction,
                action = "APPROVED",
                note = "Deposit Approved by Staff"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectDeposit(transaction: WalletTransaction, reason: String): Result<Unit> {
        val path = "transactions/${transaction.id}"
        return try {
            val staffUid = requireUserId()
            val cleanNote = reason.trim().ifBlank { "Invalid or unverified eSewa reference" }.take(300)
            db.collection("transactions").document(transaction.id).update(
                mapOf(
                    "status" to "REJECTED",
                    "processedBy" to staffUid,
                    "note" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            emitStaffActionAdminAlert(
                staffUid = staffUid,
                tx = transaction,
                action = "REJECTED",
                note = cleanNote
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveWithdrawal(transaction: WalletTransaction, payoutRef: String): Result<Unit> {
        val path = "transactions/${transaction.id}"
        return try {
            val staffUid = requireUserId()
            val cleanRef = payoutRef.trim()
            val targetAccount = transaction.effectiveEsewaId ?: "eSewa"
            val targetName = transaction.esewaName?.takeIf { it.isNotBlank() }?.let { "$it ($targetAccount)" } ?: targetAccount
            val rawNote = if (cleanRef.isNotBlank()) "Paid to eSewa $targetName • Ref $cleanRef" else "Withdrawal Paid to eSewa $targetName"
            val updates = mutableMapOf<String, Any>(
                "status" to "APPROVED",
                "processedBy" to staffUid,
                "note" to rawNote.take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanRef.isNotBlank()) {
                updates["utrNumber"] = cleanRef.take(60)
            }
            db.collection("transactions").document(transaction.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectWithdrawal(transaction: WalletTransaction, reason: String): Result<Unit> {
        val path = "transactions/${transaction.id}"
        return try {
            val staffUid = requireUserId()
            val txRef = db.collection("transactions").document(transaction.id)
            val userRef = db.collection("users").document(transaction.userId)
            db.runTransaction { tx ->
                val txSnap = tx.get(txRef)
                if (txSnap.getString("status") != "PENDING") {
                    throw IllegalStateException("Transaction already processed.")
                }
                val userSnap = tx.get(userRef)
                val curWin = userSnap.getLong("winningBalance") ?: 0L
                tx.update(
                    userRef,
                    mapOf(
                        "winningBalance" to (curWin + transaction.amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    txRef,
                    mapOf(
                        "status" to "REJECTED",
                        "processedBy" to staffUid,
                        "note" to reason.trim().ifBlank { "Withdrawal rejected; amount refunded" }.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            emitStaffActionAdminAlert(
                staffUid = staffUid,
                tx = transaction,
                action = "REJECTED",
                note = reason.trim().ifBlank { "Withdrawal rejected; amount refunded" }.take(300)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun emitStaffActionAdminAlert(
        staffUid: String,
        tx: WalletTransaction,
        action: String,
        note: String
    ) {
        val currentEmail = auth.currentUser?.email.orEmpty().trim()
        // Notify ONLY Admin when a Staff member acts (do not spam Admin about their own clicks).
        if (currentEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) return

        runCatching {
            val staffSnap = db.collection("users").document(staffUid).get().await()
            val staffName = staffSnap.getString("inGameName")?.takeIf { it.isNotBlank() }
                ?: staffSnap.getString("displayName")?.takeIf { it.isNotBlank() }
                ?: currentEmail.ifBlank { "Staff" }
            val staffEmail = staffSnap.getString("email")?.takeIf { it.isNotBlank() } ?: currentEmail
            val alertDoc = db.collection("admin_alerts").document()
            alertDoc.set(
                mapOf(
                    "txId" to tx.id.take(128),
                    "action" to action.take(24),
                    "txType" to tx.type.take(32),
                    "amount" to tx.amount.coerceIn(0L, 1000000L),
                    "playerName" to tx.inGameName.ifBlank { tx.userEmail }.take(80),
                    "playerEmail" to tx.userEmail.take(150),
                    "staffUid" to staffUid,
                    "staffName" to staffName.take(80),
                    "staffEmail" to staffEmail.take(150),
                    "note" to note.take(300),
                    "readByAdmin" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }.onFailure { e ->
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "admin_alerts")
        }
    }

    fun observeAdminAlerts(): Flow<List<AdminAlert>> =
        db.collection("admin_alerts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AdminAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun markAdminAlertRead(alertId: String): Result<Unit> {
        val path = "admin_alerts/$alertId"
        return try {
            db.collection("admin_alerts").document(alertId)
                .update("readByAdmin", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllAdminAlerts(alertIds: List<String>): Result<Unit> {
        return try {
            if (alertIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            alertIds.take(400).forEach { id ->
                batch.delete(db.collection("admin_alerts").document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "admin_alerts")
            Result.failure(e)
        }
    }

    // --- ADMIN-ONLY ACTIONS ---

    suspend fun updateAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/settings"
        return try {
            val uid = requireUserId()
            val cleanEsewaId = config.esewaId.trim().ifBlank { "9800000000" }.take(100)
            val cleanEsewaName = config.esewaAccountName.trim().ifBlank { "Fire8 Esports" }.take(80)
            val safeMinDep = config.minDeposit.coerceIn(1L, 100000L)
            val safeMaxDep = maxOf(safeMinDep, config.maxDeposit.coerceIn(1L, 500000L))
            val safeMinWdr = config.minWithdrawal.coerceIn(1L, 100000L)
            val safeMaxWdr = maxOf(safeMinWdr, config.maxWithdrawal.coerceIn(1L, 500000L))
            val payload = mapOf(
                "perKillReward" to config.perKillReward.coerceIn(0L, 10000L),
                "commissionPercent" to config.commissionPercent.coerceIn(0L, 50L),
                "minDeposit" to safeMinDep,
                "maxDeposit" to safeMaxDep,
                "minWithdrawal" to safeMinWdr,
                "maxWithdrawal" to safeMaxWdr,
                "dailyWithdrawalLimit" to config.dailyWithdrawalLimit.coerceIn(1L, 20L),
                "referralBonus" to config.referralBonus.coerceIn(0L, 1000L),
                "upiId" to cleanEsewaId,
                "upiDisplayName" to cleanEsewaName,
                "esewaId" to cleanEsewaId,
                "esewaAccountName" to cleanEsewaName,
                "esewaQrBase64" to config.esewaQrBase64.take(350000),
                "bankName" to config.bankName.trim().take(80),
                "bankAccountName" to config.bankAccountName.trim().take(80),
                "bankAccountNumber" to config.bankAccountNumber.trim().take(60),
                "bankBranch" to config.bankBranch.trim().take(80),
                "bankQrBase64" to config.bankQrBase64.take(350000),
                "supportEmail" to config.supportEmail.trim().ifBlank { AppConfig.DEFAULT_SUPPORT_EMAIL }.take(150),
                "announcement" to config.announcement.trim().take(500),
                "fairPlayPolicy" to config.fairPlayPolicy.trim().take(4000),
                "roomRulesPolicy" to config.roomRulesPolicy.trim().take(4000),
                "commissionPolicy" to config.commissionPolicy.trim().take(4000),
                "walletPolicy" to config.walletPolicy.trim().take(4000),
                "refundPolicy" to config.refundPolicy.trim().take(4000),
                "privacyPolicy" to config.privacyPolicy.trim().take(4000),
                "updateEnabled" to config.updateEnabled,
                "latestVersionCode" to config.latestVersionCode.coerceIn(1L, 1000000L),
                "latestVersionName" to config.latestVersionName.trim().ifBlank { "1.0" }.take(40),
                "updateForceRequired" to config.updateForceRequired,
                "updateDownloadUrl" to config.normalizedUpdateDownloadUrl.take(500),
                "updateMessage" to config.updateMessage.trim().take(500),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("settings").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserRole(targetUser: UserProfile, newRole: UserRole): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            val userRef = db.collection("users").document(targetUser.userId)
            val staffRef = db.collection("staff").document(targetUser.userId)
            val adminRef = db.collection("admins").document(targetUser.userId)
            val cleanEmail = targetUser.email.trim().lowercase()
            val staffEmailRef = if (cleanEmail.contains("@")) {
                db.collection("staff_emails").document(cleanEmail)
            } else null

            batch.update(
                userRef,
                mapOf(
                    "role" to newRole.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val grantPayload = mapOf(
                "userId" to targetUser.userId,
                "email" to targetUser.email,
                "grantedBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            when (newRole) {
                UserRole.USER -> {
                    batch.delete(staffRef)
                    batch.delete(adminRef)
                    if (staffEmailRef != null) batch.delete(staffEmailRef)
                }
                UserRole.STAFF -> {
                    batch.set(staffRef, grantPayload)
                    batch.delete(adminRef)
                    if (staffEmailRef != null) {
                        batch.set(
                            staffEmailRef,
                            mapOf(
                                "email" to cleanEmail,
                                "label" to targetUser.inGameName.ifBlank { targetUser.displayName }.ifBlank { "Staff" }.take(60),
                                "grantedBy" to adminUid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                UserRole.ADMIN -> {
                    batch.set(adminRef, grantPayload)
                    batch.delete(staffRef)
                    if (staffEmailRef != null) batch.delete(staffEmailRef)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertStaffEmail(
        oldEmail: String?,
        newEmail: String,
        label: String,
        existingUsers: List<UserProfile>
    ): Result<Unit> {
        val cleanNew = newEmail.trim().lowercase()
        val emailRegex = Regex("^[^/\\s@]+@[^/\\s@]+\\.[^/\\s@]+$")
        if (!emailRegex.matches(cleanNew) || cleanNew.length > 150) {
            return Result.failure(IllegalArgumentException("Enter a valid Gmail address (e.g. staff@gmail.com)."))
        }
        if (cleanNew == BOOTSTRAPPED_ADMIN_EMAIL) {
            return Result.failure(IllegalArgumentException("The Admin Gmail already has full Admin & Staff access."))
        }
        val cleanOld = oldEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() && it != cleanNew }
        val path = "staff_emails/$cleanNew"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()

            if (cleanOld != null) {
                batch.delete(db.collection("staff_emails").document(cleanOld))
                existingUsers.filter {
                    it.email.equals(cleanOld, ignoreCase = true) && it.parsedRole == UserRole.STAFF
                }.forEach { oldStaffUser ->
                    batch.update(
                        db.collection("users").document(oldStaffUser.userId),
                        mapOf(
                            "role" to "user",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.delete(db.collection("staff").document(oldStaffUser.userId))
                }
            }

            batch.set(
                db.collection("staff_emails").document(cleanNew),
                mapOf(
                    "email" to cleanNew,
                    "label" to label.trim().ifBlank { "Staff Moderator" }.take(60),
                    "grantedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            existingUsers.filter {
                it.email.equals(cleanNew, ignoreCase = true) && it.parsedRole == UserRole.USER
            }.forEach { matchedUser ->
                batch.update(
                    db.collection("users").document(matchedUser.userId),
                    mapOf(
                        "role" to "staff",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("staff").document(matchedUser.userId),
                    mapOf(
                        "userId" to matchedUser.userId,
                        "email" to matchedUser.email,
                        "grantedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeStaffEmail(
        email: String,
        existingUsers: List<UserProfile>
    ): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid Gmail address."))
        }
        val path = "staff_emails/$cleanEmail"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("staff_emails").document(cleanEmail))
            existingUsers.filter {
                it.email.equals(cleanEmail, ignoreCase = true) && it.parsedRole == UserRole.STAFF
            }.forEach { staffUser ->
                batch.update(
                    db.collection("users").document(staffUser.userId),
                    mapOf(
                        "role" to "user",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.delete(db.collection("staff").document(staffUser.userId))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleUserBan(targetUser: UserProfile, banned: Boolean): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            requireUserId()
            val payload = if (banned) {
                mapOf(
                    "banned" to true,
                    "banType" to "PERMANENT",
                    "banUntil" to null,
                    "banStrikes" to maxOf(targetUser.banStrikes, 2L),
                    "banReason" to "Restricted by Admin/Staff",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                // If lifting a permanent ban (2+ strikes), reset strikes to 0; if lifting a 1st temp ban, preserve 1 strike so repeat offense is permanent.
                val nextStrikes = if (targetUser.isPermanentBan) 0L else targetUser.banStrikes
                mapOf(
                    "banned" to false,
                    "banType" to "",
                    "banUntil" to null,
                    "banStrikes" to nextStrikes,
                    "banReason" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("users").document(targetUser.userId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyManualPenalty(
        targetUser: UserProfile,
        penaltyType: String,
        durationHours: Long,
        penaltyAmount: Long,
        reason: String
    ): Result<Pair<Long, String>> {
        val cleanPenalty = penaltyAmount.coerceIn(0L, 1000000L)
        val cleanHours = durationHours.coerceIn(1L, 720L)
        val cleanReason = reason.trim().ifBlank { "Manual penalty by Staff/Admin" }.take(200)
        val path = "users/${targetUser.userId}"
        return try {
            val staffUid = requireUserId()
            val userRef = db.collection("users").document(targetUser.userId)
            val txRef = db.collection("transactions").document()

            val resultPair = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val curPlay = userSnap.getLong("walletBalance") ?: 0L
                val curWin = userSnap.getLong("winningBalance") ?: 0L
                val curStrikes = userSnap.getLong("banStrikes") ?: 0L
                val email = userSnap.getString("email") ?: targetUser.email
                val ign = userSnap.getString("inGameName") ?: targetUser.inGameName
                val ffUid = userSnap.getString("ffUid") ?: targetUser.ffUid

                val deductPlay = minOf(curPlay, cleanPenalty)
                val remaining = cleanPenalty - deductPlay
                val deductWin = minOf(curWin, remaining)
                val actualDeducted = deductPlay + deductWin

                val updates = mutableMapOf<String, Any?>(
                    "walletBalance" to (curPlay - deductPlay).coerceAtLeast(0L),
                    "winningBalance" to (curWin - deductWin).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                val summaryLabel = when (penaltyType) {
                    "PERMANENT" -> {
                        updates["banned"] = true
                        updates["banType"] = "PERMANENT"
                        updates["banUntil"] = null
                        updates["banStrikes"] = maxOf(curStrikes + 1L, 2L)
                        updates["banReason"] = cleanReason
                        "Permanent Ban"
                    }
                    "TEMPORARY" -> {
                        val untilDate = Date(System.currentTimeMillis() + cleanHours * 3_600_000L)
                        updates["banned"] = true
                        updates["banType"] = "TEMPORARY"
                        updates["banUntil"] = Timestamp(untilDate)
                        updates["banStrikes"] = curStrikes + 1L
                        updates["banReason"] = cleanReason
                        "Temp Ban (${cleanHours}h)"
                    }
                    else -> {
                        "Wallet Penalty"
                    }
                }

                tx.update(userRef, updates)
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to targetUser.userId,
                        "userEmail" to email,
                        "inGameName" to ign,
                        "ffUid" to ffUid,
                        "type" to "PENALTY",
                        "amount" to actualDeducted,
                        "status" to "COMPLETED",
                        "note" to "$summaryLabel: $cleanReason".take(300),
                        "processedBy" to staffUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                actualDeducted to summaryLabel
            }.await()
            Result.success(resultPair)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearExpiredTemporaryBanIfNeeded(profile: UserProfile): Result<Unit> {
        if (!profile.banned || !profile.isTemporaryBan || profile.isTemporaryBanActive()) {
            return Result.success(Unit)
        }
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            if (uid != profile.userId) return Result.success(Unit)
            db.collection("users").document(uid).update(
                mapOf(
                    "banned" to false,
                    "banType" to "",
                    "banUntil" to null,
                    "banReason" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustUserWallet(
        targetUser: UserProfile,
        newPlayBalance: Long,
        newWinBalance: Long
    ): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            requireUserId()
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "walletBalance" to newPlayBalance.coerceIn(0L, 10000000L),
                    "winningBalance" to newWinBalance.coerceIn(0L, 10000000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
