package com.example.util

import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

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
 * Result of inspecting a staged APK file with Android's PackageManager.
 */
sealed class ApkArchiveCheck {
    data class Valid(
        val packageName: String,
        val versionCode: Long,
        val versionName: String
    ) : ApkArchiveCheck()

    data class Invalid(val reason: String) : ApkArchiveCheck()
}

/**
 * Downloads Fire8.apk inside the app using DownloadManager (with automatic direct
 * HttpURLConnection streaming fallback for multi-hop redirects, Google Drive, Dropbox,
 * and restricted OEM ROMs), verifies APK integrity and metadata via PackageManager,
 * handles Android 8+ "Install unknown apps" permission seamlessly with auto-resume,
 * and launches the system Package Installer directly.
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
    private const val MAX_REDIRECTS = 10
    private const val USER_AGENT = "Fire8-Updater/1.0 (Android)"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _downloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val downloadState: StateFlow<ApkDownloadState> = _downloadState.asStateFlow()

    @Volatile
    private var pollingJob: Job? = null

    @Volatile
    private var directDownloadJob: Job? = null

    fun resetState() {
        pollingJob?.cancel()
        pollingJob = null
        directDownloadJob?.cancel()
        directDownloadJob = null
        _downloadState.value = ApkDownloadState.Idle
    }

    /**
     * Normalizes pasted APK links (trim quotes, ensure https scheme, rewrite Google Drive
     * and Dropbox share URLs into direct download URLs).
     */
    fun normalizeDirectApkUrl(rawUrl: String): String {
        val cleaned = rawUrl.trim().trim('"', '\'')
        if (cleaned.isEmpty()) return ""
        val lower = cleaned.lowercase()
        val withScheme = if (lower.startsWith("https://") || lower.startsWith("http://")) {
            cleaned
        } else if (cleaned.contains(".") && !cleaned.contains(" ")) {
            "https://$cleaned"
        } else {
            cleaned
        }

        val gDriveFileMatch = Regex("drive\\.google\\.com/file/d/([a-zA-Z0-9_-]+)").find(withScheme)
        if (gDriveFileMatch != null) {
            val fileId = gDriveFileMatch.groupValues[1]
            return "https://drive.google.com/uc?export=download&confirm=t&id=$fileId"
        }
        val gDriveIdMatch = Regex("drive\\.google\\.com/(?:open|uc)\\?[^#]*\\bid=([a-zA-Z0-9_-]+)").find(withScheme)
        if (gDriveIdMatch != null && !withScheme.contains("export=download", ignoreCase = true)) {
            val fileId = gDriveIdMatch.groupValues[1]
            return "https://drive.google.com/uc?export=download&confirm=t&id=$fileId"
        }
        if (withScheme.contains("dropbox.com", ignoreCase = true) && withScheme.contains("dl=0")) {
            return withScheme.replace("dl=0", "dl=1")
        }
        return withScheme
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
     * Restores the last completed download state ONLY if the staged APK still exists,
     * is valid, matches Fire8's package name, and is strictly newer than the installed version.
     */
    fun restoreLastCompletedIfAvailable(context: Context) {
        if (_downloadState.value is ApkDownloadState.Downloading) return
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stagedPath = prefs.getString(KEY_LAST_STAGED_PATH, null) ?: return
        val stagedFile = File(stagedPath)
        if (!isValidApkFile(stagedFile)) return

        val check = inspectApkArchive(appContext, stagedFile)
        val installedCode = getInstalledVersionCode(appContext)
        if (check !is ApkArchiveCheck.Valid || check.versionCode <= installedCode) {
            // Stale or already-installed APK — clean up so the old installer doesn't keep popping up.
            runCatching { stagedFile.delete() }
            prefs.edit().remove(KEY_LAST_STAGED_PATH).apply()
            return
        }

        val downloadId = prefs.getLong(KEY_LAST_DOWNLOAD_ID, -1L)
        val versionName = prefs.getString(KEY_LAST_VERSION, check.versionName).orEmpty()
            .ifBlank { check.versionName.ifBlank { "latest" } }
        val fileName = prefs.getString(KEY_LAST_FILE_NAME, stagedFile.name).orEmpty()
            .ifBlank { stagedFile.name }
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
     * Starts an in-app APK download via DownloadManager and automatically falls back to
     * direct HttpURLConnection streaming if DownloadManager fails or cannot enqueue.
     */
    fun startInAppDownload(
        context: Context,
        rawUrl: String,
        versionName: String
    ): Boolean {
        val appContext = context.applicationContext
        val cleanUrl = normalizeDirectApkUrl(rawUrl)
        val uri = runCatching { Uri.parse(cleanUrl) }.getOrNull()
        val safeVersion = versionName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "latest" }
        if (uri == null || (!cleanUrl.startsWith("https://", ignoreCase = true) && !cleanUrl.startsWith("http://", ignoreCase = true))) {
            _downloadState.value = ApkDownloadState.Failed(
                versionName = safeVersion,
                message = "Invalid update download link. Contact Admin."
            )
            return false
        }

        val fileName = "Fire8-v$safeVersion.apk"
        val lowerUrl = cleanUrl.lowercase()
        val looksLikeDirectDownload = lowerUrl.contains(".apk") ||
            lowerUrl.contains("/releases/download/") ||
            lowerUrl.contains("drive.google.com/uc") ||
            lowerUrl.contains("drive.usercontent.google.com") ||
            lowerUrl.contains("dl=1") ||
            lowerUrl.contains("download")

        // Cancel any previous running download monitor before starting fresh.
        pollingJob?.cancel()
        pollingJob = null
        directDownloadJob?.cancel()
        directDownloadJob = null

        // Remove stale staged file for this version so we always install the fresh APK.
        runCatching {
            val old = File(getStagedDir(appContext), fileName)
            if (old.exists()) old.delete()
        }

        val manager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (looksLikeDirectDownload && manager != null) {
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
                startProgressPolling(appContext, manager, downloadId, cleanUrl, safeVersion, fileName)
                return true
            }
        }

        // Direct in-app HttpURLConnection downloader handles redirects, Google Drive confirm tokens,
        // Dropbox links, and devices where DownloadManager is disabled or restricted.
        startDirectHttpDownload(appContext, cleanUrl, safeVersion, fileName)
        return true
    }

    /**
     * Launches Android's system Package Installer for the downloaded Fire8 APK.
     * Validates archive integrity, package name, and versionCode first, prefers a
     * FileProvider-backed URI (staged in cacheDir/apk_updates/), grants explicit URI
     * read permissions to resolved installer activities, and checks unknown-sources perm.
     */
    fun installDownloadedUpdate(context: Context): ApkInstallResult {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val completed = _downloadState.value as? ApkDownloadState.Completed
        val manager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

        val downloadId = completed?.downloadId ?: prefs.getLong(KEY_LAST_DOWNLOAD_ID, -1L)
        val fileName = completed?.fileName ?: prefs.getString(KEY_LAST_FILE_NAME, "Fire8-update.apk").orEmpty()
        val stagedPath = completed?.stagedFilePath ?: prefs.getString(KEY_LAST_STAGED_PATH, null)
        val versionLabel = completed?.versionName ?: prefs.getString(KEY_LAST_VERSION, "latest").orEmpty().ifBlank { "latest" }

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

        // 3. Validate APK structure, packageName, and versionCode before invoking Package Installer.
        if (apkFile != null) {
            when (val check = inspectApkArchive(appContext, apkFile)) {
                is ApkArchiveCheck.Invalid -> {
                    _downloadState.value = ApkDownloadState.Failed(
                        versionName = versionLabel,
                        message = check.reason
                    )
                    return ApkInstallResult.INVALID_OR_CORRUPT_APK
                }
                is ApkArchiveCheck.Valid -> {
                    val installedCode = getInstalledVersionCode(appContext)
                    if (check.versionCode < installedCode) {
                        _downloadState.value = ApkDownloadState.Failed(
                            versionName = versionLabel,
                            message = "This APK (v${check.versionName} / code ${check.versionCode}) is older than your installed Fire8 (code $installedCode). Ask Admin for the latest APK link."
                        )
                        return ApkInstallResult.INVALID_OR_CORRUPT_APK
                    }
                }
            }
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

        // Grant explicit read permission to every resolved installer package (improves Xiaomi/Oppo/Vivo reliability).
        runCatching {
            val pm = context.packageManager
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(baseIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(baseIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved.forEach { info ->
                runCatching {
                    context.grantUriPermission(
                        info.activityInfo.packageName,
                        apkUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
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
            .addRequestHeader("User-Agent", USER_AGENT)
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

    private fun getInstalledVersionCode(context: Context): Long = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    }.getOrDefault(BuildConfig.VERSION_CODE.toLong())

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

    /**
     * Parses the staged APK via PackageManager to catch corrupt ZIPs, HTML error pages,
     * and mismatched package names BEFORE launching Android's Package Installer.
     */
    fun inspectApkArchive(context: Context, file: File): ApkArchiveCheck {
        if (!isValidApkFile(file)) {
            return ApkArchiveCheck.Invalid(
                "The downloaded file is incomplete or not an APK. Tap Update Now to re-download."
            )
        }
        val pm = context.packageManager
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(file.absolutePath, 0)
            }
        }.getOrNull() ?: return ApkArchiveCheck.Invalid(
            "Android could not read this APK package (corrupted or wrong file). Ask Admin for a fresh direct APK link."
        )

        val pkg = info.packageName.orEmpty()
        if (pkg.isNotBlank() && pkg != context.packageName) {
            return ApkArchiveCheck.Invalid(
                "This APK belongs to a different app ($pkg), not Fire8. Contact Admin for the official link."
            )
        }

        val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        return ApkArchiveCheck.Valid(
            packageName = pkg,
            versionCode = vCode,
            versionName = info.versionName.orEmpty().ifBlank { "latest" }
        )
    }

    /**
     * Direct in-app HttpURLConnection streaming downloader with manual redirect following
     * (supports cross-protocol http<->https hops and Google Drive virus-scan confirmation).
     */
    private fun startDirectHttpDownload(
        appContext: Context,
        startUrl: String,
        safeVersion: String,
        fileName: String
    ) {
        val syntheticDownloadId = System.currentTimeMillis()
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_DOWNLOAD_ID, syntheticDownloadId)
            .putString(KEY_LAST_VERSION, safeVersion)
            .putString(KEY_LAST_FILE_NAME, fileName)
            .remove(KEY_LAST_STAGED_PATH)
            .putBoolean(KEY_PENDING_INSTALL, false)
            .apply()

        _downloadState.value = ApkDownloadState.Downloading(
            downloadId = syntheticDownloadId,
            versionName = safeVersion,
            fileName = fileName,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = -1L
        )

        directDownloadJob?.cancel()
        directDownloadJob = scope.launch {
            val stagedDir = getStagedDir(appContext)
            val tempFile = File(stagedDir, "$fileName.tmp")
            val finalFile = File(stagedDir, fileName)
            if (tempFile.exists()) tempFile.delete()

            val outcome = runCatching {
                downloadWithRedirects(
                    initialUrl = startUrl,
                    targetFile = tempFile,
                    allowDriveConfirmRetry = true
                ) { downloaded, total ->
                    val pct = if (total > 0L) {
                        ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
                    } else {
                        0
                    }
                    _downloadState.value = ApkDownloadState.Downloading(
                        downloadId = syntheticDownloadId,
                        versionName = safeVersion,
                        fileName = fileName,
                        progressPercent = pct,
                        downloadedBytes = downloaded,
                        totalBytes = total
                    )
                }
            }

            outcome.onSuccess {
                if (finalFile.exists()) finalFile.delete()
                val moved = tempFile.renameTo(finalFile) || runCatching {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                    true
                }.getOrDefault(false)

                if (!moved) {
                    _downloadState.value = ApkDownloadState.Failed(
                        versionName = safeVersion,
                        message = "Could not save the downloaded APK on this device."
                    )
                    return@onSuccess
                }

                when (val check = inspectApkArchive(appContext, finalFile)) {
                    is ApkArchiveCheck.Invalid -> {
                        runCatching { finalFile.delete() }
                        _downloadState.value = ApkDownloadState.Failed(
                            versionName = safeVersion,
                            message = check.reason
                        )
                    }
                    is ApkArchiveCheck.Valid -> {
                        val installedCode = getInstalledVersionCode(appContext)
                        if (check.versionCode < installedCode) {
                            runCatching { finalFile.delete() }
                            _downloadState.value = ApkDownloadState.Failed(
                                versionName = safeVersion,
                                message = "This APK (v${check.versionName} / code ${check.versionCode}) is older than installed Fire8 (code $installedCode). Ask Admin for the newer build."
                            )
                        } else {
                            saveStagedPath(appContext, finalFile.absolutePath)
                            _downloadState.value = ApkDownloadState.Completed(
                                downloadId = syntheticDownloadId,
                                versionName = safeVersion,
                                fileName = fileName,
                                stagedFilePath = finalFile.absolutePath
                            )
                        }
                    }
                }
            }.onFailure { err ->
                runCatching { tempFile.delete() }
                _downloadState.value = ApkDownloadState.Failed(
                    versionName = safeVersion,
                    message = err.message?.takeIf { it.isNotBlank() }
                        ?: "In-app download failed. Check your internet and try again."
                )
            }
        }
    }

    private fun downloadWithRedirects(
        initialUrl: String,
        targetFile: File,
        allowDriveConfirmRetry: Boolean,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ) {
        var currentUrl = initialUrl
        var redirects = 0
        var cookieHeader = ""

        while (redirects <= MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 45_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "$APK_MIME_TYPE, application/octet-stream, */*")
                if (cookieHeader.isNotBlank()) {
                    setRequestProperty("Cookie", cookieHeader)
                }
            }

            try {
                conn.connect()
                val setCookies = conn.headerFields["Set-Cookie"]
                if (!setCookies.isNullOrEmpty()) {
                    val joined = setCookies.mapNotNull { it.substringBefore(';').trim().takeIf(String::isNotBlank) }
                    if (joined.isNotEmpty()) {
                        cookieHeader = joined.joinToString("; ")
                    }
                }

                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Download link redirected without a destination.")
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects += 1
                    continue
                }

                if (code !in 200..299) {
                    throw IllegalStateException("Update server returned HTTP $code. Contact Admin.")
                }

                val contentType = conn.contentType.orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    val html = conn.inputStream.bufferedReader().use { it.readText().take(200_000) }
                    if (allowDriveConfirmRetry && currentUrl.contains("google.com", ignoreCase = true)) {
                        val confirmUrl = extractGoogleDriveConfirmUrl(currentUrl, html)
                        if (confirmUrl != null) {
                            downloadWithRedirects(
                                initialUrl = confirmUrl,
                                targetFile = targetFile,
                                allowDriveConfirmRetry = false,
                                onProgress = onProgress
                            )
                            return
                        }
                    }
                    throw IllegalStateException(
                        "This link opened a web page instead of a direct APK file. Admin must use a direct .apk download link (GitHub Releases or direct host)."
                    )
                }

                val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    conn.contentLengthLong
                } else {
                    conn.contentLength.toLong()
                }
                var downloadedBytes = 0L
                var lastReportAt = 0L
                val buffer = ByteArray(32 * 1024)

                BufferedInputStream(conn.inputStream, 32 * 1024).use { input ->
                    FileOutputStream(targetFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportAt >= 120L) {
                                lastReportAt = now
                                onProgress(downloadedBytes, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(downloadedBytes, totalBytes)
                return
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Download link redirected too many times. Contact Admin.")
    }

    private fun extractGoogleDriveConfirmUrl(currentUrl: String, html: String): String? {
        val idMatch = Regex("[?&]id=([a-zA-Z0-9_-]+)").find(currentUrl)
            ?: Regex("name=\"id\"\\s+value=\"([a-zA-Z0-9_-]+)\"").find(html)
            ?: return null
        val fileId = idMatch.groupValues[1]
        val uuidMatch = Regex("name=\"uuid\"\\s+value=\"([^\"]+)\"").find(html)
            ?: Regex("uuid=([a-zA-Z0-9_-]+)").find(html)
        val confirmMatch = Regex("confirm=([a-zA-Z0-9_-]+)").find(html)
        val confirm = confirmMatch?.groupValues?.get(1) ?: "t"
        return if (uuidMatch != null) {
            "https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=$confirm&uuid=${uuidMatch.groupValues[1]}"
        } else {
            "https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=$confirm"
        }
    }

    private fun startProgressPolling(
        appContext: Context,
        manager: DownloadManager,
        downloadId: Long,
        fallbackUrl: String,
        versionName: String,
        fileName: String
    ) {
        pollingJob?.cancel()
        pollingJob = scope.launch {
            val query = DownloadManager.Query().setFilterById(downloadId)
            var consecutiveMissing = 0

            while (true) {
                var finished = false
                var shouldFallbackToDirect = false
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
                                    when (val check = inspectApkArchive(appContext, staged)) {
                                        is ApkArchiveCheck.Invalid -> {
                                            runCatching { staged.delete() }
                                            // Retry via direct HTTP in case DownloadManager got redirected to HTML/Drive warning.
                                            shouldFallbackToDirect = true
                                        }
                                        is ApkArchiveCheck.Valid -> {
                                            val installedCode = getInstalledVersionCode(appContext)
                                            if (check.versionCode < installedCode) {
                                                runCatching { staged.delete() }
                                                _downloadState.value = ApkDownloadState.Failed(
                                                    versionName = versionName,
                                                    message = "This APK (v${check.versionName} / code ${check.versionCode}) is older than installed Fire8 (code $installedCode). Ask Admin for the newer build."
                                                )
                                            } else {
                                                _downloadState.value = ApkDownloadState.Completed(
                                                    downloadId = downloadId,
                                                    versionName = versionName,
                                                    fileName = fileName,
                                                    stagedFilePath = staged.absolutePath
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    shouldFallbackToDirect = true
                                }
                                finished = true
                            }

                            DownloadManager.STATUS_FAILED -> {
                                if (reason == DownloadManager.ERROR_INSUFFICIENT_SPACE) {
                                    _downloadState.value = ApkDownloadState.Failed(
                                        versionName = versionName,
                                        message = formatFailureReason(reason)
                                    )
                                } else {
                                    shouldFallbackToDirect = true
                                }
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
                            shouldFallbackToDirect = true
                            finished = true
                        }
                    }
                } catch (_: Exception) {
                    consecutiveMissing += 1
                    if (consecutiveMissing >= 6) {
                        shouldFallbackToDirect = true
                        finished = true
                    }
                } finally {
                    cursor?.close()
                }

                if (shouldFallbackToDirect) {
                    runCatching { manager.remove(downloadId) }
                    startDirectHttpDownload(appContext, fallbackUrl, versionName, fileName)
                    break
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
