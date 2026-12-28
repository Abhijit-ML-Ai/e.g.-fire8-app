package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DefaultPolicies
import com.example.data.model.UserProfile
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class SignedAgreementResult(
    val version: String,
    val signatureType: String,
    val signatureName: String,
    val signatureData: String
)

/**
 * Glowing amber divider + glowing cyan diamond checkbox bar matching the requested login agreement look.
 */
@Composable
fun AgreementCheckboxBar(
    checked: Boolean,
    onToggleCheck: () -> Unit,
    onOpenAgreement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DiamondGlowCheckbox(
                checked = checked,
                onClick = onToggleCheck,
                modifier = Modifier.testTag("agreement_checkbox")
            )
            val linkText = buildAnnotatedString {
                withStyle(SpanStyle(color = TextSecondary)) {
                    append("I have read and agree to ")
                }
                withStyle(
                    SpanStyle(
                        color = TacticalCyan,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline
                    )
                ) {
                    append("the Terms and Privacy Policy of Fire8.")
                }
            }
            Text(
                text = linkText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenAgreement)
                    .testTag("open_agreement_link")
            )
        }
    }
}

@Composable
private fun DiamondGlowCheckbox(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial cyan glow behind the diamond
        Canvas(modifier = Modifier.size(38.dp)) {
            val glowColor = if (checked) TacticalCyan else TacticalCyan.copy(alpha = 0.45f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = if (checked) 0.42f else 0.18f), Color.Transparent)
                ),
                radius = size.minDimension / 2f
            )
        }
        // Outer diamond frame
        Surface(
            color = if (checked) TacticalCyan.copy(alpha = 0.22f) else CarbonSurface.copy(alpha = 0.85f),
            border = BorderStroke(
                width = 1.6.dp,
                color = if (checked) TacticalCyan else TacticalCyan.copy(alpha = 0.7f)
            ),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .size(22.dp)
                .rotate(45f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(-45f)
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Terms accepted",
                        tint = TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AgreementAndSignatureDialog(
    initialSignatureType: String = "DRAWN",
    initialSignatureName: String = "",
    onSigned: (SignedAgreementResult) -> Unit,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()
    var hasReachedBottom by remember { mutableStateOf(false) }

    val isAtBottom by remember {
        derivedStateOf {
            scrollState.maxValue == 0 || scrollState.value >= (scrollState.maxValue - 48)
        }
    }
    LaunchedEffect(isAtBottom) {
        if (isAtBottom) hasReachedBottom = true
    }

    var signatureMode by remember {
        mutableStateOf(if (initialSignatureType == "TYPED") "TYPED" else "DRAWN")
    }
    var typedName by remember { mutableStateOf(initialSignatureName) }
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    val hasValidSignature = if (signatureMode == "DRAWN") {
        strokes.any { it.size >= 2 }
    } else {
        typedName.trim().length >= 2
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianBg,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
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
                        Icon(Icons.Default.Gavel, null, tint = SolarAmber, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = "Fire8 User Agreement",
                                style = MaterialTheme.typography.titleLarge,
                                color = SolarGold
                            )
                            Text(
                                text = "Read all rules & add your signature to login (v${UserProfile.CURRENT_AGREEMENT_VERSION})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Surface(
                        color = if (hasReachedBottom) EmeraldWin.copy(alpha = 0.16f) else SolarAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasReachedBottom) EmeraldWin.copy(alpha = 0.6f) else SolarAmber.copy(alpha = 0.6f)
                        )
                    ) {
                        Text(
                            text = if (hasReachedBottom) "READ ✓" else "SCROLL",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasReachedBottom) EmeraldWin else SolarAmber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Glowing divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(SolarAmber)
                )

                // Scrollable agreement + signature section
                Column(
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .fillMaxWidth()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AgreementSection("1. Fair Play & Anti-Hack Policy", DefaultPolicies.FAIR_PLAY)
                    AgreementSection("2. Custom Room & Match Rules", DefaultPolicies.ROOM_RULES)
                    AgreementSection("3. Prize & Commission Policy", DefaultPolicies.COMMISSION)
                    AgreementSection("4. eSewa Deposit & Withdrawal Policy", DefaultPolicies.WALLET)
                    AgreementSection("5. Refund & Cancellation Policy", DefaultPolicies.REFUND)
                    AgreementSection("6. Privacy, Referral & Dispute Terms", DefaultPolicies.PRIVACY)

                    Spacer(Modifier.height(4.dp))

                    // Signature Block
                    Surface(
                        color = SlateCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasReachedBottom) TacticalCyan.copy(alpha = 0.65f) else BorderSteel
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Player Signature (Required)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TacticalCyan
                                )
                                if (hasValidSignature) {
                                    Text(
                                        text = "Ready ✓",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldWin,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = signatureMode == "DRAWN",
                                    onClick = { signatureMode = "DRAWN" },
                                    leadingIcon = { Icon(Icons.Default.Draw, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Draw Signature") },
                                    modifier = Modifier.testTag("signature_mode_draw")
                                )
                                FilterChip(
                                    selected = signatureMode == "TYPED",
                                    onClick = { signatureMode = "TYPED" },
                                    leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Type Name") },
                                    modifier = Modifier.testTag("signature_mode_type")
                                )
                            }

                            if (signatureMode == "DRAWN") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(128.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CarbonSurface)
                                        .onSizeChanged { canvasSize = it }
                                        .pointerInput(Unit) {
                                            detectDragGestures(
                                                onDragStart = { start ->
                                                    activeStroke = listOf(start)
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    activeStroke = activeStroke + change.position
                                                },
                                                onDragEnd = {
                                                    if (activeStroke.size >= 2) {
                                                        strokes.add(activeStroke)
                                                    }
                                                    activeStroke = emptyList()
                                                },
                                                onDragCancel = {
                                                    activeStroke = emptyList()
                                                }
                                            )
                                        }
                                        .testTag("signature_canvas")
                                ) {
                                    if (strokes.isEmpty() && activeStroke.isEmpty()) {
                                        Text(
                                            text = "Sign here with your finger...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    }
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        // Baseline guide
                                        val baselineY = size.height * 0.78f
                                        drawLine(
                                            color = BorderSteel,
                                            start = Offset(24f, baselineY),
                                            end = Offset(size.width - 24f, baselineY),
                                            strokeWidth = 2f
                                        )
                                        val allPaths = strokes.toList() + listOf(activeStroke)
                                        allPaths.forEach { pts ->
                                            if (pts.size >= 2) {
                                                val p = Path().apply {
                                                    moveTo(pts.first().x, pts.first().y)
                                                    for (i in 1 until pts.size) {
                                                        lineTo(pts[i].x, pts[i].y)
                                                    }
                                                }
                                                drawPath(
                                                    path = p,
                                                    color = TacticalCyan,
                                                    style = Stroke(
                                                        width = 5f,
                                                        cap = StrokeCap.Round,
                                                        join = StrokeJoin.Round
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Draw your initials or signature above",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            strokes.clear()
                                            activeStroke = emptyList()
                                        },
                                        modifier = Modifier.testTag("clear_signature_button")
                                    ) {
                                        Icon(Icons.Default.Clear, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Clear")
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = typedName,
                                    onValueChange = { if (it.length <= 60) typedName = it },
                                    label = { Text("Type Your Full Name / Signature") },
                                    placeholder = { Text("e.g. Abhijit Sharma") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("typed_signature_input")
                                )
                                if (typedName.trim().length >= 2) {
                                    Surface(
                                        color = CarbonSurface,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = typedName.trim(),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontStyle = FontStyle.Italic,
                                                color = TacticalCyan
                                            )
                                            Text(
                                                text = "Electronic Signature Preview",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!hasReachedBottom) {
                    Text(
                        text = "Please scroll to the bottom after reading all agreement rules to enable Agree & Sign.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarAmber
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.4f)
                    ) {
                        Text("Close", color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            val sigData = if (signatureMode == "DRAWN") {
                                serializeStrokes(strokes, canvasSize)
                            } else {
                                "TYPED:${typedName.trim().take(60)}"
                            }
                            val sigLabel = if (signatureMode == "DRAWN") {
                                "Hand-Drawn Signature"
                            } else {
                                typedName.trim().take(60)
                            }
                            onSigned(
                                SignedAgreementResult(
                                    version = UserProfile.CURRENT_AGREEMENT_VERSION,
                                    signatureType = signatureMode,
                                    signatureName = sigLabel,
                                    signatureData = sigData
                                )
                            )
                        },
                        enabled = hasReachedBottom && hasValidSignature,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalCyan,
                            contentColor = ObsidianBg,
                            disabledContainerColor = BorderSteel,
                            disabledContentColor = TextMuted
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.6f)
                            .height(48.dp)
                            .testTag("agree_and_sign_button")
                    ) {
                        Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Agree & Sign", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AgreementSection(title: String, body: String) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSteel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = SolarAmber)
            Text(body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

internal fun serializeStrokes(strokes: List<List<Offset>>, size: IntSize): String {
    val w = size.width.coerceAtLeast(1).toFloat()
    val h = size.height.coerceAtLeast(1).toFloat()
    val raw = strokes.joinToString("|") { stroke ->
        val step = (stroke.size / 24).coerceAtLeast(1)
        stroke.filterIndexed { idx, _ -> idx % step == 0 || idx == stroke.lastIndex }
            .joinToString(";") { pt ->
                val nx = ((pt.x / w) * 1000f).toInt().coerceIn(0, 1000)
                val ny = ((pt.y / h) * 1000f).toInt().coerceIn(0, 1000)
                "$nx,$ny"
            }
    }
    return "DRAWN:$raw".take(12000)
}
