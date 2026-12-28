package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.components.AnimatedFireEmbersBackground
import com.example.ui.components.FloatingFire8Logo
import com.example.ui.components.GoogleGMark
import com.example.ui.components.GoogleSignInStep
import com.example.ui.components.SignatureStep
import com.example.ui.components.TermsAgreementStep
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LoginAgreementStore

private enum class AuthStep {
    WELCOME,
    TERMS,
    SIGNATURE,
    GOOGLE_SIGN_IN
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val savedAcceptance = remember(context) { LoginAgreementStore.getSavedAcceptance(context) }
    var isAgreementChecked by remember { mutableStateOf(savedAcceptance != null) }
    var signatureType by remember { mutableStateOf(savedAcceptance?.signatureType ?: "DRAWN") }
    var signatureName by remember { mutableStateOf(savedAcceptance?.signatureName ?: "") }
    var signatureData by remember { mutableStateOf(savedAcceptance?.signatureData ?: "") }
    var currentStep by remember { mutableStateOf(AuthStep.WELCOME) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val hasSignedAgreement = signatureData.isNotBlank() && isAgreementChecked

    LaunchedEffect(Unit) {
        if (savedAcceptance != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    BackHandler(enabled = currentStep != AuthStep.WELCOME) {
        errorMessage = null
        currentStep = when (currentStep) {
            AuthStep.WELCOME -> AuthStep.WELCOME
            AuthStep.TERMS -> AuthStep.WELCOME
            AuthStep.SIGNATURE -> AuthStep.TERMS
            AuthStep.GOOGLE_SIGN_IN -> if (hasSignedAgreement) AuthStep.WELCOME else AuthStep.SIGNATURE
        }
    }

    fun launchGoogleSignIn() {
        errorMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    val emberIntensity = when (currentStep) {
        AuthStep.WELCOME -> 1.0f
        AuthStep.SIGNATURE -> 0.8f
        AuthStep.TERMS, AuthStep.GOOGLE_SIGN_IN -> 0.45f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        AnimatedFireEmbersBackground(intensity = emberIntensity)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .align(Alignment.Center)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = if (currentStep == AuthStep.WELCOME) Arrangement.SpaceBetween else Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_step_transition"
                ) { step ->
                    when (step) {
                        AuthStep.WELCOME -> {
                            WelcomePreLoginContent(
                                checked = hasSignedAgreement,
                                isLoading = isLoading,
                                errorMessage = errorMessage,
                                onToggleTerms = {
                                    if (signatureData.isBlank()) {
                                        errorMessage = null
                                        currentStep = AuthStep.TERMS
                                    } else {
                                        isAgreementChecked = !isAgreementChecked
                                        if (isAgreementChecked) errorMessage = null
                                    }
                                },
                                onOpenTerms = {
                                    errorMessage = null
                                    currentStep = AuthStep.TERMS
                                },
                                onPrimaryClick = {
                                    errorMessage = null
                                    if (!hasSignedAgreement) {
                                        currentStep = AuthStep.TERMS
                                    } else {
                                        launchGoogleSignIn()
                                    }
                                }
                            )
                        }

                        AuthStep.TERMS -> {
                            TermsAgreementStep(
                                onAgree = {
                                    errorMessage = null
                                    currentStep = AuthStep.SIGNATURE
                                },
                                onCancel = {
                                    errorMessage = null
                                    currentStep = AuthStep.WELCOME
                                }
                            )
                        }

                        AuthStep.SIGNATURE -> {
                            SignatureStep(
                                initialSignatureType = signatureType,
                                initialSignatureName = if (signatureType == "TYPED") signatureName else "",
                                onBack = { currentStep = AuthStep.TERMS },
                                onSave = { result ->
                                    signatureType = result.signatureType
                                    signatureName = result.signatureName
                                    signatureData = result.signatureData
                                    isAgreementChecked = true
                                    errorMessage = null
                                    LoginAgreementStore.saveAcceptance(
                                        context = context,
                                        version = result.version,
                                        signatureType = result.signatureType,
                                        signatureName = result.signatureName,
                                        signatureData = result.signatureData
                                    )
                                    currentStep = AuthStep.GOOGLE_SIGN_IN
                                }
                            )
                        }

                        AuthStep.GOOGLE_SIGN_IN -> {
                            GoogleSignInStep(
                                isLoading = isLoading,
                                errorMessage = errorMessage,
                                onBack = {
                                    errorMessage = null
                                    currentStep = AuthStep.WELCOME
                                },
                                onSignInClick = { launchGoogleSignIn() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomePreLoginContent(
    checked: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onToggleTerms: () -> Unit,
    onOpenTerms: () -> Unit,
    onPrimaryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_welcome_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        // Anchored Welcome title at top matching video (00:08)
        Text(
            text = "Welcome",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        // Floating unclipped Fire8 Flame-Sword Emblem with warm fiery halo
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FloatingFire8Logo(size = 152.dp)

            Text(
                text = "FIRE8",
                style = MaterialTheme.typography.displayMedium,
                color = SolarGold,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.5.sp
            )
            Text(
                text = "FREE FIRE ESPORTS",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Text(
                text = "Your Arena. Your Competition.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        Spacer(Modifier.height(6.dp))

        // Fiery Tactical Warrior Tournament Card matching video (00:08)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(18.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_auth_tournament_banner_1798420758789),
                contentDescription = "Free Fire Tournament Arena",
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterEnd,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0f to ObsidianBg.copy(alpha = 0.88f),
                                0.48f to ObsidianBg.copy(alpha = 0.56f),
                                0.78f to ObsidianBg.copy(alpha = 0.14f),
                                1f to Color.Transparent
                            )
                        )
                    )
            )
            Surface(
                color = Color.Transparent,
                border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {}
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "FREE FIRE",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "TOURNAMENT",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SolarGold,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "Full Map & Clash Squad Rooms",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        // Terms checkbox right above the Sign in with Google pill CTA (matches video)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable(onClick = onToggleTerms)
                    .testTag("agreement_checkbox"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = if (checked) SolarGold else CarbonSurface,
                    border = BorderStroke(1.5.dp, if (checked) SolarGold else Color.White.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.size(22.dp)
                ) {
                    if (checked) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Terms accepted",
                                tint = ObsidianBg,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            val termsLabel = buildAnnotatedString {
                withStyle(SpanStyle(color = TextSecondary)) {
                    append("I agree to the ")
                }
                withStyle(
                    SpanStyle(
                        color = SolarGold,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline
                    )
                ) {
                    append("Terms and Privacy Policy")
                }
            }
            Text(
                text = termsLabel,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenTerms)
                    .testTag("open_agreement_link")
            )
        }

        if (errorMessage != null) {
            Surface(
                color = CrimsonFire.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.55f)),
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

        // Bold Gold Pill CTA matching video (00:08)
        Button(
            onClick = onPrimaryClick,
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (checked) SolarGold else SolarAmber,
                contentColor = ObsidianBg,
                disabledContainerColor = BorderSteel,
                disabledContentColor = TextMuted
            ),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("google_sign_in_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = ObsidianBg,
                    strokeWidth = 2.5.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("Signing in...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            } else {
                Surface(
                    color = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GoogleGMark(size = 16.dp)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Sign in with Google",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.height(6.dp))
    }
}
