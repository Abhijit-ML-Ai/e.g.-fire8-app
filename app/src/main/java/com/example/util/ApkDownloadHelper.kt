package com.example.util

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Live state for an in-app Fire8 APK download via Android's DownloadManager.
 */
sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()

    data class Downloading(
        val downloadId: Long,
        val versionName: String,
        val fileName: String,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadState()

    data class Completed(
        val downloadId: Long,
        val versionName: String,
        val fileName: String
    ) : ApkDownloadState()

    data class Failed(
        val versionName: String,
        val message: String
    ) : ApkDownloadState()
}

/**
 * Downloads Fire8.apk right inside the app using Android's DownloadManager (zero browser
 * redirect for direct APK links, zero restricted install or storage permissions).
 * Shows both live in-app progress and a system notification, then hands off cleanly to
 * Android's system package installer / Downloads UI when complete.
 */
object ApkDownloadHelper {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _downloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val downloadState: StateFlow<ApkDownloadState> = _downloadState.asStateFlow()

    @Volatile
    private var pollingJob: Job? = null

    fun resetState() {
        pollingJob?.cancel()
        pollingJob = null
        _downloadState.value = ApkDownloadState.Idle
    }

    /**
     * Backwards-compatible wrapper that starts the tracked in-app download.
     * @return true if enqueued with DownloadManager, false if opened in browser fallback.
     */
    fun downloadApkWithNotification(
        context: Context,
        rawUrl: String,
        versionName: String
    ): Boolean = startInAppDownload(context, rawUrl, versionName)

    /**
     * Enqueues the APK download via DownloadManager and tracks live progress in [downloadState].
     * @return true if enqueued directly inside the app via DownloadManager, false if browser fallback was used.
     */
    fun startInAppDownload(
        context: Context,
        rawUrl: String,
        versionName: String
    ): Boolean {
        val appContext = context.applicationContext
        val cleanUrl = rawUrl.trim()
        val uri = runCatching { Uri.parse(cleanUrl) }.getOrNull() ?: run {
            _downloadState.value = ApkDownloadState.Failed(
                versionName = versionName.ifBlank { "latest" },
                message = "Invalid update download link. Contact Admin."
            )
            return false
        }
        val safeVersion = versionName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "latest" }
        val fileName = "Fire8-v$safeVersion.apk"
        val lowerUrl = cleanUrl.lowercase()
        val isDirectApk = lowerUrl.contains(".apk") || lowerUrl.contains("/releases/download/")
        val manager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

        if (isDirectApk && manager != null) {
            val downloadId = enqueueApkRequest(appContext, manager, uri, safeVersion, fileName)
            if (downloadId != null) {
                _downloadState.value = ApkDownloadState.Downloading(
                    downloadId = downloadId,
                    versionName = safeVersion,
                    fileName = fileName,
                    progressPercent = 0,
                    downloadedBytes = 0L,
                    totalBytes = -1L
                )
                startProgressPolling(manager, downloadId, safeVersion, fileName)
                return true
            }
        }

