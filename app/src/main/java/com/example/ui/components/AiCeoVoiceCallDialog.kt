package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ai.AiCeoService
import com.example.ai.AiCeoVoiceEngine
import com.example.ai.VoiceSupportMode
import com.example.util.AppCheckDiagnostics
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AiCeoVoiceCallDialog(
    ceoService: AiCeoService,
    snapshotText: String,
    initialBriefingText: String?,
    preferNepali: Boolean,
    onToggleLanguage: (Boolean) -> Unit,
    onSaveDailyBriefing: (String) -> Unit,
    onAppCheckError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var callSeconds by remember { mutableIntStateOf(0) }
    var isSpeaking by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var isThinking by remember { mutableStateOf(false) }
    var isSpeakerMuted by remember { mutableStateOf(false) }
    var voiceMode by remember { mutableStateOf(VoiceSupportMode.UNAVAILABLE) }

    var founderTranscript by remember { mutableStateOf("") }
    var ceoSubtitle by remember {
        mutableStateOf(
            if (preferNepali) "नमस्ते! आजको Fire8 रिपोर्ट तयार गर्दैछु..." else "Connecting to Fire8 AI CEO..."
        )
    }
    var callError by remember { mutableStateOf<String?>(null) }
    var isAppCheckBlocked by remember { mutableStateOf(false) }
    var verifyTokenDetail by remember { mutableStateOf<String?>(null) }
    var testingToken by remember { mutableStateOf(false) }
    var lastRequestText by remember { mutableStateOf("daily_briefing") }
    var lastRequestIsBriefing by remember { mutableStateOf(true) }
    val appCheckStatus = remember(context, isAppCheckBlocked, testingToken) { AppCheckDiagnostics.inspect(context) }
    var typedInput by remember { mutableStateOf("") }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val voiceHistory = remember { mutableListOf<Content>() }

    lateinit var voiceEngine: AiCeoVoiceEngine

    val sendToCeo: (String, Boolean) -> Unit = { spokenText, isBriefing ->
        val clean = spokenText.trim()
        if (clean.isNotEmpty() && !isThinking) {
            callError = null
            isAppCheckBlocked = false
            verifyTokenDetail = null
            lastRequestText = clean
            lastRequestIsBriefing = isBriefing
            isThinking = true
            founderTranscript = if (isBriefing) {
                if (preferNepali) "आजको दैनिक रिपोर्ट" else "Today's daily briefing"
            } else clean
            ceoSubtitle = if (preferNepali) "सोच्दैछु..." else "Thinking..."
            voiceEngine.stopListening()
            voiceEngine.stopSpeaking()
            voiceEngine.resetStreamingBuffer()

            scope.launch {
                try {
                    val reply = if (isBriefing) {
                        ceoService.streamDailyBriefing(
                            snapshotText = snapshotText,
                            preferNepali = preferNepali,
                            onPartial = { partial ->
                                ceoSubtitle = partial
                                voiceEngine.feedStreamingDelta(partial)
                            }
                        )
                    } else {
                        ceoService.streamVoiceTurn(
                            userMessage = clean,
                            history = voiceHistory.toList(),
                            snapshotText = snapshotText,
                            preferNepali = preferNepali,
                            onPartial = { partial ->
                                ceoSubtitle = partial
                                voiceEngine.feedStreamingDelta(partial)
                            }
                        )
                    }
                    if (reply.isNotBlank()) {
                        ceoSubtitle = reply
                        voiceEngine.flushStreamingRemainder(reply)
                        if (isBriefing) {
                            onSaveDailyBriefing(reply)
                        } else {
                            voiceHistory.add(content("user") { text(clean) })
                        }
                        voiceHistory.add(content("model") { text(reply) })
                    } else {
                        val emptyMsg = if (preferNepali) "AI CEO बाट खाली जवाफ आयो।" else "Empty response from AI CEO."
                        ceoSubtitle = emptyMsg
                        callError = emptyMsg
                    }
                } catch (e: TimeoutCancellationException) {
                    val timeoutMsg = if (preferNepali) "कल समय सकियो। फेरि प्रयास गर्नुहोस्।" else "Call timed out. Please retry."
                    ceoSubtitle = timeoutMsg
                    callError = timeoutMsg
                    Log.e("AiCeoVoiceCall", "Voice call timed out", e)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.localizedMessage ?: "Voice call failed."
                    Log.e("AiCeoVoiceCall", "Voice call failed", e)
                    if (AiCeoService.isAppCheckError(e)) {
                        isAppCheckBlocked = true
                        ceoSubtitle = if (preferNepali) {
                            "Firebase App Check ले यो फोनको टोकन रोकेको छ। तल देखाइएको पूरा UUID कपी गरी Firebase Console → App Check → Apps → Manage debug tokens → Value मा राख्नुहोस् (वा Release APK प्रयोग गर्नुहोस्)।"
                        } else {
                            "Firebase App Check blocked this phone's token. Match the full UUID below in Firebase Console → App Check → Apps → Manage debug tokens → Value (or install a Release APK)."
                        }
                        callError = AiCeoService.formatError(e)
                        onAppCheckError(msg)
                        // Fetch the exact underlying App Check token-exchange result for diagnostics
                        scope.launch {
                            val check = AppCheckDiagnostics.verifyTokenNow(context)
                            verifyTokenDetail = check.summary
                        }
                    } else {
                        ceoSubtitle = if (preferNepali) "जवाफ लिन सकिएन। फेरि प्रयास गर्नुहोस्।" else "Could not get a reply. Please try again."
                        callError = msg
                    }
                } finally {
                    isThinking = false
                }
            }
        }
    }

    voiceEngine = remember(context) {
        AiCeoVoiceEngine(
            context = context,
            onSpeakingChanged = { speaking -> isSpeaking = speaking },
            onPartialTranscript = { partial -> founderTranscript = partial },
            onFinalTranscript = { final -> sendToCeo(final, false) },
            onListeningChanged = { listening -> isListening = listening },
            onVoiceError = { err -> callError = err }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            callError = null
            voiceEngine.startListening(preferNepali)
        } else {
            callError = if (preferNepali) {
                "माइक अनुमति दिइएको छैन। तल टाइप गरेर कुरा गर्न सक्नुहुन्छ।"
            } else {
                "Microphone permission denied. You can type below instead."
            }
        }
    }

    DisposableEffect(Unit) {
        voiceEngine.initTts(preferNepali) { mode ->
            voiceMode = mode
            if (!initialBriefingText.isNullOrBlank()) {
                ceoSubtitle = initialBriefingText
                voiceEngine.speakAll(initialBriefingText)
            }
        }
        onDispose {
            voiceEngine.release()
        }
    }

    LaunchedEffect(preferNepali) {
        voiceMode = voiceEngine.setLanguage(preferNepali)
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            callSeconds += 1
        }
    }

    // Automatically deliver today's fresh briefing on connect if none cached yet.
    LaunchedEffect(Unit) {
        if (initialBriefingText.isNullOrBlank()) {
            sendToCeo("daily_briefing", true)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isSpeaking || isListening) 1.18f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val mins = callSeconds / 60
    val secs = callSeconds % 60
    val timerText = String.format("%02d:%02d", mins, secs)
    val ringColor = when {
        isListening -> EmeraldWin
        isSpeaking -> SolarAmber
        isThinking -> TacticalCyan
        else -> BorderSteel
    }
    val statusText = when {
        isThinking -> if (preferNepali) "AI CEO सोच्दैछन्..." else "AI CEO is thinking..."
        isSpeaking -> if (preferNepali) "AI CEO बोल्दैछन्..." else "AI CEO is speaking..."
        isListening -> if (preferNepali) "तपाईंको आवाज सुन्दै..." else "Listening..."
        else -> if (preferNepali) "लाइनमा जोडिएको • माइक थिचेर बोल्नुहोस्" else "Connected • Tap mic to speak"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ObsidianBg, CarbonSurface, ObsidianBg)
                    )
                )
                .safeDrawingPadding()
                .testTag("ai_ceo_voice_call_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldWin,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = preferNepali,
                                onClick = { onToggleLanguage(true) },
                                label = { Text("नेपाली") }
                            )
                            FilterChip(
                                selected = !preferNepali,
                                onClick = { onToggleLanguage(false) },
                                label = { Text("EN") }
                            )
                        }
                    }

                    Text(
                        text = "FIRE8 AI CEO",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SolarGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = ringColor
                    )

                    if (preferNepali && (voiceMode == VoiceSupportMode.ENGLISH_FALLBACK || voiceMode == VoiceSupportMode.UNAVAILABLE)) {
                        TextButton(onClick = { voiceEngine.openTtsInstallSettings() }) {
                            Text(
                                "Nepali voice pack missing — tap to install (live subtitles active)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalCyan,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (preferNepali && voiceMode == VoiceSupportMode.HINDI_DEVANAGARI_FALLBACK) {
                        Text(
                            "Devanagari voice active • Live Nepali call",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                // Glowing Avatar + Live Transcript
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f).padding(vertical = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(136.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(124.dp)
                                .scale(pulseScale)
                                .background(ringColor.copy(alpha = 0.18f), CircleShape)
                        )
                        Surface(
                            color = SlateCard,
                            shape = CircleShape,
                            border = BorderStroke(2.dp, ringColor),
                            modifier = Modifier.size(96.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isThinking) {
                                    CircularProgressIndicator(
                                        color = TacticalCyan,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(36.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Psychology,
                                        contentDescription = "AI CEO",
                                        tint = SolarAmber,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Animated equalizer bars while speaking/listening
                    if (isSpeaking || isListening) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(12.dp, 24.dp, 16.dp, 28.dp, 14.dp, 22.dp, 12.dp).forEachIndexed { idx, baseH ->
                                val barScale = if (idx % 2 == 0) pulseScale else (2.15f - pulseScale).coerceAtLeast(0.6f)
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .height(baseH * barScale)
                                        .background(ringColor, RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }

                    if (founderTranscript.isNotBlank()) {
                        Surface(
                            color = EmeraldWin.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "तपाईं: $founderTranscript",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldWin,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Surface(
                        color = SlateCard,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderSteel),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (preferNepali) "AI CEO को भनाइ" else "AI CEO TRANSCRIPT",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalCyan
                            )
                            Text(
                                text = ceoSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            callError?.let { err ->
                                Spacer(Modifier.height(4.dp))
                                Text(err, style = MaterialTheme.typography.bodySmall, color = CrimsonFire)
                            }
                            if (isAppCheckBlocked) {
                                Surface(
                                    color = WarningYellow.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, WarningYellow.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        appCheckStatus.firebaseProjectId?.let { pid ->
                                            Text(
                                                text = "Project: $pid",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        appCheckStatus.firebaseAppId?.let { aid ->
                                            Text(
                                                text = "App ID: $aid",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        verifyTokenDetail?.let { detail ->
                                            Text(
                                                text = "Token check: $detail",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SolarAmber
                                            )
                                        }
                                        if (appCheckStatus.isDebugBuild && !appCheckStatus.localDebugToken.isNullOrBlank()) {
                                            Text(
                                                text = "Exact Phone Debug UUID (paste into Value, NOT Name):",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarningYellow,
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
                                            OutlinedButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(appCheckStatus.localDebugToken.trim()))
                                                    Toast.makeText(
                                                        context,
                                                        "Full UUID copied! Paste in Value field under App Check → Apps → Manage debug tokens.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                },
                                                border = BorderStroke(1.dp, WarningYellow.copy(alpha = 0.7f)),
                                                modifier = Modifier.fillMaxWidth().testTag("voice_call_copy_uuid_button")
                                            ) {
                                                Icon(Icons.Default.ContentCopy, null, tint = WarningYellow, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Copy Debug Token UUID", color = WarningYellow)
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            appCheckStatus.consoleAppsUrl?.let { url ->
                                                OutlinedButton(
                                                    onClick = {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                        }.onFailure {
                                                            clipboard.setText(AnnotatedString(url))
                                                            Toast.makeText(context, "Link copied: $url", Toast.LENGTH_LONG).show()
                                                        }
                                                    },
                                                    border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                                                    modifier = Modifier.weight(1f).testTag("voice_call_open_console_button")
                                                ) {
                                                    Icon(Icons.Default.OpenInNew, null, tint = TacticalCyan, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Console", color = TacticalCyan)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    if (!testingToken && !isThinking) {
                                                        testingToken = true
                                                        verifyTokenDetail = "Checking token with Firebase..."
                                                        scope.launch {
                                                            try {
                                                                val res = AppCheckDiagnostics.verifyTokenNow(context)
                                                                verifyTokenDetail = res.summary
                                                                if (res.isOk) {
                                                                    isAppCheckBlocked = false
                                                                    sendToCeo(lastRequestText, lastRequestIsBriefing)
                                                                }
                                                            } finally {
                                                                testingToken = false
                                                            }
                                                        }
                                                    }
                                                },
                                                enabled = !testingToken && !isThinking,
                                                border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
                                                modifier = Modifier.weight(1f).testTag("voice_call_retry_token_button")
                                            ) {
                                                if (testingToken) {
                                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = EmeraldWin)
                                                } else {
                                                    Icon(Icons.Default.Refresh, null, tint = EmeraldWin, modifier = Modifier.size(15.dp))
                                                }
                                                Spacer(Modifier.width(4.dp))
                                                Text("Retry & Test", color = EmeraldWin)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Controls + Type fallback
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = typedInput,
                            onValueChange = { if (it.length <= 400) typedInput = it },
                            placeholder = {
                                Text(
                                    if (preferNepali) "वा यहाँ नेपालीमा लेख्नुहोस्..." else "Or type to CEO...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("voice_call_text_input")
                        )
                        IconButton(
                            onClick = {
                                val text = typedInput.trim()
                                if (text.isNotEmpty() && !isThinking) {
                                    typedInput = ""
                                    sendToCeo(text, false)
                                }
                            },
                            enabled = typedInput.isNotBlank() && !isThinking,
                            modifier = Modifier.testTag("voice_call_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = SolarAmber)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Daily Report button
                        Surface(
                            color = CarbonSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f))
                        ) {
                            IconButton(
                                onClick = { sendToCeo("daily_briefing", true) },
                                enabled = !isThinking,
                                modifier = Modifier.size(56.dp).testTag("voice_call_daily_briefing_button")
                            ) {
                                Icon(Icons.Default.Summarize, contentDescription = "Daily Profit/Loss Briefing", tint = TacticalCyan)
                            }
                        }

                        // Speaker toggle
                        Surface(
                            color = CarbonSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (isSpeakerMuted) CrimsonFire.copy(alpha = 0.6f) else BorderSteel)
                        ) {
                            IconButton(
                                onClick = {
                                    isSpeakerMuted = !isSpeakerMuted
                                    voiceEngine.setSpeakerMuted(isSpeakerMuted)
                                },
                                modifier = Modifier.size(56.dp).testTag("voice_call_speaker_button")
                            ) {
                                Icon(
                                    if (isSpeakerMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Toggle speaker",
                                    tint = if (isSpeakerMuted) CrimsonFire else TextPrimary
                                )
                            }
                        }

                        // Talk / Mic button
                        Surface(
                            color = if (isListening) EmeraldWin else SolarAmber,
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = {
                                    if (isListening) {
                                        voiceEngine.stopListening()
                                    } else {
                                        if (hasMicPermission) {
                                            callError = null
                                            voiceEngine.startListening(preferNepali)
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                modifier = Modifier.size(64.dp).testTag("voice_call_mic_button")
                            ) {
                                Icon(
                                    if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = if (isListening) "Stop listening" else "Speak to AI CEO",
                                    tint = ObsidianBg,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        // End Call button
                        Surface(
                            color = CrimsonFire,
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = {
                                    voiceEngine.release()
                                    onDismiss()
                                },
                                modifier = Modifier.size(60.dp).testTag("voice_call_end_button")
                            ) {
                                Icon(Icons.Default.CallEnd, contentDescription = "End voice call", tint = TextPrimary, modifier = Modifier.size(28.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text(if (preferNepali) "रिपोर्ट" else "Briefing", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(if (isSpeakerMuted) "Muted" else "Speaker", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(if (isListening) "Listening" else "Speak", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(if (preferNepali) "काट्नुहोस्" else "End", style = MaterialTheme.typography.labelSmall, color = CrimsonFire)
                    }
                }
            }
        }
    }
}
