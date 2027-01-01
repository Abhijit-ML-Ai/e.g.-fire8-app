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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.firebase.signOut
import com.example.data.model.AppConfig
import com.example.data.model.DefaultPolicies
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
    var showReferralSection by remember { mutableStateOf(false) }
    var showIssuesSection by remember { mutableStateOf(false) }
    var showPoliciesSection by remember { mutableStateOf(false) }
    var expandedPolicyTitle by remember { mutableStateOf<String?>(null) }

    val policies = remember(appConfig) {
        listOf(
            PolicyItem("Fair Play & Anti-Hack", appConfig.fairPlayPolicy),
            PolicyItem("Room & Match Rules", appConfig.roomRulesPolicy),
            PolicyItem("Prize & Payouts", appConfig.commissionPolicy),
            PolicyItem("Wallet & Withdrawals", appConfig.walletPolicy),
            PolicyItem("Refunds", appConfig.refundPolicy),
            PolicyItem("Privacy Policy", appConfig.privacyPolicy),
            PolicyItem("Legal & Age (18+)", DefaultPolicies.LEGAL_DISCLOSURES)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("PROFILE", style = MaterialTheme.typography.headlineMedium, color = SolarAmber)
        }

        // Compact Player Identity & Stats Card
        if (profile != null) {
            item {
                Surface(
                    color = SlateCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.fillMaxWidth()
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = SolarAmber.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = "Player Avatar",
                                        tint = SolarAmber,
                                        modifier = Modifier.padding(9.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = profile.inGameName.ifBlank { profile.displayName.ifBlank { "Player" } },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "UID: ${profile.ffUid.ifBlank { "Not Set" }} • ${profile.email}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TacticalCyan
                                    )
                                }
                            }
                            val effectiveRole = if (profile.email.equals(ArenaRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                                UserRole.ADMIN
                            } else {
                                profile.parsedRole
                            }
                            RoleBadge(effectiveRole)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatBox("MATCHES", profile.matchesPlayed.toString(), SolarAmber, Modifier.weight(1f))
                            StatBox("KILLS", profile.totalKills.toString(), CrimsonFire, Modifier.weight(1f))
                            StatBox("EARNED", "₹${profile.totalEarnings}", EmeraldWin, Modifier.weight(1f))
                        }

                        Button(
                            onClick = { showEditIdentity = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_identity_button")
                        ) {
                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit IGN & UID", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Background Music (compact)
            item {
                Surface(
                    color = SlateCard,
                    shape = RoundedCornerShape(14.dp),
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
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (bgMusicEnabled) "Background Music • ON" else "Background Music • OFF",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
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

            // Expandable Refer & Earn (collapsed by default to reduce clutter)
            item {
                CollapsibleProfileRow(
                    icon = Icons.Default.CardGiftcard,
                    iconTint = EmeraldWin,
                    title = "Refer & Earn (+₹${appConfig.referralBonus})",
                    subtitle = "Code: ${profile.effectiveReferralCode}",
                    expanded = showReferralSection,
                    onToggle = { showReferralSection = !showReferralSection },
                    testTag = "toggle_referral_section"
                ) {
                    ReferralProgramCard(
                        profile = profile,
                        referralBonusAmount = appConfig.referralBonus,
                        myReferrals = myReferrals,
                        isBusy = isBusy,
                        onRedeemCode = onRedeemReferralCode,
                        onShowMessage = onShowMessage
                    )
                }
            }

            // Expandable Support & Issues (collapsed by default)
            item {
                CollapsibleProfileRow(
                    icon = Icons.Default.SupportAgent,
                    iconTint = CrimsonFire,
                    title = if (myDisputes.isEmpty()) "Report Issue / Support" else "My Issues (${myDisputes.size})",
                    subtitle = "Match, wallet, or room problems",
                    expanded = showIssuesSection,
                    onToggle = { showIssuesSection = !showIssuesSection },
                    testTag = "toggle_issues_section"
                ) {
                    UserDisputesCard(
                        disputes = myDisputes,
                        isBusy = isBusy,
                        onOpenRaiseDispute = { showRaiseDispute = true }
                    )
                }
            }
        }

        // Compact App Update Card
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

        // Single Collapsible Policies Drawer (no more 7 stacked cards!)
        item {
            CollapsibleProfileRow(
                icon = Icons.Default.Gavel,
                iconTint = SolarGold,
                title = "Rules & Legal Policies",
                subtitle = "Fair play, payouts, privacy & 18+",
                expanded = showPoliciesSection,
                onToggle = { showPoliciesSection = !showPoliciesSection },
                testTag = "toggle_policies_section"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    policies.forEach { policy ->
                        val isOpen = expandedPolicyTitle == policy.title
                        Surface(
                            onClick = { expandedPolicyTitle = if (isOpen) null else policy.title },
                            color = CarbonSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSteel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(policy.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Icon(
                                        imageVector = if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Toggle policy",
                                        tint = SolarAmber
                                    )
                                }
                                AnimatedVisibility(visible = isOpen) {
                                    Text(
                                        text = policy.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Footer Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = { signOut(credentialManager, scope) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonFire.copy(alpha = 0.16f),
                        contentColor = CrimsonFire
                    ),
                    border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.sign_out), fontWeight = FontWeight.Bold)
                }

                if (profile != null) {
                    TextButton(
                        onClick = { showDeleteAccountDialog = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("request_data_deletion_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, null, tint = TextMuted, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Request Account & Data Deletion", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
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
private fun CollapsibleProfileRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (expanded) iconTint.copy(alpha = 0.55f) else BorderSteel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Surface(
                onClick = onToggle,
                color = SlateCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = TextSecondary
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    HorizontalDivider(color = BorderSteel, modifier = Modifier.padding(bottom = 10.dp))
                    content()
                }
            }
        }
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
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        }
    }
}
