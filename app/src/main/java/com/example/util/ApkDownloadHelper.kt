package com.example.util

import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Live state for an in-app Fire8 APK download & install flow.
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
        val fileName: String,
        val stagedFilePath: String? = null
    ) : ApkDownloadState()

    data class Failed(
        val versionName: String,
        val message: String
    ) : ApkDownloadState()
}

/**
 * Outcome returned when attempting to open the downloaded APK installer.
 */
enum class ApkInstallResult {
    LAUNCHED_INSTALLER,
    NEEDS_UNKNOWN_SOURCE_PERMISSION,
    OPENED_DOWNLOADS_FALLBACK,
    INVALID_OR_CORRUPT_APK,
    FAILED
}

/**
 * Downloads Fire8.apk inside the app using DownloadManager, stages it into the app's
 * FileProvider-backed cache directory, verifies APK integrity (ZIP/PK header), handles
 * Android 8+ "Install unknown apps" permission seamlessly with auto-resume, and launches
 * the system Package Installer directly.
 */
object ApkDownloadHelper {
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val STAGED_DIR_NAME = "apk_updates"
    private const val PREFS_NAME = "fire8_apk_updater"
    private const val KEY_LAST_DOWNLOAD_ID = "last_download_id"
    private const val KEY_LAST_VERSION = "last_download_version"
    private const val KEY_LAST_FILE_NAME = "last_download_file_name"
    private const val KEY_LAST_STAGED_PATH = "last_staged_apk_path"
    private const val KEY_PENDING_INSTALL = "pending_install_after_perm"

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
     * Returns true if Android allows this app to launch the APK package installer.
     * On Android 8.0+ (API 26+), requires both REQUEST_INSTALL_PACKAGES in the manifest
     * and the user enabling "Install unknown apps" for Fire8.
     */
    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun isPendingInstallAfterPermission(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PENDING_INSTALL, false)

