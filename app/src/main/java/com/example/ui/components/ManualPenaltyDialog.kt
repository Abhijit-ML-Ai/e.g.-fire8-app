package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningYellow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualPenaltyDialog(
    targetUser: UserProfile,
    onDismiss: () -> Unit,
    onApply: (
        penaltyType: String,
        durationHours: Long,
        penaltyAmount: Long,
        reason: String
    ) -> Unit
) {
    var penaltyType by remember(targetUser.userId) { mutableStateOf("TEMPORARY") }
    var durationHours by remember(targetUser.userId) { mutableLongStateOf(24L) }
    var amountText by remember(targetUser.userId) { mutableStateOf("0") }
    var reasonText by remember(targetUser.userId) { mutableStateOf("") }

    val penaltyAmount = amountText.toLongOrNull() ?: 0L
    val playerLabel = targetUser.inGameName.ifBlank { targetUser.displayName.ifBlank { targetUser.email } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Manual Penalty", style = MaterialTheme.typography.headlineSmall, color = CrimsonFire)
                Text(
                    "$playerLabel • UID ${targetUser.ffUid.ifBlank { "-" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SolarAmber
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Wallet: Play ₹${targetUser.walletBalance} • Winning ₹${targetUser.winningBalance}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        Text(
                            "Current Strikes: ${targetUser.banStrikes} • Gmail: ${targetUser.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TacticalCyan
                        )
                    }
                }

                Text("Penalty Action", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = penaltyType == "TEMPORARY",
                        onClick = { penaltyType = "TEMPORARY" },
                        label = { Text("Temp Ban") },
                        modifier = Modifier.testTag("penalty_type_temp")
                    )
                    FilterChip(
                        selected = penaltyType == "PERMANENT",
                        onClick = { penaltyType = "PERMANENT" },
                        label = { Text("Perm Ban") },
                        modifier = Modifier.testTag("penalty_type_perm")
                    )
                    FilterChip(
                        selected = penaltyType == "WALLET_ONLY",
                        onClick = { penaltyType = "WALLET_ONLY" },
                        label = { Text("Coin Penalty Only") },
                        modifier = Modifier.testTag("penalty_type_wallet")
                    )
                }

                if (penaltyType == "TEMPORARY") {
                    Text("Temp Ban Duration", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(6L to "6 Hours", 24L to "24 Hours", 72L to "3 Days", 168L to "7 Days").forEach { (hrs, label) ->
                            FilterChip(
                                selected = durationHours == hrs,
                                onClick = { durationHours = hrs },
                                label = { Text(label) },
                                modifier = Modifier.testTag("penalty_duration_${hrs}h")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 6) amountText = it },
                    label = { Text("Wallet Deduction ₹ (0 for Ban only)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_penalty_amount_input")
                )

                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { if (it.length <= 200) reasonText = it },
                    label = { Text("Reason for Penalty") },
                    placeholder = { Text("e.g. Teaming, abusive behavior, fake claim") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_penalty_reason_input")
                )

                Surface(
                    color = (if (penaltyType == "PERMANENT") CrimsonFire else WarningYellow).copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, (if (penaltyType == "PERMANENT") CrimsonFire else WarningYellow).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val summary = when (penaltyType) {
                        "PERMANENT" -> "Permanent Ban + Deduct ₹$penaltyAmount (logged in Transactions)"
                        "TEMPORARY" -> "Temp Ban (${durationHours}h) + Deduct ₹$penaltyAmount (logged in Transactions)"
                        else -> "Deduct ₹$penaltyAmount from wallet (no ban applied)"
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (penaltyType == "PERMANENT") CrimsonFire else WarningYellow,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanReason = reasonText.trim().ifBlank { "Manual penalty by Staff/Admin" }
                    onApply(penaltyType, durationHours, penaltyAmount, cleanReason)
                },
                enabled = penaltyType != "WALLET_ONLY" || penaltyAmount > 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (penaltyType == "PERMANENT") CrimsonFire else SolarAmber,
                    contentColor = if (penaltyType == "PERMANENT") TextPrimary else ObsidianBg
                ),
                modifier = Modifier.testTag("confirm_manual_penalty_button")
            ) {
                Text("Apply Penalty", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
