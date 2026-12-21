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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppConfig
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
    onCheckAgain: () -> Unit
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

                Button(
                    onClick = { onUpdateNow(appConfig.normalizedUpdateDownloadUrl) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarAmber,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("mandatory_update_now_button")
                ) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Update Now", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
    onDismiss: () -> Unit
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
            Button(
                onClick = { onUpdateNow(appConfig.normalizedUpdateDownloadUrl) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SolarAmber,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("app_update_now_button")
            ) {
                Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Update Now", fontWeight = FontWeight.Bold)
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
