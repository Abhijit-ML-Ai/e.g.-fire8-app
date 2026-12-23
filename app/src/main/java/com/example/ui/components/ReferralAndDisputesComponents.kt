package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DisputeCategory
import com.example.data.model.DisputeStatus
import com.example.data.model.DisputeTicket
import com.example.data.model.ReferralRecord
import com.example.data.model.Registration
import com.example.data.model.UserProfile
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

private const val FIRE8_WEBSITE_URL = "https://abhijit-ml-ai.github.io/e.g.-fire8-app/"

@Composable
fun ReferralProgramCard(
    profile: UserProfile,
    referralBonusAmount: Long,
    myReferrals: List<ReferralRecord>,
    isBusy: Boolean,
    onRedeemCode: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val refCode = profile.effectiveReferralCode
    var friendCodeInput by remember { mutableStateOf("") }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("referral_program_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CardGiftcard, null, tint = SolarAmber, modifier = Modifier.size(22.dp))
                    Column {
                        Text("REFER & EARN", style = MaterialTheme.typography.titleMedium, color = SolarGold)
                        Text(
                            "Invite friends — ₹$referralBonusAmount Referral + ₹${com.example.data.model.AppConfig.WELCOME_BONUS_AMOUNT} Welcome Bonus",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                StatusBadge("+₹$referralBonusAmount", EmeraldWin)
            }

            // Your unique code box
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("YOUR REFERRAL CODE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = refCode,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TacticalCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Fire8 Referral Code", refCode))
                                onShowMessage("Referral code copied: $refCode")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_referral_code_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                val shareMsg = "Join me on Fire8 — Free Fire Full Map & Clash Squad tournaments!\n" +
                                    "Use my referral code: $refCode to get ₹$referralBonusAmount bonus Play Cash.\n" +
                                    "Download Fire8 APK: $FIRE8_WEBSITE_URL"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareMsg)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Fire8 Referral Code"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_referral_code_button")
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReferralStatBox("FRIENDS", profile.referralCount.coerceAtLeast(myReferrals.size.toLong()).toString(), TacticalCyan, Modifier.weight(1f))
                ReferralStatBox("EARNED", "₹${profile.referralEarnings}", EmeraldWin, Modifier.weight(1f))
                ReferralStatBox("BONUS", "₹$referralBonusAmount", SolarAmber, Modifier.weight(1f))
            }

            // Redeem friend's code (one-time)
            if (profile.hasRedeemedReferral) {
                Surface(
                    color = EmeraldWin.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = EmeraldWin, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Referral redeemed: ${profile.referredByCode.ifBlank { "Verified" }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldWin
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "HAVE A FRIEND'S REFERRAL CODE?",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = friendCodeInput,
                            onValueChange = { if (it.length <= 24) friendCodeInput = it.uppercase() },
                            label = { Text("Enter Code (F8-...)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("redeem_referral_input")
                        )
                        Button(
                            onClick = {
                                if (friendCodeInput.trim().length < 6) {
                                    onShowMessage("Enter a valid friend's referral code.")
                                } else {
                                    onRedeemCode(friendCodeInput.trim())
                                    friendCodeInput = ""
                                }
                            },
                            enabled = !isBusy && friendCodeInput.trim().length >= 6,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("redeem_referral_button")
                        ) {
                            Text("Apply", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Recent invited friends list
            if (myReferrals.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "REFERRED FRIENDS (${myReferrals.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    myReferrals.take(5).forEach { rec ->
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSteel),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.referredName.ifBlank { "Fire8 Player" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                    val dateStr = rec.createdAt?.toDate()?.let {
                                        SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(it)
                                    } ?: "Just now"
                                    Text(dateStr, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                StatusBadge("+₹${rec.bonusAmount}", EmeraldWin)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferralStatBox(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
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

@Composable
fun UserDisputesCard(
    disputes: List<DisputeTicket>,
    isBusy: Boolean,
    onOpenRaiseDispute: () -> Unit
) {
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_disputes_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.SupportAgent, null, tint = CrimsonFire, modifier = Modifier.size(22.dp))
                    Column {
                        Text("MY DISPUTES & SUPPORT", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Report match cheats, wrong payouts, wallet or ban issues",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Button(
                onClick = onOpenRaiseDispute,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire, contentColor = TextPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("raise_dispute_button")
            ) {
                Icon(Icons.Default.Gavel, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Raise a Dispute", fontWeight = FontWeight.Bold)
            }

            if (disputes.isEmpty()) {
                Text(
                    text = "No disputes submitted yet. If a match or payment has any problem, tap Raise a Dispute above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                disputes.forEach { ticket ->
                    val statusColor = when (ticket.parsedStatus) {
                        DisputeStatus.OPEN -> SolarAmber
                        DisputeStatus.IN_REVIEW -> TacticalCyan
                        DisputeStatus.RESOLVED -> EmeraldWin
                        DisputeStatus.REJECTED -> CrimsonFire
                    }
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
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
                                Text(
                                    text = ticket.parsedCategory.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalCyan
                                )
                                StatusBadge(ticket.parsedStatus.label.uppercase(), statusColor)
                            }
                            Text(ticket.subject, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            if (ticket.tournamentTitle.isNotBlank()) {
                                Text(
                                    "Match: ${ticket.tournamentTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarAmber
                                )
                            }
                            Text(ticket.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (ticket.adminResponse.isNotBlank()) {
                                Surface(
                                    color = statusColor.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Staff / Admin Reply: ${ticket.adminResponse}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            val dateStr = ticket.createdAt?.toDate()?.let {
                                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(it)
                            } ?: "Just now"
                            Text(dateStr, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RaiseDisputeDialog(
    recentMatches: List<Registration>,
    initialCategory: DisputeCategory = DisputeCategory.MATCH_RESULT,
    initialTournamentId: String = "",
    initialTournamentTitle: String = "",
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        category: DisputeCategory,
        subject: String,
        description: String,
        tournamentId: String,
        tournamentTitle: String,
        proofBase64: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedTournamentId by remember { mutableStateOf(initialTournamentId) }
    var selectedTournamentTitle by remember { mutableStateOf(initialTournamentTitle) }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val encoded = withContext(Dispatchers.IO) { encodeSingleProofHdBase64(context, uri) }
            if (encoded != null) {
                proofBase64 = encoded
                localError = null
            } else {
                localError = "Could not load screenshot. Please pick a standard PNG/JPG image."
            }
        }
    }

    val previewBitmap = remember(proofBase64) { decodeQrBase64(proofBase64) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Raise a Dispute", style = MaterialTheme.typography.headlineSmall, color = SolarAmber) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DisputeCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                if (recentMatches.isNotEmpty()) {
                    Text("Link Match (Optional)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedTournamentId.isBlank(),
                            onClick = {
                                selectedTournamentId = ""
                                selectedTournamentTitle = ""
                            },
                            label = { Text("None") }
                        )
                        recentMatches.take(8).forEach { reg ->
                            FilterChip(
                                selected = selectedTournamentId == reg.tournamentId,
                                onClick = {
                                    selectedTournamentId = reg.tournamentId
                                    selectedTournamentTitle = reg.tournamentTitle
                                },
                                label = { Text(reg.tournamentTitle.take(20)) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { if (it.length <= 100) subject = it },
                    label = { Text("Subject") },
                    placeholder = { Text("e.g. Opponent used hack / prize missing") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dispute_subject_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 1500) description = it },
                    label = { Text("Explain Your Issue") },
                    placeholder = { Text("Share match time, player IGN, or eSewa ref details...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dispute_description_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dispute_pick_proof_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (proofBase64.isBlank()) "Attach Proof (Optional)" else "Change Proof")
                    }
                    if (proofBase64.isNotBlank()) {
                        OutlinedButton(
                            onClick = { proofBase64 = "" },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonFire)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove proof", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                previewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = "Dispute proof preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }

                localError?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = CrimsonFire)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        subject.trim().length < 3 -> localError = "Enter a short subject (min 3 characters)."
                        description.trim().length < 5 -> localError = "Describe your issue (min 5 characters)."
                        else -> {
                            localError = null
                            onSubmit(
                                selectedCategory,
                                subject.trim(),
                                description.trim(),
                                selectedTournamentId,
                                selectedTournamentTitle,
                                proofBase64
                            )
                        }
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire, contentColor = TextPrimary),
                modifier = Modifier.testTag("submit_dispute_button")
            ) {
                Text("Submit Dispute", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
