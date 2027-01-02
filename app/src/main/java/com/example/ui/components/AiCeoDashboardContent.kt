package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.AiCeoAutoPilot
import com.example.ai.AiCeoService
import com.example.ai.ExecutiveAuditReport
import com.example.ai.Fire8HealthScanner
import com.example.ai.HealthJumpTarget
import com.example.ai.HealthSeverity
import com.example.data.model.AiCeoPayroll
import com.example.data.model.AiEmployee
import com.example.data.model.AiEmployeeSpecialty
import com.example.data.model.AppConfig
import com.example.data.model.DisputeTicket
import com.example.data.model.Tournament
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningYellow
import com.example.util.AppCheckDiagnostics
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

private data class CeoChatMsg(val isUser: Boolean, val text: String)

private data class EmployeeTemplate(
    val name: String,
    val roleTitle: String,
    val specialty: AiEmployeeSpecialty,
    val instructions: String,
    val monthlySalary: Long
)

private val STARTER_EMPLOYEES = listOf(
    EmployeeTemplate(
        name = "RoomOps AI",
        roleTitle = "Custom Room Manager",
        specialty = AiEmployeeSpecialty.ROOM_MANAGER,
        instructions = "Manage Free Fire custom rooms (Full Map & Clash Squad): flag matches missing Room ID/Password, check slot fill rates, recommend peak schedules, and draft balanced room setups.",
        monthlySalary = 3000L
    ),
    EmployeeTemplate(
        name = "Growth Pulse AI",
        roleTitle = "Player Acquisition Lead",
        specialty = AiEmployeeSpecialty.GROWTH,
        instructions = "Find the fastest ways to grow daily active Free Fire players using referrals, entry fee pricing, and peak-time Full Map rooms.",
        monthlySalary = 4000L
    ),
    EmployeeTemplate(
        name = "Bug Hunter AI",
        roleTitle = "QA & Operations Fixer",
        specialty = AiEmployeeSpecialty.BUG_FIX,
        instructions = "Spot stuck rooms, wallet limit mistakes, overdue approvals, and user-reported bugs. Return exact step-by-step fixes.",
        monthlySalary = 5000L
    ),
    EmployeeTemplate(
        name = "Proof Auditor AI",
        roleTitle = "Anti-Fraud Reviewer",
        specialty = AiEmployeeSpecialty.PROOF_AUDIT,
        instructions = "Summarize proof conflicts, fake claim trends, and recommend fair strike/ban thresholds to protect honest winners.",
        monthlySalary = 3500L
    ),
    EmployeeTemplate(
        name = "Support Concierge AI",
        roleTitle = "Issue Resolution Specialist",
        specialty = AiEmployeeSpecialty.SUPPORT,
        instructions = "Triage open custom issues, wallet delays, and deletion requests, and draft short empathetic responses Admin can paste.",
        monthlySalary = 3000L
    )
)

