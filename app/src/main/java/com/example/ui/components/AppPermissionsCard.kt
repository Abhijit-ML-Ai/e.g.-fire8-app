package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class PermissionRowItem(
    val permission: String,
    val label: String,
    val description: String,
    val icon: ImageVector
)

@Composable
fun AppPermissionsCard(
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val items = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(
                    PermissionRowItem(
                        permission = Manifest.permission.POST_NOTIFICATIONS,
                        label = "Notifications",
                        description = "Room ID/Pass alerts, updates, file downloads & Admin alerts",
                        icon = Icons.Default.NotificationsActive
                    )
                )
            }
            add(
                PermissionRowItem(
                    permission = Manifest.permission.CAMERA,
                    label = "Camera",
                    description = "Capture payment or match dispute proof photos",
                    icon = Icons.Default.CameraAlt
                )
            )
            add(
                PermissionRowItem(
                    permission = Manifest.permission.READ_CONTACTS,
                    label = "Contacts",
                    description = "Optional: quickly invite friends using your referral code",
                    icon = Icons.Default.Contacts
                )
            )
            add(
                PermissionRowItem(
                    permission = Manifest.permission.ACCESS_COARSE_LOCATION,
                    label = "Location (Approximate)",
                    description = "Optional: verify Nepal tournament region eligibility",
                    icon = Icons.Default.LocationOn
                )
            )
        }
    }

    val permissionStates = remember(refreshTick, items) {
        items.associate { item ->
            item.permission to (
                ContextCompat.checkSelfPermission(context, item.permission) ==
                    PackageManager.PERMISSION_GRANTED
                )
        }
    }
    val allGranted = permissionStates.values.all { it }
    val missingPermissions = items.filter { permissionStates[it.permission] != true }.map { it.permission }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        refreshTick++
        val grantedCount = result.values.count { it }
        if (grantedCount == result.size && result.isNotEmpty()) {
            onShowMessage("Permissions enabled!")
        } else if (grantedCount > 0) {
            onShowMessage("Enabled $grantedCount of ${result.size} permissions.")
        } else {
            onShowMessage("Permission denied. You can enable it anytime in Settings.")
        }
    }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (allGranted) EmeraldWin.copy(alpha = 0.55f) else BorderSteel),
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_permissions_card")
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
                        imageVector = Icons.Default.Security,
                        contentDescription = "App Permissions",
                        tint = if (allGranted) EmeraldWin else SolarAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "APP PERMISSIONS",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (allGranted) EmeraldWin else SolarAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusBadge(if (allGranted) "ALL ALLOWED" else "SETUP", if (allGranted) EmeraldWin else SolarAmber)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    val granted = permissionStates[item.permission] == true
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (granted) EmeraldWin.copy(alpha = 0.4f) else BorderSteel),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (granted) EmeraldWin else TacticalCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            if (granted) {
                                StatusBadge("ON", EmeraldWin)
                            } else {
                                OutlinedButton(
                                    onClick = { launcher.launch(arrayOf(item.permission)) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("grant_permission_${item.label.lowercase().substringBefore(' ')}")
                                ) {
                                    Text("Allow", color = TacticalCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!allGranted) {
                    Button(
                        onClick = { launcher.launch(missingPermissions.toTypedArray()) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarAmber,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("allow_all_permissions_button")
                    ) {
                        Text("Allow All", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_app_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Settings", color = TextSecondary, maxLines = 1)
                }
            }
        }
    }
}