    fun clearPendingInstallAfterPermission(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PENDING_INSTALL, false)
            .apply()
    }

    /**
     * Restores the last completed download state if the staged APK still exists on disk
     * (useful when returning from Settings or after app recreation).
     */
    fun restoreLastCompletedIfAvailable(context: Context) {
        if (_downloadState.value is ApkDownloadState.Downloading) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stagedPath = prefs.getString(KEY_LAST_STAGED_PATH, null) ?: return
        val stagedFile = File(stagedPath)
        if (!isValidApkFile(stagedFile)) return
        val downloadId = prefs.getLong(KEY_LAST_DOWNLOAD_ID, -1L)
        val versionName = prefs.getString(KEY_LAST_VERSION, "latest").orEmpty().ifBlank { "latest" }
        val fileName = prefs.getString(KEY_LAST_FILE_NAME, stagedFile.name).orEmpty().ifBlank { stagedFile.name }
        _downloadState.value = ApkDownloadState.Completed(
            downloadId = downloadId,
            versionName = versionName,
            fileName = fileName,
            stagedFilePath = stagedFile.absolutePath
        )
    }

    /**
     * Opens Android's "Install unknown apps" settings screen directly for Fire8.
     */
    fun openUnknownSourcesSettings(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_PENDING_INSTALL, true).apply()
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun downloadApkWithNotification(
        context: Context,
        rawUrl: String,
        versionName: String
    ): Boolean = startInAppDownload(context, rawUrl, versionName)

    /**
     * Enqueues the APK download via DownloadManager and tracks live progress in [downloadState].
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
            // Remove any stale staged file for this version so we always install the fresh APK.
            runCatching {
                val old = File(getStagedDir(appContext), fileName)
                if (old.exists()) old.delete()
            }
            val downloadId = enqueueApkRequest(appContext, manager, uri, safeVersion, fileName)
            if (downloadId != null) {
                appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_LAST_DOWNLOAD_ID, downloadId)
                    .putString(KEY_LAST_VERSION, safeVersion)
                    .putString(KEY_LAST_FILE_NAME, fileName)
                    .remove(KEY_LAST_STAGED_PATH)
                    .putBoolean(KEY_PENDING_INSTALL, false)
                    .apply()

                _downloadState.value = ApkDownloadState.Downloading(
                    downloadId = downloadId,
                    versionName = safeVersion,
                    fileName = fileName,
                    progressPercent = 0,
                    downloadedBytes = 0L,
                    totalBytes = -1L
                )
                startProgressPolling(appContext, manager, downloadId, safeVersion, fileName)
                return true
            }
        }

        // Browser fallback only for non-direct web links or when DownloadManager is unavailable.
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
     * Launches Android's system Package Installer for the downloaded Fire8 APK.
     * Always prefers a FileProvider-backed URI (staged inside cacheDir/apk_updates/)
     * and checks Android 8+ "Install unknown apps" permission first.
     */
    fun installDownloadedUpdate(context: Context): ApkInstallResult {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val completed = _downloadState.value as? ApkDownloadState.Completed
        val manager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

        val downloadId = completed?.downloadId ?: prefs.getLong(KEY_LAST_DOWNLOAD_ID, -1L)
        val fileName = completed?.fileName ?: prefs.getString(KEY_LAST_FILE_NAME, "Fire8-update.apk").orEmpty()
        val stagedPath = completed?.stagedFilePath ?: prefs.getString(KEY_LAST_STAGED_PATH, null)

        // 1. Check Android 8+ "Install unknown apps" permission FIRST so Android never silently rejects install.
        if (!canInstallPackages(appContext)) {
            openUnknownSourcesSettings(context)
            return ApkInstallResult.NEEDS_UNKNOWN_SOURCE_PERMISSION
        }
        clearPendingInstallAfterPermission(appContext)

        // 2. Locate or stage the APK file into our FileProvider directory.
        var apkFile: File? = stagedPath?.let { File(it) }?.takeIf { isValidApkFile(it) }
        if (apkFile == null && downloadId > 0L && manager != null) {
            apkFile = stageApkFromDownloadManager(appContext, manager, downloadId, fileName)
        }
        if (apkFile == null) {
            apkFile = findDownloadedApkFile(appContext, fileName)
        }

        // 3. Verify integrity if we have a real file (avoid launching installer on an HTML error page).
        if (apkFile != null && !isValidApkFile(apkFile)) {
            _downloadState.value = ApkDownloadState.Failed(
                versionName = completed?.versionName ?: "latest",
                message = "The downloaded file is incomplete or corrupted. Tap Update Now to re-download."
            )
            return ApkInstallResult.INVALID_OR_CORRUPT_APK
        }

        // 4. Primary: Launch via FileProvider content:// URI (works across Android 7–16+ & all OEMs).
        if (apkFile != null) {
            val providerUri = runCatching {
                FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    apkFile
                )
            }.getOrNull()

            if (providerUri != null && launchPackageInstaller(context, providerUri)) {
                return ApkInstallResult.LAUNCHED_INSTALLER
            }
        }

        // 5. Secondary: Launch via DownloadManager content URI (with read grant + ClipData).
        if (downloadId > 0L && manager != null) {
            val dmUri = runCatching { manager.getUriForDownloadedFile(downloadId) }.getOrNull()
            if (dmUri != null && launchPackageInstaller(context, dmUri)) {
                return ApkInstallResult.LAUNCHED_INSTALLER
            }
        }

        // 6. Last fallback: Open system Downloads viewer.
        val openedDownloads = runCatching {
            val downloadsIntent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(downloadsIntent)
            true
        }.getOrDefault(false)

        return if (openedDownloads) ApkInstallResult.OPENED_DOWNLOADS_FALLBACK else ApkInstallResult.FAILED
    }

    /**
     * Backwards-compatible wrapper returning true when the installer or Downloads screen opened.
     */
    fun openDownloadedUpdates(context: Context): Boolean {
        val result = installDownloadedUpdate(context)
        return result == ApkInstallResult.LAUNCHED_INSTALLER ||
            result == ApkInstallResult.OPENED_DOWNLOADS_FALLBACK
    }

    private fun launchPackageInstaller(context: Context, apkUri: Uri): Boolean {
        val baseIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            clipData = ClipData.newRawUri("Fire8 Update APK", apkUri)
        }

        val launched = runCatching {
            context.startActivity(baseIntent)
            true
        }.getOrDefault(false)
        if (launched) return true

        // Retry with NEW_TASK even from Activity (some OEM ROMs require it for package installer).
        val newTaskIntent = Intent(baseIntent).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(newTaskIntent)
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
            .setDescription("Downloading Fire8 APK — tap when finished to install.")
            .setMimeType(APK_MIME_TYPE)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        // Prefer app-scoped external Downloads dir (always readable without storage permissions on all Android versions!).
        runCatching {
            val dir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            if (dir != null) {
                val existing = File(dir, fileName)
                if (existing.exists()) existing.delete()
            }
            val request = buildBaseRequest()
                .setDestinationInExternalFilesDir(appContext, Environment.DIRECTORY_DOWNLOADS, fileName)
            manager.enqueue(request)
        }.getOrNull()?.let { return it }

        // Fallback: public Downloads folder.
        return runCatching {
            val request = buildBaseRequest()
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            manager.enqueue(request)
        }.getOrNull()
    }

    private fun getStagedDir(appContext: Context): File =
        File(appContext.cacheDir, STAGED_DIR_NAME).apply { mkdirs() }

    /**
     * Copies the completed APK out of DownloadManager into cacheDir/apk_updates/ so FileProvider
     * can always hand a rock-solid readable URI to Android's package installer.
     */
    private fun stageApkFromDownloadManager(
        appContext: Context,
        manager: DownloadManager,
        downloadId: Long,
        fileName: String
    ): File? {
        val targetFile = File(getStagedDir(appContext), fileName)

        // 1. Copy via DownloadManager.openDownloadedFile (no storage permissions needed).
        val copiedViaPfd = runCatching {
            val pfd = manager.openDownloadedFile(downloadId) ?: return@runCatching false
            pfd.use { descriptor ->
                FileInputStream(descriptor.fileDescriptor).use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
            }
            true
        }.getOrDefault(false)
        if (copiedViaPfd && isValidApkFile(targetFile)) {
            saveStagedPath(appContext, targetFile.absolutePath)
            return targetFile
        }

        // 2. Fallback: copy from DownloadManager content URI via ContentResolver.
        val copiedViaResolver = runCatching {
            val dmUri = manager.getUriForDownloadedFile(downloadId) ?: return@runCatching false
            appContext.contentResolver.openInputStream(dmUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
                true
            } ?: false
        }.getOrDefault(false)
        if (copiedViaResolver && isValidApkFile(targetFile)) {
            saveStagedPath(appContext, targetFile.absolutePath)
            return targetFile
        }

        // 3. Fallback: direct file in app external Downloads dir.
        val direct = findDownloadedApkFile(appContext, fileName)
        if (direct != null && isValidApkFile(direct)) {
            saveStagedPath(appContext, direct.absolutePath)
            return direct
        }
        return null
    }

    private fun findDownloadedApkFile(appContext: Context, fileName: String): File? {
        val candidates = listOfNotNull(
            File(getStagedDir(appContext), fileName),
            appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { File(it, fileName) },
            runCatching {
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
            }.getOrNull()
        )
        return candidates.firstOrNull { isValidApkFile(it) }
    }

    private fun saveStagedPath(appContext: Context, path: String) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_STAGED_PATH, path)
            .apply()
    }

    /**
     * Checks that the file exists, has reasonable APK size (> 100 KB), and starts with ZIP/APK magic bytes ("PK\x03\x04").
     */
    fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 100_000L) return false
        return runCatching {
            FileInputStream(file).use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() && // 'P'
                    header[1] == 0x4B.toByte() && // 'K'
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    private fun startProgressPolling(
        appContext: Context,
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
                                val staged = stageApkFromDownloadManager(appContext, manager, downloadId, fileName)
                                if (staged != null) {
                                    _downloadState.value = ApkDownloadState.Completed(
                                        downloadId = downloadId,
                                        versionName = versionName,
                                        fileName = fileName,
                                        stagedFilePath = staged.absolutePath
                                    )
                                } else {
                                    _downloadState.value = ApkDownloadState.Failed(
                                        versionName = versionName,
                                        message = "Download finished but APK file is incomplete or invalid. Tap Update Now to retry."
                                    )
                                }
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
