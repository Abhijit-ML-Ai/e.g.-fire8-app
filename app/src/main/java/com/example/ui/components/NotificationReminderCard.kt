package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Tournament
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AlertSyncForegroundService
import com.example.util.MatchReminder
import com.example.util.MatchReminderHelper
import com.example.util.NepalTimeHelper
import com.example.util.RoomNotificationHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationReminderCard(
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(RoomNotificationHelper.hasNotificationPermission(context)) }
    var autoRemind by remember { mutableStateOf(MatchReminderHelper.isAutoRemindEnabled(context)) }
    var leadMinutes by remember { mutableIntStateOf(MatchReminderHelper.getDefaultLeadMinutes(context)) }
    val activeReminders by MatchReminderHelper.remindersFlow.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
        MatchReminderHelper.getActiveReminders(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = RoomNotificationHelper.hasNotificationPermission(context)
                MatchReminderHelper.getActiveReminders(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted || RoomNotificationHelper.hasNotificationPermission(context)
        if (hasPermission) {
            RoomNotificationHelper.ensureChannel(context)
            AlertSyncForegroundService.start(context)
            onShowMessage("Live background Fire8 notifications enabled!")
        } else {
            onShowMessage("Enable notifications in Settings so Room alerts & reminders arrive.")
        }
    }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (hasPermission) TacticalCyan.copy(alpha = 0.55f) else CrimsonFire.copy(alpha = 0.65f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notification_reminder_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (hasPermission) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = "Notification status",
                        tint = if (hasPermission) TacticalCyan else CrimsonFire,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Loud Alerts & Reminders",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Works on Home screen & after Back press",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                StatusBadge(
                    text = if (hasPermission) "ACTIVE" else "OFF",
                    color = if (hasPermission) EmeraldWin else CrimsonFire,
                    modifier = Modifier.testTag("notif_status_badge")
                )
            }

            if (!hasPermission) {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotificationSettings(context)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire, contentColor = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enable_notifications_button")
                ) {
                    Icon(Icons.Default.NotificationsActive, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Enable Loud Notifications", fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSteel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Remind Joined Matches",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Automatically sets loud alarm before match start",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Switch(
                        checked = autoRemind,
                        onCheckedChange = { checked ->
                            autoRemind = checked
                            MatchReminderHelper.setAutoRemindEnabled(context, checked)
                            onShowMessage(
                                if (checked) "Auto match reminders enabled ($leadMinutes min before start)."
                                else "Auto match reminders turned off."
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = TacticalCyan
                        ),
                        modifier = Modifier.testTag("auto_remind_switch")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Default Reminder Time",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MatchReminderHelper.AVAILABLE_LEAD_MINUTES.forEach { mins ->
                        FilterChip(
                            selected = leadMinutes == mins,
                            onClick = {
                                leadMinutes = mins
                                MatchReminderHelper.setDefaultLeadMinutes(context, mins)
                                onShowMessage("Match reminders set to $mins min before start.")
                            },
                            label = { Text("${mins} min before") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TacticalCyan.copy(alpha = 0.2f),
                                selectedLabelColor = TacticalCyan
                            ),
                            modifier = Modifier.testTag("reminder_lead_${mins}m")
                        )
                    }
                }
            }

            if (activeReminders.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Scheduled Reminders (${activeReminders.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = SolarAmber
                    )
                    activeReminders.forEach { reminder ->
                        ActiveReminderRow(
                            reminder = reminder,
                            onCancel = {
                                MatchReminderHelper.cancelReminder(context, reminder.tournamentId)
                                onShowMessage("Reminder removed for ${reminder.title.ifBlank { "match" }}.")
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            RoomNotificationHelper.showPreviewStyledNotification(context)
                            onShowMessage("Sent top heads-up preview notification!")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_notification_button")
                ) {
                    Icon(Icons.Default.Alarm, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Test Alert", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { openNotificationSettings(context) },
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.testTag("open_notif_settings_button")
                ) {
                    Icon(Icons.Default.Settings, null, tint = TacticalCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sound", color = TacticalCyan)
                }
            }
            OutlinedButton(
                onClick = { openBatteryOptimizationSettings(context) },
                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_battery_settings_button")
            ) {
                Icon(Icons.Default.NotificationsActive, null, tint = CrimsonFire, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Allow Unrestricted Background (Recommended)", color = CrimsonFire)
            }
        }
    }
}

@Composable
private fun ActiveReminderRow(
    reminder: MatchReminder,
    onCancel: () -> Unit
) {
    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Alarm, null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                Column {
                    Text(
                        text = reminder.title.ifBlank { "Custom Match" },
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "Alerts ${NepalTimeHelper.formatReminderClock(reminder.triggerAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalCyan
                    )
                }
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_reminder_${reminder.tournamentId}")
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Cancel reminder",
                    tint = CrimsonFire,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchReminderPickerDialog(
    tournament: Tournament,
    slotNumber: Long,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val existing = remember(tournament.id) { MatchReminderHelper.getReminderFor(context, tournament.id) }
    val parsedStart = remember(tournament.scheduledTimeText) {
        NepalTimeHelper.parseScheduleTimeMillis(tournament.scheduledTimeText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Alarm, null, tint = TacticalCyan) },
        title = {
            Text(
                text = "Match Reminder",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tournament.title.ifBlank { "Fire8 Custom Match" },
                    style = MaterialTheme.typography.titleMedium,
                    color = SolarAmber,
                    fontWeight = FontWeight.Bold
                )
                if (existing != null) {
                    Surface(
                        color = TacticalCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.NotificationsActive, null, tint = TacticalCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Active: ${NepalTimeHelper.formatReminderClock(existing.triggerAtMillis)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TacticalCyan
                            )
                        }
                    }
                }

                if (parsedStart != null && parsedStart > System.currentTimeMillis() + 60_000L) {
                    Text(
                        text = "Before Match Start (${tournament.scheduledTimeText}):",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 15, 30).forEach { lead ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    RoomNotificationHelper.ensureChannel(context)
                                    val set = MatchReminderHelper.setBeforeStartReminder(context, tournament, slotNumber, lead)
                                    if (set != null) {
                                        onShowMessage("Loud reminder set: ${NepalTimeHelper.formatReminderClock(set.triggerAtMillis)}")
                                        onDismiss()
                                    }
                                },
                                label = { Text("${lead}m before") },
                                modifier = Modifier.testTag("remind_before_${lead}m")
                            )
                        }
                    }
                }

                Text(
                    text = "Quick Countdown Reminder:",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 5, 10, 15, 30).forEach { mins ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                RoomNotificationHelper.ensureChannel(context)
                                val set = MatchReminderHelper.setQuickReminder(context, tournament, slotNumber, mins)
                                onShowMessage("Reminder set for $mins min (${NepalTimeHelper.formatReminderClock(set.triggerAtMillis)})")
                                onDismiss()
                            },
                            label = { Text("In ${mins}m") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CarbonSurface
                            ),
                            modifier = Modifier.testTag("remind_in_${mins}m")
                        )
                    }
                }

                Text(
                    text = "Uses a loud Fire8 HUD alarm even when you press Home or Back.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        },
        confirmButton = {
            if (existing != null) {
                TextButton(
                    onClick = {
                        MatchReminderHelper.cancelReminder(context, tournament.id)
                        onShowMessage("Reminder cancelled.")
                        onDismiss()
                    },
                    modifier = Modifier.testTag("dialog_cancel_reminder_button")
                ) {
                    Icon(Icons.Default.AlarmOff, null, tint = CrimsonFire, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Remove", color = CrimsonFire)
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun openBatteryOptimizationSettings(context: android.content.Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        openNotificationSettings(context)
    }
}

private fun openNotificationSettings(context: android.content.Context) {
    runCatching {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
