package com.example.util

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AdminAlert
import com.example.data.model.AppConfig
import com.example.data.model.Registration
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.ArenaRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Process-scoped Firestore alert monitor.
 * Unlike Compose LaunchedEffect + collectAsStateWithLifecycle(), this keeps listening
 * even when the user presses Back, navigates to the Home screen, or switches into Free Fire.
 */
object BackgroundAlertMonitor {
    private const val TAG = "BackgroundAlertMonitor"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var currentUid: String? = null
    @Volatile
    private var isAdminUser: Boolean = false
    @Volatile
    private var authListenerRegistered = false

    private var configListener: ListenerRegistration? = null
    private var profileListener: ListenerRegistration? = null
    private var registrationsListener: ListenerRegistration? = null
    private var tournamentsListener: ListenerRegistration? = null
    private var adminAlertsListener: ListenerRegistration? = null

    private var latestRegistrations: List<Registration> = emptyList()
    private var latestTournaments: List<Tournament> = emptyList()

    private fun resolveDb(context: Context): FirebaseFirestore? = runCatching {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }.getOrNull()

    fun start(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        RoomNotificationHelper.ensureChannel(ctx)

        if (!authListenerRegistered) {
            authListenerRegistered = true
            runCatching {
                val auth = Firebase.auth
                auth.addAuthStateListener { firebaseAuth ->
                    syncAuthUser(ctx, firebaseAuth)
                }
                syncAuthUser(ctx, auth)
            }.onFailure {
                Log.w(TAG, "Firebase auth not ready yet", it)
            }
        } else {
            runCatching { syncAuthUser(ctx, Firebase.auth) }
        }
    }

