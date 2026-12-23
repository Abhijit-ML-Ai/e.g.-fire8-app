package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AppConfig
import com.example.util.ApkDownloadHelper
import com.example.util.ApkDownloadState
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MandatoryUpdateGateScreen(
    appConfig: AppConfig,
    currentVersionName: String,
    currentVersionCode: Long,
    isChecking: Boolean,
    onUpdateNow: (String) -> Unit,
    onCheckAgain: () -> Unit,
    downloadState: ApkDownloadState = ApkDownloadState.Idle,
    onOpenInstaller: () -> Unit = {}
) {
    // Prevent exiting the required update gate via hardware/gesture back button.
    BackHandler { }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
            .testTag("mandatory_update_gate"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SlateCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(CrimsonFire.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "Update required",
                        tint = CrimsonFire,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Text(
                    text = "Update Required",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "A newer version of Fire8 is published. You must update the app first before opening Fire8.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Installed Version", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                "v$currentVersionName (Build $currentVersionCode)",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonFire,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Latest Version", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                "v${appConfig.latestVersionName} (Build ${appConfig.latestVersionCode})",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldWin,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "What's New",
                            style = MaterialTheme.typography.labelLarge,
                            color = SolarAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = appConfig.updateMessage.ifBlank {
                                "Important updates, bug fixes, and security improvements are ready to install."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TacticalCyan
                        )
                    }
                }

                UpdateDownloadProgressSection(
                    downloadState = downloadState,
                    onOpenInstaller = onOpenInstaller
                )

                val isDownloading = downloadState is ApkDownloadState.Downloading
                val isCompleted = downloadState is ApkDownloadState.Completed
                val isFailed = downloadState is ApkDownloadState.Failed

                if (isCompleted) {
                    TextButton(
                        onClick = { onUpdateNow(appConfig.normalizedUpdateDownloadUrl) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mandatory_update_now_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download Again", color = TacticalCyan, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Button(
                        onClick = { onUpdateNow(appConfig.normalizedUpdateDownloadUrl) },
                        enabled = !isDownloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarAmber,
                            contentColor = ObsidianBg,
                            disabledContainerColor = SolarAmber.copy(alpha = 0.45f),
                            disabledContentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("mandatory_update_now_button")
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ObsidianBg
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (downloadState.progressPercent > 0) {
                                    "Downloading ${downloadState.progressPercent}%"
                                } else {
                                    "Starting Download..."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isFailed) "Retry Download" else "Update Now",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onCheckAgain,
                    enabled = !isChecking,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("mandatory_update_recheck_button")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TacticalCyan
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Checking...", color = TacticalCyan)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Check Again", color = TacticalCyan, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Do not uninstall first — tap Update when installing the APK to keep your account and data.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    appConfig: AppConfig,
    currentVersionName: String,
    currentVersionCode: Long,
    isAdmin: Boolean,
    onUpdateNow: (String) -> Unit,
    onDismiss: () -> Unit,
    downloadState: ApkDownloadState = ApkDownloadState.Idle,
    onOpenInstaller: () -> Unit = {}
) {
    val isMandatory = appConfig.updateForceRequired && !isAdmin
    AlertDialog(
        onDismissRequest = {
            if (!isMandatory) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatory,
            dismissOnClickOutside = !isMandatory
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = "App Update",
                    tint = if (appConfig.updateForceRequired) CrimsonFire else SolarAmber,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = if (appConfig.updateForceRequired) "Update Required" else "Update Available",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("app_update_dialog")
            ) {
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Latest: v${appConfig.latestVersionName} (Build ${appConfig.latestVersionCode})",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldWin,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Installed: v$currentVersionName (Build $currentVersionCode)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Text(
                    text = appConfig.updateMessage.ifBlank {
                        "A newer version of Fire8 is available with bug fixes and improvements."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TacticalCyan
                )
                UpdateDownloadProgressSection(
                    downloadState = downloadState,
                    onOpenInstaller = onOpenInstaller
                )
                if (appConfig.updateForceRequired && isAdmin) {
                    Text(
                        text = "Admin bypass available so you can always adjust update settings.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarAmber
                    )
                }
            }
        },
        confirmButton = {
            val isDownloading = downloadState is ApkDownloadState.Downloading
            val isCompleted = downloadState is ApkDownloadState.Completed
            val isFailed = downloadState is ApkDownloadState.Failed
            if (isCompleted) {
                TextButton(
                    onClick = { onUpdateNow(appConfig.normalizedUpdateDownloadUrl) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_update_now_button")
                ) {
                    Text("Re-download", color = TacticalCyan, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = { onUpdateNow(appConfig.normalizedUpdateDownloadUrl) },
                    enabled = !isDownloading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarAmber,
                        contentColor = ObsidianBg,
                        disabledContainerColor = SolarAmber.copy(alpha = 0.45f),
                        disabledContentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_update_now_button")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBg
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (downloadState.progressPercent > 0) "${downloadState.progressPercent}%" else "Downloading...",
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFailed) "Retry" else "Update Now", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            if (!isMandatory) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("app_update_later_button")
                ) {
                    Text(if (isAdmin && appConfig.updateForceRequired) "Dismiss (Admin)" else "Later")
                }
            }
        }
    )
}

@Composable
fun UserAppUpdateCard(
    appConfig: AppConfig,
    currentVersionName: String,
    currentVersionCode: Long,
    isChecking: Boolean,
    onUpdateNow: (String) -> Unit,
    onCheckForUpdate: () -> Unit,
    modifier: Modifier = Modifier,
    downloadState: ApkDownloadState = ApkDownloadState.Idle,
    onOpenInstaller: () -> Unit = {}
) {
    val updateAvailable = appConfig.isUpdateAvailableFor(currentVersionCode, currentVersionName)
    val accent = when {
        updateAvailable && appConfig.updateForceRequired -> CrimsonFire
        updateAvailable -> SolarAmber
        else -> EmeraldWin
    }
    val statusLabel = when {
        updateAvailable && appConfig.updateForceRequired -> "REQUIRED"
        updateAvailable -> "NEW UPDATE"
        else -> "UP TO DATE"
    }
    val targetUrl = appConfig.normalizedUpdateDownloadUrl.ifBlank { AppConfig.OFFICIAL_APK_URL }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("user_app_update_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "App Update",
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "APP UPDATE",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusBadge(statusLabel, accent)
            }

            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSteel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Installed", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            "v$currentVersionName (Build $currentVersionCode)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Latest Published", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            if (appConfig.updateEnabled) {
                                "v${appConfig.latestVersionName} (Build ${appConfig.latestVersionCode})"
                            } else {
                                "v$currentVersionName (Build $currentVersionCode)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (updateAvailable) EmeraldWin else TacticalCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (updateAvailable) {
                Text(
                    text = appConfig.updateMessage.ifBlank {
                        "A newer version of Fire8 is available! Tap Update Now to download and install."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TacticalCyan
                )
            } else {
                Text(
                    text = "You are on the latest version. You will get an alert whenever a new update is published.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            UpdateDownloadProgressSection(
                downloadState = downloadState,
                onOpenInstaller = onOpenInstaller
            )

            val isDownloading = downloadState is ApkDownloadState.Downloading
            val isFailed = downloadState is ApkDownloadState.Failed
            val isCompleted = downloadState is ApkDownloadState.Completed

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onUpdateNow(targetUrl) },
                    enabled = !isDownloading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (updateAvailable) SolarAmber else EmeraldWin,
                        contentColor = ObsidianBg,
                        disabledContainerColor = SolarAmber.copy(alpha = 0.45f),
                        disabledContentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("user_panel_update_now_button")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBg
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (downloadState.progressPercent > 0) "Downloading ${downloadState.progressPercent}%" else "Starting...",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    } else {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                isFailed -> "Retry Download"
                                isCompleted -> "Download Again"
                                updateAvailable -> "Update Now"
                                else -> "Download APK"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = onCheckForUpdate,
                    enabled = !isChecking,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("user_panel_check_update_button")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = TacticalCyan
                        )
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Check for update", tint = TacticalCyan, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Check", color = TacticalCyan, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun UpdateAlertBanner(
    appConfig: AppConfig,
    onUpdateNow: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (appConfig.updateForceRequired) CrimsonFire else SolarAmber
    val targetUrl = appConfig.normalizedUpdateDownloadUrl.ifBlank { AppConfig.OFFICIAL_APK_URL }

    Surface(
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("update_alert_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = "New update alert",
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "New Fire8 Update v${appConfig.latestVersionName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = appConfig.updateMessage.ifBlank { "Latest version ready to download." },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 1
                )
            }
            Button(
                onClick = { onUpdateNow(targetUrl) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_alert_banner_button")
            ) {
                Text("Update Now", fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
fun UpdateDownloadProgressSection(
    downloadState: ApkDownloadState,
    onOpenInstaller: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (downloadState) {
        is ApkDownloadState.Idle -> Unit

        is ApkDownloadState.Downloading -> {
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.65f)),
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("update_download_progress")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Downloading v${downloadState.versionName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (downloadState.totalBytes > 0L) "${downloadState.progressPercent}%" else "...",
                            style = MaterialTheme.typography.labelLarge,
                            color = SolarAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (downloadState.totalBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                            color = SolarAmber,
                            trackColor = BorderSteel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            color = SolarAmber,
                            trackColor = BorderSteel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }

                    val sizeLabel = if (downloadState.totalBytes > 0L) {
                        "${ApkDownloadHelper.formatMegabytes(downloadState.downloadedBytes)} / ${ApkDownloadHelper.formatMegabytes(downloadState.totalBytes)}"
                    } else if (downloadState.downloadedBytes > 0L) {
                        "${ApkDownloadHelper.formatMegabytes(downloadState.downloadedBytes)} downloaded"
                    } else {
                        "Connecting to update server..."
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sizeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "In-app download",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        is ApkDownloadState.Completed -> {
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            var canInstall by remember { mutableStateOf(ApkDownloadHelper.canInstallPackages(context)) }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        canInstall = ApkDownloadHelper.canInstallPackages(context)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (canInstall) EmeraldWin.copy(alpha = 0.75f) else SolarAmber.copy(alpha = 0.75f)),
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("update_download_completed")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Download complete",
                            tint = if (canInstall) EmeraldWin else SolarAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (canInstall) {
                                "Download Complete — Ready to Install!"
                            } else {
                                "Download Complete — Permission Needed"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (canInstall) EmeraldWin else SolarAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (canInstall) {
                            "Tap Install Update Now and confirm Update. Your Fire8 account and wallet data stay safe."
                        } else {
                            "Tap below, turn on 'Allow from this source' for Fire8, then press Back — the update installer opens automatically."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onOpenInstaller,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canInstall) EmeraldWin else SolarAmber,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_downloaded_apk_button")
                    ) {
                        Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (canInstall) "Install Update Now" else "Allow & Install Update",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        is ApkDownloadState.Failed -> {
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.65f)),
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("update_download_failed")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Download failed",
                        tint = CrimsonFire,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Download Failed",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonFire,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

