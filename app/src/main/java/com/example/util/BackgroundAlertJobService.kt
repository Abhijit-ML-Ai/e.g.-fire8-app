package com.example.util

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Play-policy friendly background sync job using Android JobScheduler.
 * Checks Firestore for newly revealed Room IDs, match reminders, Admin alerts, and app updates
 * even if the OS stops the app process after the user presses Back or goes to Home.
 */
class BackgroundAlertJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val ctx = applicationContext
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            try {
                BackgroundAlertMonitor.performOneShotBackgroundCheck(ctx)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    companion object {
        private const val PERIODIC_JOB_ID = 80811
        private const val IMMEDIATE_JOB_ID = 80812
        private const val PERIODIC_INTERVAL_MS = 15L * 60L * 1000L

        fun schedulePeriodic(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (scheduler.getPendingJob(PERIODIC_JOB_ID) != null) return
            val component = ComponentName(context, BackgroundAlertJobService::class.java)
            val info = JobInfo.Builder(PERIODIC_JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(PERIODIC_INTERVAL_MS)
                .setPersisted(true)
                .build()
            runCatching { scheduler.schedule(info) }
        }

        fun scheduleQuickCheck(context: Context, delayMs: Long = 10_000L) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val component = ComponentName(context, BackgroundAlertJobService::class.java)
            val info = JobInfo.Builder(IMMEDIATE_JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setMinimumLatency(delayMs.coerceAtLeast(1_000L))
                .setOverrideDeadline(delayMs.coerceAtLeast(1_000L) + 30_000L)
                .build()
            runCatching { scheduler.schedule(info) }
        }
    }
}