        // Only open browser for non-direct web links (e.g. a GitHub Releases HTML page)
        // or if DownloadManager is unavailable on the device.
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }.onFailure {
            _downloadState.value = ApkDownloadState.Failed(
                versionName = safeVersion,
                message = "Could not start the update download. Check your internet and try again."
            )
        }
        return false
    }

    /**
     * Opens the downloaded APK via Android's system package installer URI or falls back to
     * the system Downloads viewer (never Chrome).
     */
    fun openDownloadedUpdates(context: Context): Boolean {
        val appContext = context.applicationContext
        val completed = _downloadState.value as? ApkDownloadState.Completed
        val manager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

        if (completed != null && manager != null) {
            val launchedApk = runCatching {
                val contentUri = manager.getUriForDownloadedFile(completed.downloadId)
                if (contentUri != null) {
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    appContext.startActivity(installIntent)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (launchedApk) return true
        }

        return runCatching {
            val downloadsIntent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(downloadsIntent)
            true
        }.getOrDefault(false)
    }

    private fun enqueueApkRequest(
        appContext: Context,
        manager: DownloadManager,
        uri: Uri,
        safeVersion: String,
        fileName: String
    ): Long? {
        fun buildBaseRequest(): DownloadManager.Request = DownloadManager.Request(uri)
            .setTitle("Fire8 v$safeVersion Update")
            .setDescription("Downloading Fire8 APK — tap when finished to update.")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        // Prefer public Downloads folder (zero storage permissions required on API 29+).
        runCatching {
            val request = buildBaseRequest()
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            manager.enqueue(request)
        }.getOrNull()?.let { return it }

        // Fallback for older devices (API 24-28) where public dir enqueue may throw.
        return runCatching {
            val request = buildBaseRequest()
                .setDestinationInExternalFilesDir(appContext, Environment.DIRECTORY_DOWNLOADS, fileName)
            manager.enqueue(request)
        }.getOrNull()
    }

    private fun startProgressPolling(
        manager: DownloadManager,
        downloadId: Long,
        versionName: String,
        fileName: String
    ) {
        pollingJob?.cancel()
        pollingJob = scope.launch {
            val query = DownloadManager.Query().setFilterById(downloadId)
            var consecutiveMissing = 0

            while (true) {
                var finished = false
                var cursor: Cursor? = null
                try {
                    cursor = manager.query(query)
                    if (cursor != null && cursor.moveToFirst()) {
                        consecutiveMissing = 0
                        val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        val downloadedIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                        val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                        val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)

                        val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
                        val downloaded = if (downloadedIdx >= 0) cursor.getLong(downloadedIdx).coerceAtLeast(0L) else 0L
                        val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
                        val reason = if (reasonIdx >= 0) cursor.getInt(reasonIdx) else 0

                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                _downloadState.value = ApkDownloadState.Completed(
                                    downloadId = downloadId,
                                    versionName = versionName,
                                    fileName = fileName
                                )
                                finished = true
                            }

                            DownloadManager.STATUS_FAILED -> {
                                _downloadState.value = ApkDownloadState.Failed(
                                    versionName = versionName,
                                    message = formatFailureReason(reason)
                                )
                                finished = true
                            }

                            DownloadManager.STATUS_RUNNING,
                            DownloadManager.STATUS_PENDING,
                            DownloadManager.STATUS_PAUSED -> {
                                val pct = if (total > 0L) {
                                    ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
                                } else {
                                    0
                                }
                                _downloadState.value = ApkDownloadState.Downloading(
                                    downloadId = downloadId,
                                    versionName = versionName,
                                    fileName = fileName,
                                    progressPercent = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = total
                                )
                            }
                        }
                    } else {
                        consecutiveMissing += 1
                        if (consecutiveMissing >= 6) {
                            _downloadState.value = ApkDownloadState.Failed(
                                versionName = versionName,
                                message = "Download was cancelled or removed. Tap Update Now to try again."
                            )
                            finished = true
                        }
                    }
                } catch (_: Exception) {
                    consecutiveMissing += 1
                    if (consecutiveMissing >= 6) {
                        _downloadState.value = ApkDownloadState.Failed(
                            versionName = versionName,
                            message = "Unable to monitor download progress. Check your notification bar or retry."
                        )
                        finished = true
                    }
                } finally {
                    cursor?.close()
                }

                if (finished) break
                delay(350L)
            }
        }
    }

    private fun formatFailureReason(reason: Int): String = when (reason) {
        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Not enough storage space to download the update."
        DownloadManager.ERROR_CANNOT_RESUME -> "Download interrupted. Tap Update Now to restart."
        DownloadManager.ERROR_HTTP_DATA_ERROR -> "Network error while downloading the APK. Check your connection."
        DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Download link redirected too many times. Contact Admin."
        DownloadManager.ERROR_FILE_ERROR -> "Could not save the update file on this device."
        DownloadManager.ERROR_DEVICE_NOT_FOUND -> "Storage is unavailable right now."
        in 400..599 -> "Update server returned error HTTP $reason. Please try again shortly."
        else -> "Download failed. Check your internet and tap Update Now to retry."
    }

    fun formatMegabytes(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