    @Synchronized
    private fun syncAuthUser(context: Context, auth: FirebaseAuth) {
        val user = auth.currentUser
        val uid = user?.uid
        val email = user?.email?.trim().orEmpty().ifBlank {
            user?.providerData?.firstNotNullOfOrNull { it.email?.trim()?.takeIf { e -> e.isNotBlank() } }.orEmpty()
        }

        if (uid == currentUid) {
            if (uid != null && tournamentsListener == null) {
                attachListeners(context, uid, email)
            }
            return
        }

        detachListeners()
        currentUid = uid
        isAdminUser = email.equals(ArenaRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        latestRegistrations = emptyList()
        latestTournaments = emptyList()

        attachConfigListener(context)
        if (uid != null) {
            attachListeners(context, uid, email)
            BackgroundAlertJobService.schedulePeriodic(context)
            AlertSyncForegroundService.start(context)
        } else {
            AlertSyncForegroundService.stop(context)
        }
    }

    private fun attachConfigListener(context: Context) {
        configListener?.remove()
        val db = resolveDb(context) ?: return
        configListener = db.collection("app_config").document("settings")
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
                val cfg = runCatching {
                    snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrNull() ?: return@addSnapshotListener
                handleAppConfigUpdate(context, cfg)
            }
    }

    private fun attachListeners(context: Context, uid: String, email: String) {
        val db = resolveDb(context) ?: return
        val bootstrapAdmin = email.equals(ArenaRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        if (bootstrapAdmin) {
            isAdminUser = true
            attachAdminAlertsListener(context, db)
        }

        profileListener?.remove()
        profileListener = db.collection("users").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
                val profile = runCatching {
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrNull() ?: return@addSnapshotListener
                val adminNow = bootstrapAdmin || profile.parsedRole == UserRole.ADMIN
                if (adminNow && !isAdminUser) {
                    isAdminUser = true
                    attachAdminAlertsListener(context, db)
                } else if (!adminNow && isAdminUser && !bootstrapAdmin) {
                    isAdminUser = false
                    adminAlertsListener?.remove()
                    adminAlertsListener = null
                }
            }

        registrationsListener?.remove()
        registrationsListener = db.collectionGroup("registrations")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                latestRegistrations = runCatching {
                    snap.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrDefault(emptyList())
                evaluateRoomAlertsAndReminders(context, db)
            }

        tournamentsListener?.remove()
        tournamentsListener = db.collection("tournaments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val tours = runCatching {
                    snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrDefault(emptyList())
                latestTournaments = tours
                detectNewPublishedMatches(context, tours, uid)
                evaluateRoomAlertsAndReminders(context, db)
            }
    }

    private fun detectNewPublishedMatches(context: Context, tours: List<Tournament>, currentUid: String) {
        if (!RoomNotificationHelper.isPublicTournamentsSeeded(context)) {
            RoomNotificationHelper.addSeenPublicTournamentIds(context, tours.map { it.id })
            return
        }
        val seenIds = RoomNotificationHelper.getSeenPublicTournamentIds(context)
        val brandNew = tours.filter { tour ->
            tour.id.isNotBlank() &&
                !seenIds.contains(tour.id) &&
                tour.parsedStatus == TournamentStatus.UPCOMING &&
                tour.createdBy != currentUid
        }
        RoomNotificationHelper.addSeenPublicTournamentIds(context, tours.map { it.id })
        brandNew.take(2).forEach { tour ->
            RoomNotificationHelper.showNewMatchPublishedNotification(
                context = context,
                tournamentId = tour.id,
                tournamentTitle = tour.title,
                teamType = tour.teamType,
                entryFee = tour.entryFee,
                winningPrize = tour.winningPrize,
                scheduledTimeText = tour.scheduledTimeText
            )
        }
    }

    private fun attachAdminAlertsListener(context: Context, db: FirebaseFirestore) {
        if (adminAlertsListener != null) return
        adminAlertsListener = db.collection("admin_alerts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val alerts = runCatching {
                    snap.toObjects(AdminAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrDefault(emptyList())
                handleAdminAlerts(context, alerts)
            }
    }

    @Synchronized
    private fun detachListeners() {
        configListener?.remove()
        configListener = null
        profileListener?.remove()
        profileListener = null
        registrationsListener?.remove()
        registrationsListener = null
        tournamentsListener?.remove()
        tournamentsListener = null
        adminAlertsListener?.remove()
        adminAlertsListener = null
    }

    private fun evaluateRoomAlertsAndReminders(context: Context, db: FirebaseFirestore) {
        val regs = latestRegistrations
        val tours = latestTournaments
        if (regs.isEmpty() || tours.isEmpty()) return

        val toursById = tours.associateBy { it.id }
        val alertedIds = RoomNotificationHelper.getAlertedTournamentIds(context)

        regs.forEach { reg ->
            val tour = toursById[reg.tournamentId] ?: return@forEach
            if (tour.parsedStatus == TournamentStatus.CANCELLED || reg.settled) return@forEach

            // Auto-schedule match reminder for upcoming joined matches
            MatchReminderHelper.autoScheduleForJoinedMatch(context, tour, reg)

            // Fire loud Room Ready HUD alert (even when app is in background / on Home screen)
            if (tour.roomRevealed && !alertedIds.contains(tour.id)) {
                RoomNotificationHelper.markTournamentAlerted(context, tour.id)
                scope.launch {
                    val creds = fetchRoomCredentialsBestEffort(db, tour.id)
                    RoomNotificationHelper.showRoomReadyNotification(
                        context = context,
                        tournamentId = tour.id,
                        tournamentTitle = tour.title,
                        slotNumber = reg.slotNumber,
                        isFullMap = tour.parsedMode == TournamentMode.FULL_MAP,
                        roomId = creds?.roomId,
                        roomPassword = creds?.roomPassword,
                        teamType = tour.teamType
                    )
                }
            }
        }
    }

    private fun handleAppConfigUpdate(context: Context, cfg: AppConfig) {
        val updateAvailable = cfg.isUpdateAvailableFor(
            installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
            installedVersionName = BuildConfig.VERSION_NAME
        )
        if (!updateAvailable) return
        val versionKey = "${cfg.latestVersionCode}_${cfg.latestVersionName}_${cfg.updatedAt?.seconds ?: 0L}"
        if (RoomNotificationHelper.getAlertedUpdateVersionKey(context) != versionKey) {
            RoomNotificationHelper.markUpdateAlerted(context, versionKey)
            RoomNotificationHelper.showAppUpdateNotification(
                context = context,
                versionName = cfg.latestVersionName,
                versionCode = cfg.latestVersionCode,
                message = cfg.updateMessage,
                downloadUrl = cfg.normalizedUpdateDownloadUrl,
                isMandatory = cfg.updateForceRequired
            )
        }
    }

    private fun handleAdminAlerts(context: Context, alerts: List<AdminAlert>) {
        if (alerts.isEmpty()) return
        val alertedIds = RoomNotificationHelper.getAlertedAdminAlertIds(context)
        alerts.filter { !it.readByAdmin && !alertedIds.contains(it.id) }.forEach { alert ->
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
    }

    /**
     * One-shot check invoked by BackgroundAlertJobService when Android wakes the app up
     * after the user pressed Back, went to Home, or after process recreation.
     */
    suspend fun performOneShotBackgroundCheck(context: Context) {
        RoomNotificationHelper.ensureChannel(context)
        val db = resolveDb(context) ?: return

        // 1. Check app update config
        runCatching {
            val snap = db.collection("app_config").document("settings").get(Source.SERVER).await()
            snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.let { cfg ->
                handleAppConfigUpdate(context, cfg)
            }
        }

        val user = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return
        val uid = user.uid
        val email = user.email?.trim().orEmpty().ifBlank {
            user.providerData.firstNotNullOfOrNull { it.email?.trim()?.takeIf { e -> e.isNotBlank() } }.orEmpty()
        }

        // 2. Check ALL tournaments (for newly published public custom matches) + joined rooms & auto-reminders
        runCatching {
            val toursSnap = db.collection("tournaments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get(Source.SERVER)
                .await()
            val tours = toursSnap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            detectNewPublishedMatches(context, tours, uid)

            val regsSnap = db.collectionGroup("registrations")
                .whereEqualTo("userId", uid)
                .get(Source.SERVER)
                .await()
            val regs = regsSnap.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (regs.isNotEmpty()) {
                val toursById = tours.associateBy { it.id }
                val alertedIds = RoomNotificationHelper.getAlertedTournamentIds(context)
                regs.forEach { reg ->
                    val tour = toursById[reg.tournamentId] ?: return@forEach
                    if (tour.parsedStatus == TournamentStatus.CANCELLED || reg.settled) return@forEach
                    MatchReminderHelper.autoScheduleForJoinedMatch(context, tour, reg)
                    if (tour.roomRevealed && !alertedIds.contains(tour.id)) {
                        RoomNotificationHelper.markTournamentAlerted(context, tour.id)
                        val creds = fetchRoomCredentialsBestEffort(db, tour.id)
                        RoomNotificationHelper.showRoomReadyNotification(
                            context = context,
                            tournamentId = tour.id,
                            tournamentTitle = tour.title,
                            slotNumber = reg.slotNumber,
                            isFullMap = tour.parsedMode == TournamentMode.FULL_MAP,
                            roomId = creds?.roomId,
                            roomPassword = creds?.roomPassword,
                            teamType = tour.teamType
                        )
                    }
                }
            }
        }

        // 3. Check Admin Staff Alerts if Admin
        val bootstrapAdmin = email.equals(ArenaRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        val roleIsAdmin = bootstrapAdmin || runCatching {
            val profileSnap = db.collection("users").document(uid).get(Source.SERVER).await()
            profileSnap.toObject(UserProfile::class.java)?.parsedRole == UserRole.ADMIN
        }.getOrDefault(false)

        if (roleIsAdmin) {
            runCatching {
                val alertSnap = db.collection("admin_alerts")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(40)
                    .get(Source.SERVER)
                    .await()
                val alerts = alertSnap.toObjects(AdminAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                handleAdminAlerts(context, alerts)
            }
        }
    }

    private suspend fun fetchRoomCredentialsBestEffort(
        db: FirebaseFirestore,
        tournamentId: String
    ): RoomCredentials? = runCatching {
        val snap = db.collection("tournaments")
            .document(tournamentId)
            .collection("room_credentials")
            .document("access")
            .get(Source.SERVER)
            .await()
        if (snap.exists()) {
            snap.toObject(RoomCredentials::class.java)
        } else null
    }.getOrNull()
}
