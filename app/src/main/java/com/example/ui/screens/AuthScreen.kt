package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.components.AgreementAndSignatureDialog
import com.example.ui.components.AgreementCheckboxBar
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LoginAgreementStore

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
    var showAgreementDialog by remember { mutableStateOf(false) }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_arena_1797481325296),
                    contentDescription = "Fire8 Esports Stage",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.92f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Surface(
                        color = SolarAmber.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "FREE FIRE TOURNAMENTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "FIRE8",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Full Map & Clash Squad Custom Rooms • Booyah Prizes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Feature Highlights
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureRow(
                    icon = Icons.Default.SportsEsports,
                    tint = SolarAmber,
                    title = "Full Map & Clash Squad Customs",
                    subtitle = "Join Solo, Duo, Squad & 4v4 CS rooms with live slot & room ID access"
                )
                FeatureRow(
                    icon = Icons.Default.EmojiEvents,
                    tint = EmeraldWin,
                    title = "Booyah Prizes & Refer-to-Earn Bonus",
                    subtitle = "Upload winning proof for fast payouts & invite friends for Play Cash"
                )
                FeatureRow(
                    icon = Icons.Default.AccountBalanceWallet,
                    tint = TacticalCyan,
                    title = "eSewa QR Deposit & Withdrawal",
                    subtitle = "Scan eSewa QR to deposit Play Cash & withdraw winnings to your eSewa ID"
                )
            }

            if (errorMessage != null) {
                Surface(
                    color = CrimsonFire.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonFire,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    if (!hasSignedAgreement) {
                        errorMessage = "Please read the Terms & Privacy Policy and add your signature first."
                        showAgreementDialog = true
                        return@Button
                    }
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
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasSignedAgreement) SolarAmber else BorderSteel,
                    contentColor = if (hasSignedAgreement) ObsidianBg else TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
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
                    Text("Signing in...", style = MaterialTheme.typography.titleMedium)
                } else {
                    Text(
                        text = if (hasSignedAgreement) stringResource(R.string.sign_in_google) else "Read & Sign Agreement to Login",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Bottom Agreement Bar
            AgreementCheckboxBar(
                checked = hasSignedAgreement,
                onToggleCheck = {
                    if (signatureData.isBlank()) {
                        showAgreementDialog = true
                    } else {
                        isAgreementChecked = !isAgreementChecked
                        if (isAgreementChecked) errorMessage = null
                    }
                },
                onOpenAgreement = { showAgreementDialog = true }
            )
        }
    }

    if (showAgreementDialog) {
        AgreementAndSignatureDialog(
            initialSignatureType = signatureType,
            initialSignatureName = if (signatureType == "TYPED") signatureName else "",
            onSigned = { result ->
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
                showAgreementDialog = false
            },
            onDismiss = { showAgreementDialog = false }
        )
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSteel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = tint.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}
