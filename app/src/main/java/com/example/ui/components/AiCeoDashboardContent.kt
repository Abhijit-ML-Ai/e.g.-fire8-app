package com.example.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiCeoService
import com.example.ai.ExecutiveAuditReport
import com.example.ai.Fire8HealthScanner
import com.example.ai.HealthJumpTarget
import com.example.ai.HealthSeverity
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
    val instructions: String
)

private val STARTER_EMPLOYEES = listOf(
    EmployeeTemplate(
        name = "Growth Pulse AI",
        roleTitle = "Player Acquisition Lead",
        specialty = AiEmployeeSpecialty.GROWTH,
        instructions = "Find the fastest ways to grow daily active Free Fire players using referrals, entry fee pricing, and peak-time Full Map rooms."
    ),
    EmployeeTemplate(
        name = "Bug Hunter AI",
        roleTitle = "QA & Operations Fixer",
        specialty = AiEmployeeSpecialty.BUG_FIX,
        instructions = "Spot stuck rooms, wallet limit mistakes, overdue approvals, and user-reported bugs. Return exact step-by-step fixes."
    ),
    EmployeeTemplate(
        name = "Proof Auditor AI",
        roleTitle = "Anti-Fraud Reviewer",
        specialty = AiEmployeeSpecialty.PROOF_AUDIT,
        instructions = "Summarize proof conflicts, fake claim trends, and recommend fair strike/ban thresholds to protect honest winners."
    ),
    EmployeeTemplate(
        name = "Support Concierge AI",
        roleTitle = "Issue Resolution Specialist",
        specialty = AiEmployeeSpecialty.SUPPORT,
        instructions = "Triage open custom issues, wallet delays, and deletion requests, and draft short empathetic responses Admin can paste."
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
    isBusy: Boolean,
    onJumpToTarget: (HealthJumpTarget) -> Unit,
    onApplyConfigSuggestion: (AppConfig) -> Unit,
    onCreateAiEmployee: (String, String, AiEmployeeSpecialty, String) -> Unit,
    onSaveAiEmployeeReport: (AiEmployee, String) -> Unit,
    onToggleAiEmployeeStatus: (AiEmployee, Boolean) -> Unit,
    onDeleteAiEmployee: (AiEmployee) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val ceoService = remember { AiCeoService() }
    val healthSnapshot = remember(appConfig, allUsers, tournaments, allTransactions, allDisputes) {
        Fire8HealthScanner.scan(appConfig, allUsers, tournaments, allTransactions, allDisputes)
    }

    var subTab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Chat, 2=AI Team
    var auditReport by remember { mutableStateOf<ExecutiveAuditReport?>(null) }
    var auditLoading by remember { mutableStateOf(false) }
    var auditError by remember { mutableStateOf<String?>(null) }

    val chatHistory = remember { mutableStateListOf<CeoChatMsg>() }
    val modelHistory = remember { mutableListOf<Content>() }
    var chatInput by remember { mutableStateOf("") }
    var chatStreaming by remember { mutableStateOf(false) }
    var chatError by remember { mutableStateOf<String?>(null) }

    var runningEmployeeId by remember { mutableStateOf<String?>(null) }
    var streamingEmployeeText by remember { mutableStateOf("") }
    var employeeError by remember { mutableStateOf<String?>(null) }
    var showHireDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("Overview") },
                modifier = Modifier.testTag("ai_ceo_overview_chip")
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("Ask CEO") },
                modifier = Modifier.testTag("ai_ceo_chat_chip")
            )
            FilterChip(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                label = { Text("AI Team (${aiEmployees.size})") },
                modifier = Modifier.testTag("ai_ceo_team_chip")
            )
        }

        when (subTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                                            auditReport?.growthStage ?: "Live Health Monitor",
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

                            Button(
                                onClick = {
                                    if (auditLoading) return@Button
                                    auditLoading = true
                                    auditError = null
                                    scope.launch {
                                        try {
                                            auditReport = ceoService.runExecutiveAudit(healthSnapshot.promptSummary)
                                            onShowMessage("AI CEO audit complete!")
                                        } catch (e: TimeoutCancellationException) {
                                            auditError = "AI CEO timed out. Please retry."
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            auditError = e.localizedMessage ?: "AI CEO analysis failed."
                                        } finally {
                                            auditLoading = false
                                        }
                                    }
                                },
                                enabled = !auditLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ai_ceo_run_audit_button")
                            ) {
                                if (auditLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianBg, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Analyzing Live Fire8 Data...", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Run AI CEO Audit & Growth Plan", fontWeight = FontWeight.Bold)
                                }
                            }

                            auditError?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = CrimsonFire)
                            }
                        }
                    }
                }

                auditReport?.let { report ->
                    item {
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(report.headline, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                if (report.bugsAndRisks.isNotEmpty()) {
                                    Text("BUGS & RISKS TO FIX", style = MaterialTheme.typography.labelSmall, color = CrimsonFire)
                                    report.bugsAndRisks.forEach { itemText ->
                                        Text("• $itemText", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                if (report.growthPlaybook.isNotEmpty()) {
                                    Text("GROWTH PLAYBOOK", style = MaterialTheme.typography.labelSmall, color = EmeraldWin)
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "How to double active players?",
                        "What bugs or risks need fixing first?",
                        "Best entry fee & prize ratio?"
                    ).forEach { quick ->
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
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (chatHistory.isEmpty()) {
                        item {
                            EmptyArenaBox(
                                icon = { Icon(Icons.Default.Psychology, null, tint = SolarAmber, modifier = Modifier.size(34.dp)) },
                                title = "Talk to your AI CEO",
                                subtitle = "Ask about growth plans, pricing, disputes, bug fixes, or which AI employee to hire next."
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
                                    if (msg.isUser) "YOU (ADMIN)" else "AI CEO",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { if (it.length <= 500) chatInput = it },
                        placeholder = { Text("Ask AI CEO...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_ceo_chat_input")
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
                            chatHistory.add(CeoChatMsg(isUser = false, text = "Thinking..."))
                            scope.launch {
                                try {
                                    val finalReply = ceoService.streamChat(
                                        userMessage = prompt,
                                        history = modelHistory.toList(),
                                        snapshotText = healthSnapshot.promptSummary,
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
                                    chatHistory.removeAt(replyIdx)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    chatError = e.localizedMessage ?: "Failed to reach AI CEO."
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
                    Text("QUICK-HIRE STARTERS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(STARTER_EMPLOYEES, key = { it.name }) { tpl ->
                            val alreadyHired = aiEmployees.any { it.name.equals(tpl.name, ignoreCase = true) }
                            OutlinedButton(
                                onClick = {
                                    onCreateAiEmployee(tpl.name, tpl.roleTitle, tpl.specialty, tpl.instructions)
                                },
                                enabled = !isBusy && !alreadyHired,
                                border = BorderStroke(1.dp, BorderSteel)
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (alreadyHired) "${tpl.name} ✓" else tpl.name)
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
                            subtitle = "Add a quick starter above or let the AI CEO design a custom specialist for your team."
                        )
                    }
                } else {
                    items(aiEmployees, key = { it.id }) { emp ->
                        val isRunning = runningEmployeeId == emp.id
                        var showReport by remember(emp.id) { mutableStateOf(emp.lastReport.isNotBlank()) }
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
                                            streamingEmployeeText = "Working on mission..."
                                            employeeError = null
                                            showReport = true
                                            scope.launch {
                                                try {
                                                    val finalReport = ceoService.streamEmployeeMission(
                                                        employee = emp,
                                                        snapshotText = healthSnapshot.promptSummary,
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
                                                    employeeError = e.localizedMessage ?: "Mission failed."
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
        }
    }

    if (showHireDialog) {
        var goalInput by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var roleTitle by remember { mutableStateOf("") }
        var specialty by remember { mutableStateOf(AiEmployeeSpecialty.GROWTH) }
        var instructions by remember { mutableStateOf("") }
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
                                    localError = e.localizedMessage ?: "Failed to auto-design employee."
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
                        when {
                            name.trim().length < 2 -> localError = "Enter a name (min 2 chars)."
                            roleTitle.trim().length < 2 -> localError = "Enter a role title (min 2 chars)."
                            instructions.trim().length < 5 -> localError = "Enter instructions (min 5 chars)."
                            else -> {
                                onCreateAiEmployee(name.trim(), roleTitle.trim(), specialty, instructions.trim())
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
