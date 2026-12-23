package com.example.util

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Quiet dataSync Foreground Service that keeps Firestore live alert listeners
 * running continuously while Fire8 is minimized, in the background, or while
 * playing Free Fire — so Room ID & Password, new public matches, Admin alerts,
 * and reminders ALWAYS trigger immediately as top heads-up notifications.
 */
class AlertSyncForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var heartbeatJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundSafe()
        BackgroundAlertMonitor.start(applicationContext)
        startBackupPollingLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundSafe()
        BackgroundAlertMonitor.start(applicationContext)
        startBackupPollingLoop()
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ dataSync quota safety: schedule JobScheduler fallback and stop gracefully.
        BackgroundAlertJobService.scheduleQuickCheck(applicationContext, 10_000L)
        stopSelf(startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // Even if the user swipes Fire8 away from Recents, schedule an immediate check!
        BackgroundAlertJobService.scheduleQuickCheck(applicationContext, 5_000L)
    }

    override fun onDestroy() {
        heartbeatJob?.cancel()
        super.onDestroy()
    }

    private fun startForegroundSafe() {
        val notification = RoomNotificationHelper.buildForegroundMonitorNotification(this)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    RoomNotificationHelper.MONITOR_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(RoomNotificationHelper.MONITOR_NOTIFICATION_ID, notification)
            }
        }
    }

    private fun startBackupPollingLoop() {
        if (heartbeatJob?.isActive == true) return
        heartbeatJob = serviceScope.launch {
            while (isActive) {
                delay(BACKUP_CHECK_INTERVAL_MS)
                val signedIn = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
                if (!signedIn) {
                    stopSelf()
                    break
                }
                runCatching {
                    BackgroundAlertMonitor.performOneShotBackgroundCheck(applicationContext)
                }
            }
        }
    }

    companion object {
        private const val ACTION_STOP = "com.example.ACTION_STOP_ALERT_MONITOR"
        private const val BACKUP_CHECK_INTERVAL_MS = 45_000L

        fun start(context: Context) {
            val appCtx = context.applicationContext
            if (!RoomNotificationHelper.hasNotificationPermission(appCtx)) return
            val intent = Intent(appCtx, AlertSyncForegroundService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, AlertSyncForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { appCtx.stopService(intent) }
        }
    }
}
