package com.example.util

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment

/**
 * Starts a real Android DownloadManager file download so the user gets a system
 * download progress & completion notification for Fire8.apk.
 * Falls back cleanly to opening the URL in the browser if DownloadManager is unavailable.
 */
object ApkDownloadHelper {
    /**
     * @return true if enqueued with DownloadManager notification, false if opened in browser fallback.
     */
    fun downloadApkWithNotification(
        context: Context,
        rawUrl: String,
        versionName: String
    ): Boolean {
        val cleanUrl = rawUrl.trim()
        val uri = runCatching { Uri.parse(cleanUrl) }.getOrNull() ?: return false
        val safeVersion = versionName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "latest" }
        val fileName = "Fire8-v$safeVersion.apk"

        val isDirectApk = cleanUrl.lowercase().contains(".apk")
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

        if (isDirectApk && manager != null) {
            val enqueued = runCatching {
                val request = DownloadManager.Request(uri)
                    .setTitle("Fire8 v$safeVersion Update")
                    .setDescription("Downloading Fire8 APK — tap when finished to update.")
                    .setMimeType("application/vnd.android.package-archive")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setAllowedOverMetered(true)
                    .setAllowedOverRoaming(true)
                    .setDestinationInExternalFilesDir(
                        context,
                        Environment.DIRECTORY_DOWNLOADS,
                        fileName
                    )
                manager.enqueue(request)
            }.isSuccess

            if (enqueued) {
                return true
            }
        }

        // Browser fallback (also covers non-direct web links like GitHub Releases pages).
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
        return false
    }
}
