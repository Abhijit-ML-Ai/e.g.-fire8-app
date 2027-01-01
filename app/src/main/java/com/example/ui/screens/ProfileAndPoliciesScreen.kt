package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.R
import com.example.data.firebase.signOut
import com.example.data.model.AppConfig
import com.example.data.model.DisputeCategory
import com.example.data.model.DisputeTicket
import com.example.data.model.ReferralRecord
import com.example.data.model.Registration
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.ArenaRepository
import com.example.ui.components.EditIdentityDialog
import com.example.ui.components.HoldToConfirmButton
import com.example.ui.components.RaiseDisputeDialog
import com.example.ui.components.ReferralProgramCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SquashToggleSwitch
import com.example.ui.components.StatusBadge
import com.example.ui.components.UserAppUpdateCard
import com.example.ui.components.UserDisputesCard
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
import com.example.util.ApkDownloadState
import com.example.util.BackgroundMusicPlayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private data class PolicyItem(val title: String, val body: String)

@Composable
fun ProfileAndPoliciesScreen(
    profile: UserProfile?,
    appConfig: AppConfig,
    myReferrals: List<ReferralRecord> = emptyList(),
    myDisputes: List<DisputeTicket> = emptyList(),
    myRegistrations: List<Registration> = emptyList(),
    isBusy: Boolean = false,
    isCheckingUpdate: Boolean = false,
    onSaveIdentity: (String, String, String) -> Unit,
    onRedeemReferralCode: (String) -> Unit = {},
    onSubmitDispute: (DisputeCategory, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateNow: (String) -> Unit = {},
    onCheckForUpdate: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    downloadState: ApkDownloadState = ApkDownloadState.Idle,
    onOpenInstaller: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val bgMusicEnabled by BackgroundMusicPlayer.isEnabled.collectAsStateWithLifecycle()

    var showEditIdentity by remember { mutableStateOf(false) }
    var showRaiseDispute by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var expandedPolicyTitle by remember { mutableStateOf<String?>("Fair Play & Anti-Hack Policy") }

    val policies = remember(appConfig) {
        listOf(
            PolicyItem("Fair Play & Anti-Hack Policy", appConfig.fairPlayPolicy),
            PolicyItem("Custom Room & Match Rules", appConfig.roomRulesPolicy),
            PolicyItem("Prize & Payout Policy", appConfig.commissionPolicy),
            PolicyItem("Deposit & Withdrawal Policy", appConfig.walletPolicy),
            PolicyItem("Refund & Cancellation Policy", appConfig.refundPolicy),
            PolicyItem("Privacy Policy & Account Terms", appConfig.privacyPolicy),
            PolicyItem("Legal, Age (18+) & Data Rights", com.example.data.model.DefaultPolicies.LEGAL_DISCLOSURES)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("PROFILE & POLICIES", style = MaterialTheme.typography.headlineMedium, color = SolarAmber)
        }

        // Player Card with IGN, FF UID, Gmail
        if (profile != null) {
            item {
                Surface(
                    color = SlateCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    color = SolarAmber.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = "Player Avatar",
                                        tint = SolarAmber,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Column {
                                    Text(profile.displayName.ifBlank { "Player" }, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(profile.email, style = MaterialTheme.typography.bodySmall, color = TacticalCyan)
                                }
                            }
                            val effectiveRole = if (profile.email.equals(ArenaRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                                UserRole.ADMIN
                            } else {
                                profile.parsedRole
                            }
                            RoleBadge(effectiveRole)
                        }

                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSteel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                InfoRow("Free Fire IGN", profile.inGameName.ifBlank { "Not Set" })
                                InfoRow("Free Fire UID", profile.ffUid.ifBlank { "Not Set" })
                                InfoRow("Linked Gmail", profile.email)
                                if (profile.agreementAccepted) {
                                    InfoRow(
                                        "User Agreement",
                                        "Signed v${profile.agreementVersion.ifBlank { "1.1" }} (${profile.agreementSignatureName.ifBlank { "Verified" }})"
                                    )
                                }
                            }
                        }

                        // Career Stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatBox("MATCHES", profile.matchesPlayed.toString(), SolarAmber, Modifier.weight(1f))
                            StatBox("KILLS", profile.totalKills.toString(), CrimsonFire, Modifier.weight(1f))
                            StatBox("EARNINGS", "₹${profile.totalEarnings}", EmeraldWin, Modifier.weight(1f))
                        }

                        Button(
                            onClick = { showEditIdentity = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_identity_button")
                        ) {
                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Free Fire IGN & UID", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Referral ("Reference") Program Card
            item {
                ReferralProgramCard(
                    profile = profile,
                    referralBonusAmount = appConfig.referralBonus,
                    myReferrals = myReferrals,
                    isBusy = isBusy,
                    onRedeemCode = onRedeemReferralCode,
                    onShowMessage = onShowMessage
                )
            }

            // User Disputes & Support Section
            item {
                UserDisputesCard(
                    disputes = myDisputes,
                    isBusy = isBusy,
                    onOpenRaiseDispute = { showRaiseDispute = true }
                )
            }

            // Background Music (defaults ON at medium volume)
            item {
                Surface(
                    color = SlateCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bg_music_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (bgMusicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                                contentDescription = "Background Music",
                                tint = if (bgMusicEnabled) SolarAmber else TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Background Music",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (bgMusicEnabled) "Playing at medium volume" else "Muted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        SquashToggleSwitch(
                            checked = bgMusicEnabled,
                            onCheckedChange = { enabled ->
                                BackgroundMusicPlayer.setEnabled(context, enabled)
                                onShowMessage(if (enabled) "Background music turned ON." else "Background music muted.")
                            },
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = SolarAmber,
                            contentDescriptionText = "Toggle Background Music",
                            modifier = Modifier.testTag("bg_music_switch")
                        )
                    }
                }
            }
        }

        // App Update & Download Latest Version Card (always visible in User Panel)
        item {
            UserAppUpdateCard(
                appConfig = appConfig,
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
                isChecking = isCheckingUpdate,
                onUpdateNow = onUpdateNow,
                onCheckForUpdate = onCheckForUpdate,
                downloadState = downloadState,
                onOpenInstaller = onOpenInstaller
            )
        }

        // All Policies Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Gavel, null, tint = SolarGold, modifier = Modifier.size(20.dp))
                Text("ALL TOURNAMENT & PLATFORM POLICIES", style = MaterialTheme.typography.titleMedium, color = SolarGold)
            }
        }

        items(policies, key = { it.title }) { policy ->
            val expanded = expandedPolicyTitle == policy.title
            Surface(
                onClick = { expandedPolicyTitle = if (expanded) null else policy.title },
                color = SlateCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (expanded) SolarAmber.copy(alpha = 0.6f) else BorderSteel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = policy.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle policy",
                            tint = SolarAmber
                        )
                    }
                    AnimatedVisibility(visible = expanded) {
                        Text(
                            text = policy.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }
        }

        if (profile != null) {
            item {
                OutlinedButton(
                    onClick = { showDeleteAccountDialog = true },
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("request_data_deletion_button")
                ) {
                    Icon(Icons.Default.DeleteOutline, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Request Account & Data Deletion", color = TextSecondary)
                }
            }
        }

        item {
            Button(
                onClick = { signOut(credentialManager, scope) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonFire.copy(alpha = 0.16f),
                    contentColor = CrimsonFire
                ),
                border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.sign_out), fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showEditIdentity && profile != null) {
        EditIdentityDialog(
            initialDisplayName = profile.displayName,
            initialIgn = profile.inGameName,
            initialFfUid = profile.ffUid,
            email = profile.email,
            onDismiss = { showEditIdentity = false },
            onSave = { name, ign, uid ->
                onSaveIdentity(name, ign, uid)
                showEditIdentity = false
            }
        )
    }

    if (showRaiseDispute && profile != null) {
        RaiseDisputeDialog(
            recentMatches = myRegistrations,
            isBusy = isBusy,
            onDismiss = { showRaiseDispute = false },
            onSubmit = { category, subject, description, tourId, tourTitle, proof ->
                onSubmitDispute(category, subject, description, tourId, tourTitle, proof)
                showRaiseDispute = false
            }
        )
    }

    if (showDeleteAccountDialog && profile != null) {
        val supportEmail = appConfig.supportEmail.ifBlank { AppConfig.DEFAULT_SUPPORT_EMAIL }
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = SlateCard,
            title = {
                Text("Request Account & Data Deletion", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Submit a verified deletion request for ${profile.email}. Admin will review active matches or remaining wallet balance and permanently delete your personal profile data (you can also email $supportEmail).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            },
            confirmButton = {
                HoldToConfirmButton(
                    text = "Hold to Delete",
                    holdingText = "Keep holding...",
                    onConfirmed = {
                        onSubmitDispute(
                            DisputeCategory.OTHER,
                            "Account & Data Deletion Request",
                            "Please permanently delete my Fire8 account and personal data linked to ${profile.email} (UID: ${profile.ffUid.ifBlank { "not set" }}).",
                            "",
                            "",
                            ""
                        )
                        showDeleteAccountDialog = false
                        onShowMessage("Account deletion request submitted to Admin.")
                    },
                    modifier = Modifier.testTag("confirm_data_deletion_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    }
}

@Composable
private fun StatBox(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSteel),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        }
    }
}
