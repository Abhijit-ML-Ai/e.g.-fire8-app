package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppConfig
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextSecondary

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
                onClick = { onUpdateNow(appConfig.updateDownloadUrl.trim()) },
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
