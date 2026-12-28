package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DefaultPolicies
import com.example.data.model.UserProfile
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val LightSheetInk = Color(0xFF12161F)
private val LightSheetMuted = Color(0xFF4B5563)
private val LightSheetBorder = Color(0xFFD6DCE5)
private val LightSheetWell = Color(0xFFF6F8FB)
private val GoogleActionBlue = Color(0xFF1A73E8)

@Composable
internal fun StepTopHeader(
    stepLabel: String,
    darkContent: Boolean = false,
    onBack: () -> Unit
) {
    val iconColor = if (darkContent) LightSheetInk else TextPrimary
    val labelColor = if (darkContent) LightSheetMuted else TextPrimary
    Box(modifier = Modifier.fillMaxWidth()) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .testTag("auth_step_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = iconColor
            )
        }
        Text(
            text = stepLabel,
            style = MaterialTheme.typography.titleSmall,
            color = labelColor,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
internal fun TermsAgreementStep(
    onAgree: () -> Unit,
    onCancel: () -> Unit
) {
    val scrollState = rememberScrollState()
    var hasReachedBottom by remember { mutableStateOf(false) }
    var isAgeConfirmed by remember { mutableStateOf(false) }
    val isAtBottom by remember {
        derivedStateOf {
            scrollState.maxValue == 0 || scrollState.value >= (scrollState.maxValue - 48)
        }
    }
    LaunchedEffect(isAtBottom) {
        if (isAtBottom) hasReachedBottom = true
    }

    // Crisp light agreement card matching video Step 2 (00:11)
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 2.dp,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_step_terms")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StepTopHeader(stepLabel = "STEP 2", darkContent = true, onBack = onCancel)

            Surface(
                color = SolarGold.copy(alpha = 0.20f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = "Terms and Privacy Policy",
                        tint = Color(0xFFD9900B),
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Terms and Privacy Policy",
                    style = MaterialTheme.typography.headlineSmall,
                    color = LightSheetInk,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "By continuing, you agree to our Terms, Fair Play rules & Privacy Policy (v${UserProfile.CURRENT_AGREEMENT_VERSION}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = LightSheetMuted,
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                color = LightSheetWell,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, LightSheetBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LightPolicyBlock("1. Fair Play & Anti-Hack Policy", DefaultPolicies.FAIR_PLAY)
                    LightPolicyBlock("2. Custom Room & Match Rules", DefaultPolicies.ROOM_RULES)
                    LightPolicyBlock("3. Prize & Commission Policy", DefaultPolicies.COMMISSION)
                    LightPolicyBlock("4. eSewa Deposit & Withdrawal Policy", DefaultPolicies.WALLET)
                    LightPolicyBlock("5. Refund & Cancellation Policy", DefaultPolicies.REFUND)
                    LightPolicyBlock("6. Privacy, Referral & Dispute Terms", DefaultPolicies.PRIVACY)
                    LightPolicyBlock("7. Legal, Age (18+) & Data Rights", DefaultPolicies.LEGAL_DISCLOSURES)
                }
            }

            Surface(
                onClick = { isAgeConfirmed = !isAgeConfirmed },
                color = LightSheetWell,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (isAgeConfirmed) Color(0xFFD9900B) else LightSheetBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("terms_age_18_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isAgeConfirmed,
                        onCheckedChange = { isAgeConfirmed = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Color(0xFFD9900B),
                            uncheckedColor = LightSheetMuted,
                            checkmarkColor = Color.White
                        ),
                        modifier = Modifier.testTag("terms_age_18_checkbox")
                    )
                    Text(
                        text = "I confirm I am 18 years or older.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LightSheetInk,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!hasReachedBottom) {
                Text(
                    text = "Scroll down to review all rules and confirm 18+ to enable I Agree.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB46B00),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            } else if (!isAgeConfirmed) {
                Text(
                    text = "Confirm that you are 18+ above to enable I Agree.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB46B00),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = onAgree,
                enabled = hasReachedBottom && isAgeConfirmed,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SolarGold,
                    contentColor = LightSheetInk,
                    disabledContainerColor = LightSheetBorder,
                    disabledContentColor = LightSheetMuted
                ),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("terms_agree_button")
            ) {
                Text(
                    text = "I Agree",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("terms_cancel_button")
            ) {
                Text(
                    text = "Cancel",
                    color = GoogleActionBlue,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun LightPolicyBlock(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = LightSheetInk,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = LightSheetMuted
        )
    }
}

@Composable
internal fun SignatureStep(
    initialSignatureType: String,
    initialSignatureName: String,
    onBack: () -> Unit,
    onSave: (SignedAgreementResult) -> Unit
) {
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_step_signature"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepTopHeader(stepLabel = "STEP 3", onBack = onBack)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Add Your Signature",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Draw your signature below or switch to Type Name.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = signatureMode == "DRAWN",
                onClick = { signatureMode = "DRAWN" },
                leadingIcon = { Icon(Icons.Default.Draw, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Draw Signature") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SolarAmber.copy(alpha = 0.22f),
                    selectedLabelColor = SolarGold,
                    selectedLeadingIconColor = SolarGold
                ),
                modifier = Modifier.testTag("signature_mode_draw")
            )
            FilterChip(
                selected = signatureMode == "TYPED",
                onClick = { signatureMode = "TYPED" },
                leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Type Name") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SolarAmber.copy(alpha = 0.22f),
                    selectedLabelColor = SolarGold,
                    selectedLeadingIconColor = SolarGold
                ),
                modifier = Modifier.testTag("signature_mode_type")
            )
        }

        if (signatureMode == "DRAWN") {
            // Sleek dark obsidian signature canvas matching video Step 3 (00:12)
            Surface(
                color = Color(0xFF0A0D13),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.5.dp,
                    if (hasValidSignature) SolarGold.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(224.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start -> activeStroke = listOf(start) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                },
                                onDragEnd = {
                                    if (activeStroke.size >= 2) strokes.add(activeStroke)
                                    activeStroke = emptyList()
                                },
                                onDragCancel = { activeStroke = emptyList() }
                            )
                        }
                        .testTag("signature_canvas")
                ) {
                    if (strokes.isEmpty() && activeStroke.isEmpty()) {
                        Text(
                            text = "Sign here with your finger...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val baselineY = size.height * 0.80f
                        drawLine(
                            color = Color.White.copy(alpha = 0.18f),
                            start = Offset(28f, baselineY),
                            end = Offset(size.width - 28f, baselineY),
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
                                    color = Color.White,
                                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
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
                    text = if (hasValidSignature) "Signature ready" else "Draw initials or full signature",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasValidSignature) EmeraldWin else TextMuted
                )
                OutlinedButton(
                    onClick = {
                        strokes.clear()
                        activeStroke = emptyList()
                    },
                    border = BorderStroke(1.dp, BorderSteel),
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
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (hasValidSignature) SolarGold.copy(alpha = 0.6f) else BorderSteel),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = typedName.trim().ifBlank { "Your Signature" },
                        style = MaterialTheme.typography.headlineMedium,
                        fontStyle = FontStyle.Italic,
                        color = if (hasValidSignature) Color.White else TextMuted
                    )
                    Text(
                        text = "Electronic Signature Preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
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
                onSave(
                    SignedAgreementResult(
                        version = UserProfile.CURRENT_AGREEMENT_VERSION,
                        signatureType = signatureMode,
                        signatureName = sigLabel,
                        signatureData = sigData
                    )
                )
            },
            enabled = hasValidSignature,
            colors = ButtonDefaults.buttonColors(
                containerColor = SolarGold,
                contentColor = ObsidianBg,
                disabledContainerColor = BorderSteel,
                disabledContentColor = TextMuted
            ),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("save_signature_button")
        ) {
            Text("Save", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
internal fun GoogleSignInStep(
    isLoading: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSignInClick: () -> Unit
) {
    // Clean white Google card matching video Step 4 (00:14)
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 2.dp,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_step_google")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StepTopHeader(stepLabel = "STEP 4", darkContent = true, onBack = onBack)

            Text(
                text = "Sign in with Google",
                style = MaterialTheme.typography.headlineSmall,
                color = LightSheetInk,
                fontWeight = FontWeight.Bold
            )

            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                GoogleGMark(size = 86.dp)
            }

            Surface(
                color = LightSheetWell,
                border = BorderStroke(1.dp, LightSheetBorder),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoogleGMark(size = 18.dp)
                    Text(
                        text = "Continue with your Google account",
                        style = MaterialTheme.typography.bodySmall,
                        color = LightSheetInk,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Surface(
                color = EmeraldWin.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Agreement signed",
                        tint = EmeraldWin,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Terms & Signature Saved",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF157A57),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = CrimsonFire.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonFire,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = onSignInClick,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoogleActionBlue,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Signing in...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = "Sign in",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "Verified login powered by Google & Firebase",
                style = MaterialTheme.typography.labelSmall,
                color = LightSheetMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