@Composable
fun AiCeoDashboardContent(
    appConfig: AppConfig,
    allUsers: List<UserProfile>,
    tournaments: List<Tournament>,
    allTransactions: List<WalletTransaction>,
    allDisputes: List<DisputeTicket>,
    aiEmployees: List<AiEmployee>,
    aiCeoPayroll: AiCeoPayroll = AiCeoPayroll(),
    allUserDevices: List<com.example.data.model.UserDeviceInfo> = emptyList(),
    isBusy: Boolean,
    onJumpToTarget: (HealthJumpTarget) -> Unit,
    onApplyConfigSuggestion: (AppConfig) -> Unit,
    onCreateAiEmployee: (String, String, AiEmployeeSpecialty, String, Long) -> Unit,
    onUpdateAiEmployeeSalary: (AiEmployee, Long) -> Unit = { _, _ -> },
    onPayAiEmployeeSalary: (AiEmployee, String) -> Unit = { _, _ -> },
    onSaveAiCeoPayroll: (AiCeoPayroll) -> Unit = {},
    onSaveAiCeoSettingsWithFeedback: (AiCeoPayroll, String) -> Unit = { _, _ -> },
    onPayAiCeoSalary: (AiCeoPayroll, String) -> Unit = { _, _ -> },
    onPayAllActiveAiSalaries: (AiCeoPayroll, List<AiEmployee>, String) -> Unit = { _, _, _ -> },
    onSaveAiEmployeeReport: (AiEmployee, String) -> Unit,
    onToggleAiEmployeeStatus: (AiEmployee, Boolean) -> Unit,
    onDeleteAiEmployee: (AiEmployee) -> Unit,
    onCreateCustomRoom: (NewCustomRoomParams) -> Unit = {},
    onOpenManageRooms: () -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val ceoService = remember { AiCeoService() }

    val healthSnapshot = remember(appConfig, allUsers, tournaments, allTransactions, allDisputes, aiEmployees, aiCeoPayroll) {
        Fire8HealthScanner.scan(
            appConfig = appConfig,
            users = allUsers,
            tournaments = tournaments,
            transactions = allTransactions,
            disputes = allDisputes,
            aiEmployees = aiEmployees,
            ceoPayroll = aiCeoPayroll
        )
    }

    var subTab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Ask CEO, 2=AI Team, 3=Payroll
    var preferNepali by remember(aiCeoPayroll.preferredLanguage) { mutableStateOf(aiCeoPayroll.isNepali) }
    var showVoiceCall by remember { mutableStateOf(false) }

    var auditReport by remember { mutableStateOf<ExecutiveAuditReport?>(null) }
    var auditLoading by remember { mutableStateOf(false) }
    var auditError by remember { mutableStateOf<String?>(null) }

    var briefingLoading by remember { mutableStateOf(false) }
    var liveBriefingText by remember { mutableStateOf("") }
    var briefingError by remember { mutableStateOf<String?>(null) }

    var appCheckBannerMsg by remember { mutableStateOf<String?>(null) }
    val appCheckStatus = remember(context, appCheckBannerMsg) { AppCheckDiagnostics.inspect(context) }

    val chatHistory = remember { mutableStateListOf<CeoChatMsg>() }
    val modelHistory = remember { mutableListOf<Content>() }
    var chatInput by remember { mutableStateOf("") }
    var chatStreaming by remember { mutableStateOf(false) }
    var chatError by remember { mutableStateOf<String?>(null) }

    var runningEmployeeId by remember { mutableStateOf<String?>(null) }
    var streamingEmployeeText by remember { mutableStateOf("") }
    var employeeError by remember { mutableStateOf<String?>(null) }
    var showHireDialog by remember { mutableStateOf(false) }
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var salaryEditEmployee by remember { mutableStateOf<AiEmployee?>(null) }
    var testingConnection by remember { mutableStateOf(false) }
    var connectionStatusMsg by remember { mutableStateOf<String?>(null) }
    val hasRoomManager = remember(aiEmployees) {
        aiEmployees.any { it.parsedSpecialty == AiEmployeeSpecialty.ROOM_MANAGER }
    }
    var autoPilotRunning by remember { mutableStateOf(false) }
    var autoPilotCheckedKey by remember { mutableStateOf("") }
    val multiDeviceCount = remember(allUserDevices) {
        allUserDevices
            .filter { it.deviceHash.isNotBlank() }
            .groupBy { it.deviceHash }
            .count { it.value.size > 1 }
    }

    val setLanguage: (Boolean) -> Unit = { nepali ->
        preferNepali = nepali
        onSaveAiCeoPayroll(aiCeoPayroll.copy(preferredLanguage = if (nepali) "ne" else "en"))
    }

    val saveDailyBriefing: (String) -> Unit = { text ->
        onSaveAiCeoPayroll(
            aiCeoPayroll.copy(
                lastBriefingDate = healthSnapshot.todayKey,
                lastBriefingText = text.take(6000),
                preferredLanguage = if (preferNepali) "ne" else "en"
            )
        )
    }

    val cachedTodayBriefing = remember(aiCeoPayroll.lastBriefingDate, aiCeoPayroll.lastBriefingText, healthSnapshot.todayKey) {
        if (aiCeoPayroll.lastBriefingDate == healthSnapshot.todayKey && aiCeoPayroll.lastBriefingText.isNotBlank()) {
            aiCeoPayroll.lastBriefingText
        } else {
            null
        }
    }

    val runBriefing: () -> Unit = {
        if (!briefingLoading) {
            briefingLoading = true
            briefingError = null
            liveBriefingText = if (preferNepali) "आजको नाफा-घाटा र चुनौती जाँच गर्दैछु..." else "Preparing today's briefing..."
            scope.launch {
                try {
                    val reply = ceoService.streamDailyBriefing(
                        snapshotText = healthSnapshot.promptSummary,
                        preferNepali = preferNepali,
                        onPartial = { partial -> liveBriefingText = partial }
                    )
                    if (reply.isNotBlank()) {
                        liveBriefingText = reply
                        saveDailyBriefing(reply)
                        onShowMessage(if (preferNepali) "आजको दैनिक रिपोर्ट तयार भयो!" else "Today's daily briefing ready!")
                    } else {
                        briefingError = "AI CEO returned an empty briefing."
                    }
                } catch (e: TimeoutCancellationException) {
                    liveBriefingText = ""
                    briefingError = "Daily briefing timed out. Please retry."
                    Log.e("AiCeoDashboard", "Daily briefing timed out", e)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    liveBriefingText = ""
                    val msg = AiCeoService.formatError(e)
                    briefingError = msg
                    Log.e("AiCeoDashboard", "Daily briefing failed: $msg", e)
                    if (AiCeoService.isAppCheckError(e)) {
                        appCheckBannerMsg = msg
                    }
                } finally {
                    briefingLoading = false
                }
            }
        }
    }

    val runConnectionTest: () -> Unit = {
        if (!testingConnection) {
            testingConnection = true
            connectionStatusMsg = "Refreshing App Check token & testing AI CEO..."
            scope.launch {
                try {
                    val verify = AppCheckDiagnostics.verifyTokenNow(context)
                    if (!verify.isOk) {
                        connectionStatusMsg = "App Check FAILED: ${verify.summary}"
                        appCheckBannerMsg = verify.summary
                        return@launch
                    }
                    val pong = ceoService.pingCheck()
                    appCheckBannerMsg = null
                    connectionStatusMsg = "Connected! ${verify.summary} AI reply: $pong"
                    onShowMessage("AI CEO & App Check verified!")
                } catch (e: TimeoutCancellationException) {
                    connectionStatusMsg = "AI ping timed out. Check internet and retry."
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = AiCeoService.formatError(e)
                    connectionStatusMsg = "AI FAILED: $msg"
                    if (AiCeoService.isAppCheckError(e)) {
                        appCheckBannerMsg = msg
                    }
                } finally {
                    testingConnection = false
                }
            }
        }
    }

    val runAutoPilot: (Boolean) -> Unit = { applyActions ->
        if (!autoPilotRunning) {
            autoPilotRunning = true
            val decision = AiCeoAutoPilot.evaluate(
                snapshot = healthSnapshot,
                appConfig = appConfig,
                users = allUsers,
                devices = allUserDevices,
                tournaments = tournaments,
                transactions = allTransactions,
                disputes = allDisputes,
                preferNepali = preferNepali
            )
            if (applyActions) {
                decision.suggestedConfig?.let { cfg -> onApplyConfigSuggestion(cfg) }
                decision.suggestedRoom?.let { room -> onCreateCustomRoom(room) }
            }
            onSaveAiCeoPayroll(
                aiCeoPayroll.copy(
                    lastAutoPilotDate = healthSnapshot.todayKey,
                    lastAutoPilotSummary = decision.summaryText.take(4000),
                    preferredLanguage = if (preferNepali) "ne" else "en"
                )
            )
            autoPilotRunning = false
            onShowMessage(
                if (preferNepali) "AI CEO Auto-Pilot निर्णय तयार भयो!" else "AI CEO Auto-Pilot decision saved!"
            )
        }
    }

    // Automatically run once per day when Auto-Pilot is ON and Admin opens the AI CEO panel.
    LaunchedEffect(aiCeoPayroll.autoPilotEnabled, aiCeoPayroll.lastAutoPilotDate, healthSnapshot.todayKey, allUsers.size) {
        if (aiCeoPayroll.autoPilotEnabled &&
            aiCeoPayroll.lastAutoPilotDate != healthSnapshot.todayKey &&
            autoPilotCheckedKey != healthSnapshot.todayKey &&
            allUsers.isNotEmpty()
        ) {
            autoPilotCheckedKey = healthSnapshot.todayKey
            runAutoPilot(false)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    label = { Text("Overview") },
                    modifier = Modifier.testTag("ai_ceo_overview_chip")
                )
            }
            item {
                FilterChip(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    label = { Text(if (preferNepali) "Ask (नेपाली)" else "Ask CEO") },
                    modifier = Modifier.testTag("ai_ceo_chat_chip")
                )
            }
            item {
                FilterChip(
                    selected = subTab == 2,
                    onClick = { subTab = 2 },
                    label = { Text("AI Team (${aiEmployees.size})") },
                    modifier = Modifier.testTag("ai_ceo_team_chip")
                )
            }
            item {
                FilterChip(
                    selected = subTab == 3,
                    onClick = { subTab = 3 },
                    label = { Text("Payroll") },
                    modifier = Modifier.testTag("ai_ceo_payroll_chip")
                )
            }
        }

        // Show App Check error banner across ALL AI CEO tabs so it's never hidden on Ask/Team/Payroll
        val activeAppCheckError = appCheckBannerMsg
        if (activeAppCheckError != null) {
            Surface(
                color = WarningYellow.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, WarningYellow.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("app_check_status_banner")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Warning, null, tint = WarningYellow, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (appCheckStatus.isDebugBuild) "App Check Error (Debug Build)" else "App Check Error",
                                style = MaterialTheme.typography.titleSmall,
                                color = WarningYellow,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { appCheckBannerMsg = null },
                            modifier = Modifier.testTag("app_check_dismiss_button")
                        ) {
                            Text("Dismiss", color = TextSecondary)
                        }
                    }
                    Text(
                        text = "$activeAppCheckError\n${appCheckStatus.summary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    appCheckStatus.firebaseProjectId?.let { pid ->
                        Text(
                            text = "Project: $pid" + (appCheckStatus.firebaseAppId?.let { " • App ID: $it" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    if (appCheckStatus.isDebugBuild && !appCheckStatus.localDebugToken.isNullOrBlank()) {
                        Text(
                            text = "Exact Phone Debug UUID (paste into Value, NOT Name):",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SelectionContainer {
                                Text(
                                    text = appCheckStatus.localDebugToken,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = TextPrimary,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = runConnectionTest,
                            enabled = !testingConnection,
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.7f)),
                            modifier = Modifier.weight(1f).testTag("app_check_refresh_test_button")
                        ) {
                            if (testingConnection) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = TacticalCyan)
                            } else {
                                Icon(Icons.Default.Refresh, null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text("Refresh & Test", color = TacticalCyan)
                        }
                        if (appCheckStatus.isDebugBuild && !appCheckStatus.localDebugToken.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(appCheckStatus.localDebugToken.trim()))
                                    onShowMessage("Debug UUID copied. Paste into Firebase Console -> App Check -> Apps -> Manage debug tokens -> Value.")
                                },
                                border = BorderStroke(1.dp, WarningYellow.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f).testTag("app_check_copy_uuid_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, null, tint = WarningYellow, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy UUID", color = WarningYellow)
                            }
                        }
                    }
                    appCheckStatus.consoleAppsUrl?.let { url ->
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure {
                                    clipboard.setText(AnnotatedString(url))
                                    onShowMessage("Link copied: $url")
                                }
                            },
                            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().testTag("app_check_open_console_button")
                        ) {
                            Icon(Icons.Default.OpenInNew, null, tint = EmeraldWin, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Firebase App Check Console", color = EmeraldWin)
                        }
                    }
                }
            }
        }

        when (subTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Voice Call + Health Card
                item {
                    val displayScore = auditReport?.healthScore ?: healthSnapshot.localScore
                    val scoreColor = when {
                        displayScore >= 80 -> EmeraldWin
                        displayScore >= 55 -> WarningYellow
                        else -> CrimsonFire
                    }
                    Surface(
                        color = SlateCard,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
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
                                    Icon(Icons.Default.Psychology, null, tint = SolarAmber, modifier = Modifier.size(26.dp))
                                    Column {
                                        Text("FIRE8 AI CEO", style = MaterialTheme.typography.titleMedium, color = SolarGold, fontWeight = FontWeight.Bold)
                                        Text(
                                            if (preferNepali) "नेपाली आवाज कल & दैनिक रिपोर्ट" else (auditReport?.growthStage ?: "Live Health Monitor"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Surface(
                                    color = scoreColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "$displayScore/100",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scoreColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            // Mini P&L Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val todayColor = if (healthSnapshot.todayProfit >= 0) EmeraldWin else CrimsonFire
                                Surface(
                                    color = todayColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            if (preferNepali) "आजको ${if (healthSnapshot.todayProfit >= 0) "नाफा" else "घाटा"}" else "Today P&L",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text("₹${healthSnapshot.todayProfit}", style = MaterialTheme.typography.titleSmall, color = todayColor, fontWeight = FontWeight.Bold)
                                    }
                                }
                                val netColor = if (healthSnapshot.netProfitAfterPayroll >= 0) TacticalCyan else CrimsonFire
                                Surface(
                                    color = netColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            if (preferNepali) "तलबपछि नेट" else "After Payroll",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text("₹${healthSnapshot.netProfitAfterPayroll}", style = MaterialTheme.typography.titleSmall, color = netColor, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Button(
                                onClick = { showVoiceCall = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("ai_ceo_voice_call_button")
                            ) {
                                Icon(Icons.Default.Call, null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (preferNepali) "AI CEO लाई कल गर्नुहोस् (नेपाली)" else "Call AI CEO (Voice)",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (auditLoading) return@OutlinedButton
                                        auditLoading = true
                                        auditError = null
                                        scope.launch {
                                            try {
                                                auditReport = ceoService.runExecutiveAudit(healthSnapshot.promptSummary, preferNepali)
                                                onShowMessage("AI CEO audit complete!")
                                            } catch (e: TimeoutCancellationException) {
                                                auditError = "AI CEO timed out. Please retry."
                                                Log.e("AiCeoDashboard", "Audit timed out", e)
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                val msg = AiCeoService.formatError(e)
                                                auditError = msg
                                                Log.e("AiCeoDashboard", "Audit failed: $msg", e)
                                                if (AiCeoService.isAppCheckError(e)) {
                                                    appCheckBannerMsg = msg
                                                }
                                            } finally {
                                                auditLoading = false
                                            }
                                        }
                                    },
                                    enabled = !auditLoading,
                                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("ai_ceo_run_audit_button")
                                ) {
                                    if (auditLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SolarAmber, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Auditing...", color = SolarAmber)
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Run Audit", color = SolarAmber, fontWeight = FontWeight.Bold)
                                    }
                                }
                                FilterChip(
                                    selected = preferNepali,
                                    onClick = { setLanguage(true) },
                                    label = { Text("नेपाली") }
                                )
                                FilterChip(
                                    selected = !preferNepali,
                                    onClick = { setLanguage(false) },
                                    label = { Text("EN") }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (!hasRoomManager) {
                                            val tpl = STARTER_EMPLOYEES.first()
                                            onCreateAiEmployee(tpl.name, tpl.roleTitle, tpl.specialty, tpl.instructions, tpl.monthlySalary)
                                            subTab = 2
                                        } else {
                                            showCreateRoomDialog = true
                                        }
                                    },
                                    enabled = !isBusy,
                                    border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.7f)),
                                    modifier = Modifier.weight(1f).testTag("ai_ceo_room_staff_button")
                                ) {
                                    Icon(Icons.Default.SportsEsports, null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (hasRoomManager) "Make Custom Room" else "Hire Room Staff", color = TacticalCyan, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = runConnectionTest,
                                    enabled = !testingConnection,
                                    border = BorderStroke(1.dp, BorderSteel),
                                    modifier = Modifier.testTag("ai_ceo_test_connection_button")
                                ) {
                                    if (testingConnection) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = TextPrimary)
                                    } else {
                                        Icon(Icons.Default.Refresh, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text("Test AI", color = TextSecondary)
                                }
                            }

                            connectionStatusMsg?.let { status ->
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (status.startsWith("Connected!")) EmeraldWin else WarningYellow
                                )
                            }

                            auditError?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = CrimsonFire)
                            }
                        }
                    }
                }

                // (App Check diagnostic banner is rendered above the sub-tab content so every tab shows it.)

                // Autonomous Growth Auto-Pilot Card (works even when Admin is away or cloud AI is offline)
                item {
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = if (aiCeoPayroll.autoPilotEnabled) 0.6f else 0.25f)),
                        modifier = Modifier.fillMaxWidth().testTag("ai_ceo_autopilot_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (preferNepali) "स्वतन्त्र ग्रोथ मोड (Auto-Pilot CEO)" else "AUTONOMOUS GROWTH AUTO-PILOT",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldWin,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (preferNepali) "तपाईं नहुँदा पनि दैनिक ग्रोथ, कोठा र फ्रड जाँच" else "Daily self-decisions for growth, rooms & multi-ID safety",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Switch(
                                    checked = aiCeoPayroll.autoPilotEnabled,
                                    onCheckedChange = { enabled ->
                                        onSaveAiCeoPayroll(aiCeoPayroll.copy(autoPilotEnabled = enabled))
                                        onShowMessage(if (enabled) "Auto-Pilot Growth ON!" else "Auto-Pilot Growth paused.")
                                    }
                                )
                            }
                            if (multiDeviceCount > 0) {
                                Text(
                                    text = "⚠ Multi-ID Alert: $multiDeviceCount phone(s) have multiple accounts. Check Users → Multi-ID.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonFire,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (aiCeoPayroll.lastAutoPilotSummary.isNotBlank()) {
                                Text(
                                    text = aiCeoPayroll.lastAutoPilotSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { runAutoPilot(true) },
                                    enabled = !autoPilotRunning && !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                    modifier = Modifier.weight(1f).testTag("ai_ceo_run_autopilot_button")
                                ) {
                                    Text(
                                        if (preferNepali) "अहिले Auto-Pilot चलाउनुहोस्" else "Run & Apply Growth",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onJumpToTarget(HealthJumpTarget.USERS) },
                                    border = BorderStroke(1.dp, if (multiDeviceCount > 0) CrimsonFire.copy(alpha = 0.7f) else BorderSteel)
                                ) {
                                    Text(
                                        if (multiDeviceCount > 0) "IDs ($multiDeviceCount)" else "Users",
                                        color = if (multiDeviceCount > 0) CrimsonFire else TacticalCyan
                                    )
                                }
                            }
                        }
                    }
                }

                // Daily Nepali Briefing Card
                item {
                    val shownBriefing = if (briefingLoading || liveBriefingText.isNotBlank()) liveBriefingText else cachedTodayBriefing
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (preferNepali) "दैनिक नेपाली ब्रिफिङ (${healthSnapshot.todayKey})" else "DAILY CEO BRIEFING (${healthSnapshot.todayKey})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TacticalCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (preferNepali) "नाफा/घाटा, चुनौतीहरू र अब के थप्ने" else "Profit/loss, challenges & what to add next",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                StatusBadge(
                                    text = if (cachedTodayBriefing != null) "READY" else "NEW",
                                    color = if (cachedTodayBriefing != null) EmeraldWin else SolarAmber
                                )
                            }

                            if (!shownBriefing.isNullOrBlank()) {
                                Text(shownBriefing, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            briefingError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CrimsonFire) }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = runBriefing,
                                    enabled = !briefingLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                                    modifier = Modifier.weight(1f).testTag("ai_daily_briefing_button")
                                ) {
                                    if (briefingLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = ObsidianBg, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Generating...", fontWeight = FontWeight.Bold)
                                    } else {
                                        Text(
                                            if (preferNepali) "आजको रिपोर्ट सुन्नुहोस्" else "Generate Daily Briefing",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (!shownBriefing.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = { showVoiceCall = true },
                                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.65f))
                                    ) {
                                        Icon(Icons.Default.Call, null, tint = EmeraldWin, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                auditReport?.let { report ->
                    item {
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(report.headline, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                if (report.bugsAndRisks.isNotEmpty()) {
                                    Text(if (preferNepali) "समस्या / चुनौतीहरू" else "BUGS & RISKS TO FIX", style = MaterialTheme.typography.labelSmall, color = CrimsonFire)
                                    report.bugsAndRisks.forEach { itemText ->
                                        Text("• $itemText", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                if (report.growthPlaybook.isNotEmpty()) {
                                    Text(if (preferNepali) "ग्रोथ प्लान (के थप्ने)" else "GROWTH PLAYBOOK", style = MaterialTheme.typography.labelSmall, color = EmeraldWin)
                                    report.growthPlaybook.forEach { itemText ->
                                        Text("• $itemText", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                val recRef = report.recommendedReferralBonus
                                val recMinDep = report.recommendedMinDeposit
                                if (recRef != null || recMinDep != null) {
                                    OutlinedButton(
                                        onClick = {
                                            val updated = appConfig.copy(
                                                referralBonus = recRef ?: appConfig.referralBonus,
                                                minDeposit = recMinDep ?: appConfig.minDeposit
                                            )
                                            onApplyConfigSuggestion(updated)
                                        },
                                        enabled = !isBusy,
                                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.TrendingUp, null, tint = EmeraldWin, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Apply AI Target (Ref ₹${recRef ?: appConfig.referralBonus} • Min Dep ₹${recMinDep ?: appConfig.minDeposit})",
                                            color = EmeraldWin
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.BugReport, null, tint = CrimsonFire, modifier = Modifier.size(18.dp))
                        Text("LIVE BUG & QUEUE SCAN (${healthSnapshot.findings.size})", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }

                items(healthSnapshot.findings, key = { it.id }) { finding ->
                    val accent = when (finding.severity) {
                        HealthSeverity.CRITICAL -> CrimsonFire
                        HealthSeverity.WARNING -> WarningYellow
                        HealthSeverity.GROWTH -> EmeraldWin
                    }
                    Surface(
                        color = SlateCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(finding.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                StatusBadge(finding.severity.name, accent)
                            }
                            Text(finding.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            TextButton(
                                onClick = { onJumpToTarget(finding.target) },
                                colors = ButtonDefaults.textButtonColors(contentColor = accent)
                            ) {
                                Text(finding.actionLabel, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            1 -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = preferNepali, onClick = { setLanguage(true) }, label = { Text("नेपाली") })
                        FilterChip(selected = !preferNepali, onClick = { setLanguage(false) }, label = { Text("EN") })
                    }
                    OutlinedButton(
                        onClick = { showVoiceCall = true },
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Default.Call, null, tint = EmeraldWin, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (preferNepali) "Voice Call" else "Call", color = EmeraldWin)
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val quickPrompts = if (preferNepali) {
                        listOf(
                            "आजको नाफा घाटा कति भयो?",
                            "आज के चुनौतीहरू छन्?",
                            "एपमा अब के थप्ने?",
                            "AI टिमको तलब बजेट ठीक छ?"
                        )
                    } else {
                        listOf(
                            "What is today's profit or loss?",
                            "What bugs or risks need fixing?",
                            "What should we add next?",
                            "Is our AI payroll sustainable?"
                        )
                    }
                    quickPrompts.forEach { quick ->
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { chatInput = quick },
                                label = { Text(quick) }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (chatHistory.isEmpty()) {
                        item {
                            EmptyArenaBox(
                                icon = { Icon(Icons.Default.Psychology, null, tint = SolarAmber, modifier = Modifier.size(34.dp)) },
                                title = if (preferNepali) "AI CEO सँग नेपालीमा कुरा गर्नुहोस्" else "Talk to your AI CEO",
                                subtitle = if (preferNepali) {
                                    "नाफा/घाटा, समस्या समाधान, ग्रोथ प्लान, वा AI कर्मचारीको तलब बारे सोध्नुहोस्।"
                                } else {
                                    "Ask about profit/loss, growth plans, bug fixes, or AI team payroll."
                                }
                            )
                        }
                    }
                    items(chatHistory.size) { idx ->
                        val msg = chatHistory[idx]
                        Surface(
                            color = if (msg.isUser) SolarAmber.copy(alpha = 0.16f) else SlateCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (msg.isUser) SolarAmber.copy(alpha = 0.55f) else BorderSteel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    if (msg.isUser) (if (preferNepali) "तपाईं (ADMIN)" else "YOU (ADMIN)") else "AI CEO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isUser) SolarAmber else TacticalCyan
                                )
                                Text(msg.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }

                chatError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = CrimsonFire)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { if (it.length <= 500) chatInput = it },
                        placeholder = { Text(if (preferNepali) "नेपालीमा सोध्नुहोस्..." else "Ask AI CEO...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("ai_ceo_chat_input")
                    )
                    IconButton(
                        onClick = {
                            val prompt = chatInput.trim()
                            if (prompt.isEmpty() || chatStreaming) return@IconButton
                            chatInput = ""
                            chatError = null
                            chatStreaming = true
                            chatHistory.add(CeoChatMsg(isUser = true, text = prompt))
                            val replyIdx = chatHistory.size
                            chatHistory.add(CeoChatMsg(isUser = false, text = if (preferNepali) "सोच्दैछु..." else "Thinking..."))
                            scope.launch {
                                try {
                                    val finalReply = ceoService.streamChat(
                                        userMessage = prompt,
                                        history = modelHistory.toList(),
                                        snapshotText = healthSnapshot.promptSummary,
                                        preferNepali = preferNepali,
                                        onPartial = { partial ->
                                            chatHistory[replyIdx] = CeoChatMsg(isUser = false, text = partial)
                                        }
                                    )
                                    if (finalReply.isNotBlank()) {
                                        chatHistory[replyIdx] = CeoChatMsg(isUser = false, text = finalReply)
                                        modelHistory.add(content("user") { text(prompt) })
                                        modelHistory.add(content("model") { text(finalReply) })
                                    } else {
                                        chatError = "AI CEO returned an empty reply."
                                        chatHistory.removeAt(replyIdx)
                                    }
                                } catch (e: TimeoutCancellationException) {
                                    chatError = "AI CEO timed out. Please try again."
                                    Log.e("AiCeoDashboard", "Chat timed out", e)
                                    chatHistory.removeAt(replyIdx)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    val msg = AiCeoService.formatError(e)
                                    chatError = msg
                                    Log.e("AiCeoDashboard", "Chat failed: $msg", e)
                                    if (AiCeoService.isAppCheckError(e)) {
                                        appCheckBannerMsg = msg
                                    }
                                    chatHistory.removeAt(replyIdx)
                                } finally {
                                    chatStreaming = false
                                }
                            }
                        },
                        enabled = !chatStreaming && chatInput.isNotBlank(),
                        modifier = Modifier.testTag("ai_ceo_chat_send")
                    ) {
                        if (chatStreaming) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SolarAmber, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to AI CEO", tint = SolarAmber)
                        }
                    }
                }
            }

            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(
                        onClick = { showHireDialog = true },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_hire_employee_button")
                    ) {
                        Icon(Icons.Default.GroupAdd, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Hire New AI Employee", fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    Text("QUICK-HIRE STARTERS (WITH MONTHLY SALARY)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(STARTER_EMPLOYEES, key = { it.name }) { tpl ->
                            val alreadyHired = aiEmployees.any { it.name.equals(tpl.name, ignoreCase = true) }
                            OutlinedButton(
                                onClick = {
                                    onCreateAiEmployee(tpl.name, tpl.roleTitle, tpl.specialty, tpl.instructions, tpl.monthlySalary)
                                },
                                enabled = !isBusy && !alreadyHired,
                                border = BorderStroke(1.dp, BorderSteel)
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (alreadyHired) "${tpl.name} ✓" else "${tpl.name} (₹${tpl.monthlySalary})")
                            }
                        }
                    }
                }

                employeeError?.let { err ->
                    item {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = CrimsonFire)
                    }
                }

                if (aiEmployees.isEmpty()) {
                    item {
                        EmptyArenaBox(
                            icon = { Icon(Icons.Default.GroupAdd, null, tint = TacticalCyan, modifier = Modifier.size(34.dp)) },
                            title = "No AI Employees hired yet",
                            subtitle = "Add a starter above or let the AI CEO design a custom specialist with a monthly salary."
                        )
                    }
                } else {
                    items(aiEmployees, key = { it.id }) { emp ->
                        val isRunning = runningEmployeeId == emp.id
                        var showReport by remember(emp.id) { mutableStateOf(emp.lastReport.isNotBlank()) }
                        val paidThisMonth = emp.isPaidForMonth(healthSnapshot.monthKey)
                        Surface(
                            color = SlateCard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (emp.isActive) TacticalCyan.copy(alpha = 0.45f) else BorderSteel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(emp.name, style = MaterialTheme.typography.titleSmall, color = SolarAmber, fontWeight = FontWeight.Bold)
                                        Text("${emp.roleTitle} • ${emp.parsedSpecialty.label}", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                                    }
                                    Switch(
                                        checked = emp.isActive,
                                        onCheckedChange = { active -> onToggleAiEmployeeStatus(emp, active) }
                                    )
                                }

                                // Salary row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Salary: ₹${emp.monthlySalary}/mo • Paid: ₹${emp.totalPaid}", style = MaterialTheme.typography.labelSmall, color = SolarGold)
                                        Text(
                                            if (paidThisMonth) "Paid for ${healthSnapshot.monthKey}" else "Due for ${healthSnapshot.monthKey}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (paidThisMonth) EmeraldWin else WarningYellow
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { salaryEditEmployee = emp }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit salary", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        TextButton(
                                            onClick = { onPayAiEmployeeSalary(emp, healthSnapshot.monthKey) },
                                            enabled = !isBusy && !paidThisMonth && emp.monthlySalary > 0L
                                        ) {
                                            Text(if (paidThisMonth) "Paid ✓" else "Pay ₹${emp.monthlySalary}", color = if (paidThisMonth) EmeraldWin else SolarAmber, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Text(emp.instructions, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            if (isRunning) return@Button
                                            runningEmployeeId = emp.id
                                            streamingEmployeeText = if (preferNepali) "काम गर्दैछ..." else "Working on mission..."
                                            employeeError = null
                                            showReport = true
                                            scope.launch {
                                                try {
                                                    val finalReport = ceoService.streamEmployeeMission(
                                                        employee = emp,
                                                        snapshotText = healthSnapshot.promptSummary,
                                                        preferNepali = preferNepali,
                                                        onPartial = { partial -> streamingEmployeeText = partial }
                                                    )
                                                    if (finalReport.isNotBlank()) {
                                                        onSaveAiEmployeeReport(emp, finalReport)
                                                        onShowMessage("${emp.name} submitted a new report.")
                                                    } else {
                                                        employeeError = "${emp.name} returned an empty report."
                                                    }
                                                } catch (e: TimeoutCancellationException) {
                                                    employeeError = "${emp.name} timed out. Retry in a moment."
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    val msg = e.localizedMessage ?: "Mission failed."
                                                    employeeError = msg
                                                    if (AiCeoService.isAppCheckError(e)) {
                                                        appCheckBannerMsg = msg
                                                    }
                                                } finally {
                                                    runningEmployeeId = null
                                                }
                                            }
                                        },
                                        enabled = !isRunning && emp.isActive,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isRunning) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = ObsidianBg, strokeWidth = 2.dp)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Running...", fontWeight = FontWeight.Bold)
                                        } else {
                                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Run Mission", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteAiEmployee(emp) },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete AI employee", tint = CrimsonFire)
                                    }
                                }
                                if (emp.parsedSpecialty == AiEmployeeSpecialty.ROOM_MANAGER) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { showCreateRoomDialog = true },
                                            enabled = !isBusy,
                                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.7f)),
                                            modifier = Modifier.weight(1f).testTag("room_manager_create_room_button")
                                        ) {
                                            Icon(Icons.Default.Add, null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Make Custom Room", color = SolarAmber, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = onOpenManageRooms,
                                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.7f)),
                                            modifier = Modifier.testTag("room_manager_open_staff_rooms_button")
                                        ) {
                                            Text("Manage", color = TacticalCyan)
                                        }
                                    }
                                }
                                val displayedReport = if (isRunning) streamingEmployeeText else emp.lastReport
                                AnimatedVisibility(visible = showReport && displayedReport.isNotBlank()) {
                                    Surface(
                                        color = CarbonSurface,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, BorderSteel),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = displayedReport,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> PayrollTabContent(
                aiCeoPayroll = aiCeoPayroll,
                aiEmployees = aiEmployees,
                monthKey = healthSnapshot.monthKey,
                allTimeProfit = healthSnapshot.allTimeProfit,
                todayProfit = healthSnapshot.todayProfit,
                yesterdayProfit = healthSnapshot.yesterdayProfit,
                monthlyPayrollBudget = healthSnapshot.monthlyPayrollBudget,
                totalPayrollPaid = healthSnapshot.totalPayrollPaid,
                netProfitAfterPayroll = healthSnapshot.netProfitAfterPayroll,
                isBusy = isBusy,
                onSaveSettings = onSaveAiCeoSettingsWithFeedback,
                onPayCeo = { onPayAiCeoSalary(aiCeoPayroll, healthSnapshot.monthKey) },
                onPayEmployee = { emp -> onPayAiEmployeeSalary(emp, healthSnapshot.monthKey) },
                onEditEmployeeSalary = { emp -> salaryEditEmployee = emp },
                onPayAll = { onPayAllActiveAiSalaries(aiCeoPayroll, aiEmployees, healthSnapshot.monthKey) }
            )
        }
    }

    if (showVoiceCall) {
        AiCeoVoiceCallDialog(
            ceoService = ceoService,
            snapshotText = healthSnapshot.promptSummary,
            initialBriefingText = cachedTodayBriefing,
            preferNepali = preferNepali,
            onToggleLanguage = setLanguage,
            onSaveDailyBriefing = saveDailyBriefing,
            onAppCheckError = { msg -> appCheckBannerMsg = msg },
            onDismiss = { showVoiceCall = false }
        )
    }

    if (showCreateRoomDialog) {
        AiCreateCustomRoomDialog(
            ceoService = ceoService,
            snapshotText = healthSnapshot.promptSummary,
            onCreateRoom = { params -> onCreateCustomRoom(params) },
            onAppCheckError = { msg -> appCheckBannerMsg = msg },
            onDismiss = { showCreateRoomDialog = false }
        )
    }

    salaryEditEmployee?.let { emp ->
        var salaryInput by remember(emp.id) { mutableStateOf(emp.monthlySalary.toString()) }
        var localErr by remember(emp.id) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { salaryEditEmployee = null },
            containerColor = SlateCard,
            title = { Text("Edit Salary • ${emp.name}", color = SolarGold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = salaryInput,
                        onValueChange = { if (it.length <= 7 && it.all(Char::isDigit)) salaryInput = it },
                        label = { Text("Monthly Salary (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    localErr?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = CrimsonFire) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val value = salaryInput.toLongOrNull()
                        if (value == null || value !in 0L..1_000_000L) {
                            localErr = "Enter salary between ₹0 and ₹10,00,000."
                        } else {
                            onUpdateAiEmployeeSalary(emp, value)
                            salaryEditEmployee = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { salaryEditEmployee = null }) { Text("Cancel") }
            }
        )
    }

    if (showHireDialog) {
        var goalInput by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var roleTitle by remember { mutableStateOf("") }
        var specialty by remember { mutableStateOf(AiEmployeeSpecialty.GROWTH) }
        var instructions by remember { mutableStateOf("") }
        var salaryText by remember { mutableStateOf("4000") }
        var designing by remember { mutableStateOf(false) }
        var localError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!designing) showHireDialog = false },
            containerColor = SlateCard,
            title = { Text("Hire AI Employee", color = TacticalCyan, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { if (it.length <= 200) goalInput = it },
                        label = { Text("Let AI CEO design for a goal") },
                        placeholder = { Text("e.g. Stop fake claims & grow CS rooms") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            if (goalInput.trim().length < 4 || designing) return@OutlinedButton
                            designing = true
                            localError = null
                            scope.launch {
                                try {
                                    val draft = ceoService.designEmployee(goalInput.trim(), healthSnapshot.promptSummary)
                                    name = draft.name
                                    roleTitle = draft.roleTitle
                                    specialty = draft.specialty
                                    instructions = draft.instructions
                                } catch (e: TimeoutCancellationException) {
                                    localError = "Design timed out. Please retry or fill manually."
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    val msg = e.localizedMessage ?: "Failed to auto-design employee."
                                    localError = msg
                                    if (AiCeoService.isAppCheckError(e)) {
                                        appCheckBannerMsg = msg
                                    }
                                } finally {
                                    designing = false
                                }
                            }
                        },
                        enabled = goalInput.trim().length >= 4 && !designing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (designing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Designing with Gemini...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Auto-Design Employee")
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 60) name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ai_employee_name_input")
                    )
                    OutlinedTextField(
                        value = roleTitle,
                        onValueChange = { if (it.length <= 80) roleTitle = it },
                        label = { Text("Role Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = salaryText,
                        onValueChange = { if (it.length <= 7 && it.all(Char::isDigit)) salaryText = it },
                        label = { Text("Monthly Salary (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ai_employee_salary_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AiEmployeeSpecialty.entries) { sp ->
                            FilterChip(
                                selected = specialty == sp,
                                onClick = { specialty = sp },
                                label = { Text(sp.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { if (it.length <= 1500) instructions = it },
                        label = { Text("Mission Instructions") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    localError?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = CrimsonFire) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val salary = salaryText.toLongOrNull() ?: 0L
                        when {
                            name.trim().length < 2 -> localError = "Enter a name (min 2 chars)."
                            roleTitle.trim().length < 2 -> localError = "Enter a role title (min 2 chars)."
                            instructions.trim().length < 5 -> localError = "Enter instructions (min 5 chars)."
                            salary !in 0L..1_000_000L -> localError = "Enter salary between ₹0 and ₹10,00,000."
                            else -> {
                                onCreateAiEmployee(name.trim(), roleTitle.trim(), specialty, instructions.trim(), salary)
                                showHireDialog = false
                            }
                        }
                    },
                    enabled = !designing,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                    modifier = Modifier.testTag("confirm_hire_ai_employee_button")
                ) {
                    Text("Hire", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHireDialog = false }, enabled = !designing) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PayrollTabContent(
    aiCeoPayroll: AiCeoPayroll,
    aiEmployees: List<AiEmployee>,
    monthKey: String,
    allTimeProfit: Long,
    todayProfit: Long,
    yesterdayProfit: Long,
    monthlyPayrollBudget: Long,
    totalPayrollPaid: Long,
    netProfitAfterPayroll: Long,
    isBusy: Boolean,
    onSaveSettings: (AiCeoPayroll, String) -> Unit,
    onPayCeo: () -> Unit,
    onPayEmployee: (AiEmployee) -> Unit,
    onEditEmployeeSalary: (AiEmployee) -> Unit,
    onPayAll: () -> Unit
) {
    var ceoSalaryInput by remember(aiCeoPayroll.ceoMonthlySalary) { mutableStateOf(aiCeoPayroll.ceoMonthlySalary.toString()) }
    var dailyEnabled by remember(aiCeoPayroll.dailyBriefingEnabled) { mutableStateOf(aiCeoPayroll.dailyBriefingEnabled) }
    val ceoPaidThisMonth = aiCeoPayroll.isCeoPaidForMonth(monthKey)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AccountBalanceWallet, null, tint = SolarAmber)
                        Text("PROFIT, LOSS & AI PAYROLL ($monthKey)", style = MaterialTheme.typography.titleSmall, color = SolarGold, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Today / Yesterday P&L", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(
                            "₹$todayProfit / ₹$yesterdayProfit",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (todayProfit >= 0) EmeraldWin else CrimsonFire,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("All-Time Gross Profit", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("₹$allTimeProfit", style = MaterialTheme.typography.bodySmall, color = if (allTimeProfit >= 0) EmeraldWin else CrimsonFire, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Monthly Payroll Budget", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("₹$monthlyPayrollBudget / mo", style = MaterialTheme.typography.bodySmall, color = SolarAmber, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total AI Salaries Paid", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("₹$totalPayrollPaid", style = MaterialTheme.typography.bodySmall, color = TacticalCyan, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net Profit After Payroll", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            "₹$netProfitAfterPayroll",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (netProfitAfterPayroll >= 0) EmeraldWin else CrimsonFire,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onPayAll,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_pay_all_payroll_button")
                    ) {
                        Icon(Icons.Default.Payments, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pay All Due Active Salaries ($monthKey)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // CEO Salary Card
        item {
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderSteel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("AI CEO Salary", style = MaterialTheme.typography.titleSmall, color = SolarGold, fontWeight = FontWeight.Bold)
                            Text("Total Paid: ₹${aiCeoPayroll.totalCeoPaid}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        StatusBadge(if (ceoPaidThisMonth) "PAID" else "DUE", if (ceoPaidThisMonth) EmeraldWin else WarningYellow)
                    }
                    OutlinedTextField(
                        value = ceoSalaryInput,
                        onValueChange = { if (it.length <= 7 && it.all(Char::isDigit)) ceoSalaryInput = it },
                        label = { Text("CEO Monthly Salary (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ai_ceo_salary_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Nepali Briefing", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Switch(checked = dailyEnabled, onCheckedChange = { dailyEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val salary = ceoSalaryInput.toLongOrNull() ?: 0L
                                onSaveSettings(
                                    aiCeoPayroll.copy(
                                        ceoMonthlySalary = salary.coerceIn(0L, 5_000_000L),
                                        dailyBriefingEnabled = dailyEnabled
                                    ),
                                    "AI CEO salary & daily briefing saved!"
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Settings")
                        }
                        Button(
                            onClick = onPayCeo,
                            enabled = !isBusy && !ceoPaidThisMonth && aiCeoPayroll.ceoMonthlySalary > 0L,
                            colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                            modifier = Modifier.weight(1f).testTag("ai_pay_ceo_salary_button")
                        ) {
                            Text(if (ceoPaidThisMonth) "Paid ✓" else "Pay CEO", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text("AI EMPLOYEE SALARIES (${aiEmployees.size})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }

        if (aiEmployees.isEmpty()) {
            item {
                Text("Hire AI Employees in the AI Team tab to manage their monthly salaries.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        } else {
            items(aiEmployees, key = { "pay_${it.id}" }) { emp ->
                val paid = emp.isPaidForMonth(monthKey)
                Surface(
                    color = SlateCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${emp.name} ${if (!emp.isActive) "(Paused)" else ""}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("₹${emp.monthlySalary}/mo • Total Paid ₹${emp.totalPaid}", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                        }
                        IconButton(onClick = { onEditEmployeeSalary(emp) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit salary", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                        TextButton(
                            onClick = { onPayEmployee(emp) },
                            enabled = !isBusy && !paid && emp.monthlySalary > 0L
                        ) {
                            Text(if (paid) "Paid ✓" else "Pay", color = if (paid) EmeraldWin else SolarAmber, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
