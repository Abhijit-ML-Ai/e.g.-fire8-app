package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConfig
import com.example.data.model.TransactionStatus
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import androidx.compose.material3.OutlinedButton
import com.example.ui.components.BankQrCard
import com.example.ui.components.CopyableCredentialRow
import com.example.ui.components.EmptyArenaBox
import com.example.ui.components.EsewaQrCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.ZoomableProofDialog
import com.example.ui.components.ZoomableProofThumbnail
import com.example.ui.components.decodeQrBase64
import com.example.ui.components.encodeSingleProofHdBase64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

import com.example.util.NepalTimeHelper

@Composable
fun WalletScreen(
    profile: UserProfile?,
    appConfig: AppConfig,
    transactionsState: UiState<List<WalletTransaction>>,
    isBusy: Boolean,
    onDeposit: (amount: Long, txnRef: String, senderEsewaId: String, senderName: String, proofScreenshotBase64: String, paymentMethod: String) -> Unit,
    onWithdraw: (amount: Long, esewaId: String, esewaName: String) -> Unit,
    onShowMessage: (String) -> Unit,
    profileError: String? = null,
    onRetryProfile: () -> Unit = {}
) {
    var showDepositDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var zoomedProof by remember { mutableStateOf<Pair<WalletTransaction, ImageBitmap>?>(null) }

    val dailyLimit = appConfig.effectiveDailyWithdrawalLimit
    val todayWithdrawalsUsed = remember(transactionsState) {
        val list = (transactionsState as? UiState.Success)?.data.orEmpty()
        val nowMs = System.currentTimeMillis()
        list.count { tx ->
            tx.parsedType == TransactionType.WITHDRAWAL &&
                tx.parsedStatus != TransactionStatus.REJECTED &&
                tx.createdAt?.toDate()?.time?.let { NepalTimeHelper.isSameNepalDay(it, nowMs) } == true
        }
    }
    val dailyLimitReached = todayWithdrawalsUsed >= dailyLimit

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("WALLET", style = MaterialTheme.typography.headlineMedium, color = SolarAmber)
        }

        if (profile == null) {
            item {
                Surface(
                    color = CrimsonFire.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profileError ?: "Syncing your wallet profile...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onRetryProfile) {
                            Icon(Icons.Default.Refresh, null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retry", color = SolarAmber)
                        }
                    }
                }
            }
        }

        // Balance Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(SlateCard, CarbonSurface)))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("TOTAL BALANCE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = "₹${profile?.totalCombinedBalance ?: 0}",
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary
                            )
                        }
                        Icon(
                            Icons.Default.AccountBalanceWallet,
                            contentDescription = "eSewa Wallet",
                            tint = SolarAmber,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = ObsidianBg.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSteel),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("PLAY CASH (DEPOSIT)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("₹${profile?.walletBalance ?: 0}", style = MaterialTheme.typography.titleLarge, color = TacticalCyan)
                            }
                        }
                        Surface(
                            color = ObsidianBg.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSteel),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("WINNING CASH", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("₹${profile?.winningBalance ?: 0}", style = MaterialTheme.typography.titleLarge, color = EmeraldWin)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (profile == null) {
                                    onRetryProfile()
                                    onShowMessage("Syncing your profile, please try Deposit again in a moment.")
                                } else {
                                    showDepositDialog = true
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("deposit_button")
                        ) {
                            Icon(Icons.Default.AddCircle, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Deposit", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (profile == null) {
                                    onRetryProfile()
                                    onShowMessage("Syncing your profile, please try Withdraw again in a moment.")
                                } else {
                                    showWithdrawDialog = true
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("withdraw_button")
                        ) {
                            Icon(Icons.Default.ArrowUpward, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Withdraw", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Info Rules Strip with Deposit/Withdrawal Limits & Live Daily Counter
        item {
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSteel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DAILY WITHDRAWAL LIMIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Surface(
                            color = (if (dailyLimitReached) CrimsonFire else EmeraldWin).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                (if (dailyLimitReached) CrimsonFire else EmeraldWin).copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.testTag("wallet_daily_withdraw_badge")
                        ) {
                            Text(
                                text = "Today: $todayWithdrawalsUsed / $dailyLimit",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dailyLimitReached) CrimsonFire else EmeraldWin,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = "Deposit: ₹${appConfig.minDeposit}–₹${appConfig.effectiveMaxDeposit} (eSewa / Bank Transfer)",
                        style = MaterialTheme.typography.labelMedium,
                        color = SolarGold
                    )
                    Text(
                        text = "Withdraw: ₹${appConfig.minWithdrawal}–₹${appConfig.effectiveMaxWithdrawal} (eSewa only • max $dailyLimit/day NPT)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalCyan
                    )
                    Text(
                        text = "Deposit via eSewa QR or Bank Transfer with screenshot proof. Withdrawals are processed to eSewa ID only (no bank withdrawal).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        item {
            Text("TRANSACTION HISTORY", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }

        when (transactionsState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SolarAmber)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyArenaBox(
                        icon = { Icon(Icons.Default.ReceiptLong, null, tint = CrimsonFire, modifier = Modifier.size(34.dp)) },
                        title = "Failed to load transactions",
                        subtitle = transactionsState.message
                    )
                }
            }
            is UiState.Success -> {
                val list = transactionsState.data
                if (list.isEmpty()) {
                    item {
                        EmptyArenaBox(
                            icon = { Icon(Icons.Default.ReceiptLong, null, tint = SolarAmber, modifier = Modifier.size(36.dp)) },
                            title = "No transactions yet",
                            subtitle = "Your eSewa deposits, withdrawals, entry fees, and match winnings will appear here."
                        )
                    }
                } else {
                    items(list, key = { it.id }) { tx ->
                        TransactionCard(
                            tx = tx,
                            onZoomProof = { bmp -> zoomedProof = tx to bmp }
                        )
                    }
                }
            }
        }
    }

    zoomedProof?.let { (tx, bmp) ->
        ZoomableProofDialog(
            title = "Deposit Proof • ₹${tx.amount}",
            subtitle = "Ref: ${tx.utrNumber ?: "-"} • ${tx.parsedStatus.label}",
            bitmap = bmp,
            onDismiss = { zoomedProof = null }
        )
    }

    if (showDepositDialog && profile != null) {
        DepositEsewaDialog(
            appConfig = appConfig,
            isBusy = isBusy,
            onShowMessage = onShowMessage,
            onDismiss = { showDepositDialog = false },
            onSubmit = { amount, txnRef, senderEsewaId, senderName, proofBase64, paymentMethod ->
                onDeposit(amount, txnRef, senderEsewaId, senderName, proofBase64, paymentMethod)
                showDepositDialog = false
            }
        )
    }

    if (showWithdrawDialog && profile != null) {
        WithdrawEsewaDialog(
            profile = profile,
            minWithdrawal = appConfig.minWithdrawal,
            maxWithdrawal = appConfig.effectiveMaxWithdrawal,
            dailyLimit = dailyLimit,
            todayWithdrawalsUsed = todayWithdrawalsUsed,
            isBusy = isBusy,
            onDismiss = { showWithdrawDialog = false },
            onSubmit = { amount, esewaId, esewaName ->
                onWithdraw(amount, esewaId, esewaName)
                showWithdrawDialog = false
            }
        )
    }
}

@Composable
private fun TransactionCard(
    tx: WalletTransaction,
    onZoomProof: (ImageBitmap) -> Unit = {}
) {
    val isCredit = tx.parsedType == TransactionType.DEPOSIT ||
        tx.parsedType == TransactionType.WINNING ||
        tx.parsedType == TransactionType.REFUND ||
        tx.parsedType == TransactionType.REFERRAL_BONUS
    val statusColor = when (tx.parsedStatus) {
        TransactionStatus.APPROVED, TransactionStatus.COMPLETED -> EmeraldWin
        TransactionStatus.PENDING -> WarningYellow
        TransactionStatus.REJECTED -> CrimsonFire
    }
    val proofBmp = remember(tx.proofScreenshotBase64) { decodeQrBase64(tx.proofScreenshotBase64) }
    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSteel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = (if (isCredit) EmeraldWin else CrimsonFire).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isCredit) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            contentDescription = tx.parsedType.label,
                            tint = if (isCredit) EmeraldWin else CrimsonFire,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tx.parsedType.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        if (tx.parsedType == TransactionType.DEPOSIT) {
                            StatusBadge(
                                text = if (tx.isBankTransfer) "BANK" else "ESEWA",
                                color = if (tx.isBankTransfer) SolarGold else TacticalCyan
                            )
                        }
                    }
                    Text(tx.note, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    if (!tx.utrNumber.isNullOrBlank()) {
                        val refLabel = if (tx.isBankTransfer) "Bank Ref" else "eSewa Ref"
                        Text("$refLabel: ${tx.utrNumber}", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                    }
                    if (!tx.effectiveEsewaId.isNullOrBlank()) {
                        val namePart = tx.esewaName?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                        val idLabel = if (tx.isBankTransfer) "Sender A/C" else "eSewa ID"
                        Text("$idLabel: ${tx.effectiveEsewaId}$namePart", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${if (isCredit) "+" else "-"}₹${tx.amount}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCredit) EmeraldWin else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    StatusBadge(text = tx.parsedStatus.label.uppercase(), color = statusColor)
                }
            }
            proofBmp?.let { bmp ->
                ZoomableProofThumbnail(
                    bitmap = bmp,
                    label = "Payment Proof",
                    contentDescription = "Tap to view deposit payment proof",
                    onClick = { onZoomProof(bmp) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DepositEsewaDialog(
    appConfig: AppConfig,
    isBusy: Boolean,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (amount: Long, txnRef: String, senderEsewaId: String, senderName: String, proofBase64: String, paymentMethod: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val maxDeposit = appConfig.effectiveMaxDeposit
    var selectedMethod by remember { mutableStateOf("ESEWA") }
    val isBank = selectedMethod == "BANK"

    var amountText by remember { mutableStateOf(appConfig.minDeposit.toString()) }
    var txnRefText by remember { mutableStateOf("") }
    var senderEsewaId by remember { mutableStateOf("") }
    var senderName by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf("") }
    var isEncodingProof by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val amount = amountText.toLongOrNull() ?: 0L
    val proofBmp = remember(proofBase64) { decodeQrBase64(proofBase64) }
    val presets = remember(appConfig.minDeposit, maxDeposit) {
        listOf(appConfig.minDeposit, 100L, 250L, 500L, 1000L)
            .filter { it in appConfig.minDeposit..maxDeposit }
            .distinct()
            .sorted()
    }
    val proofPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isEncodingProof = true
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                encodeSingleProofHdBase64(context, uri)
            }
            isEncodingProof = false
            if (encoded != null) {
                proofBase64 = encoded
                validationError = null
            } else {
                validationError = "Could not load payment proof image. Please pick a clear payment screenshot."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isBank) "Deposit via Bank Transfer" else "Deposit via eSewa Wallet",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Method Toggle: eSewa | Bank Transfer (Deposit ONLY)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isBank,
                        onClick = {
                            selectedMethod = "ESEWA"
                            validationError = null
                        },
                        label = { Text("eSewa QR", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("deposit_method_esewa")
                    )
                    FilterChip(
                        selected = isBank,
                        onClick = {
                            selectedMethod = "BANK"
                            validationError = null
                        },
                        label = { Text("Bank Transfer", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.AccountBalance, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("deposit_method_bank")
                    )
                }

                if (isBank) {
                    if (appConfig.hasBankDepositConfigured) {
                        if (appConfig.bankQrBase64.isNotBlank()) {
                            BankQrCard(
                                bankName = appConfig.bankName.ifBlank { "Bank Transfer" },
                                accountName = appConfig.bankAccountName,
                                accountNumber = appConfig.bankAccountNumber,
                                qrBase64 = appConfig.bankQrBase64,
                                modifier = Modifier.testTag("bank_deposit_qr_card")
                            )
                        }
                        if (appConfig.bankName.isNotBlank() && appConfig.bankAccountNumber.isNotBlank()) {
                            Surface(
                                color = CarbonSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bank_deposit_details_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Bank Transfer Details (Deposit Only)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SolarGold
                                    )
                                    CopyableCredentialRow(
                                        label = "Bank Name",
                                        value = appConfig.bankName,
                                        onCopied = onShowMessage
                                    )
                                    if (appConfig.bankAccountName.isNotBlank()) {
                                        CopyableCredentialRow(
                                            label = "Account Holder",
                                            value = appConfig.bankAccountName,
                                            onCopied = onShowMessage
                                        )
                                    }
                                    CopyableCredentialRow(
                                        label = "Account Number",
                                        value = appConfig.bankAccountNumber,
                                        onCopied = onShowMessage
                                    )
                                    if (appConfig.bankBranch.isNotBlank()) {
                                        Text(
                                            text = "Branch: ${appConfig.bankBranch}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = WarningYellow.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WarningYellow.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bank_deposit_not_configured_banner")
                        ) {
                            Text(
                                text = "Bank Transfer details are not configured by Admin yet. Please use eSewa QR or try again later.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningYellow,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                } else {
                    EsewaQrCard(
                        esewaId = appConfig.effectiveEsewaId,
                        esewaName = appConfig.effectiveEsewaName,
                        qrBase64 = appConfig.esewaQrBase64
                    )
                    CopyableCredentialRow(
                        label = "eSewa ID (${appConfig.effectiveEsewaName})",
                        value = appConfig.effectiveEsewaId,
                        onCopied = onShowMessage
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = amount == preset,
                            onClick = {
                                amountText = preset.toString()
                                validationError = null
                            },
                            label = { Text("₹$preset") }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        if (it.all { ch -> ch.isDigit() } && it.length <= 7) {
                            amountText = it
                            validationError = null
                        }
                    },
                    label = { Text("Amount (₹${appConfig.minDeposit} – ₹$maxDeposit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("deposit_amount_input")
                )
                OutlinedTextField(
                    value = txnRefText,
                    onValueChange = {
                        if (it.length <= 60) {
                            txnRefText = it
                            validationError = null
                        }
                    },
                    label = { Text(if (isBank) "Bank Reference / Receipt ID *" else "eSewa Transaction Ref / Code *") },
                    placeholder = { Text(if (isBank) "e.g. TXN20261228" else "e.g. 0A7X9K2") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("deposit_utr_input")
                )
                OutlinedTextField(
                    value = senderEsewaId,
                    onValueChange = { if (it.length <= 80) senderEsewaId = it },
                    label = { Text(if (isBank) "Your Bank / Account No (Optional)" else "Your eSewa ID (Optional)") },
                    placeholder = { Text(if (isBank) "e.g. Nabil / 012345..." else "e.g. 98XXXXXXXX") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = senderName,
                    onValueChange = { if (it.length <= 80) senderName = it },
                    label = { Text(if (isBank) "Sender Account Name (Optional)" else "Your eSewa Name (Optional)") },
                    placeholder = { Text("e.g. Aarav Sharma") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (proofBmp != null) EmeraldWin.copy(alpha = 0.65f) else SolarAmber.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Payment Proof Screenshot *",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (proofBmp != null) EmeraldWin else SolarAmber
                            )
                            Text(
                                text = if (proofBmp != null) "Attached ✓" else "Required",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (proofBmp != null) EmeraldWin else CrimsonFire,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        proofBmp?.let { bmp ->
                            ZoomableProofThumbnail(
                                bitmap = bmp,
                                label = "Proof Preview",
                                contentDescription = "Selected deposit payment proof screenshot",
                                onClick = {
                                    proofPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                proofPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isEncodingProof && !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_deposit_proof_button")
                        ) {
                            if (isEncodingProof) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = SolarAmber,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Processing screenshot...")
                            } else {
                                Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (proofBmp != null) "Change Payment Proof" else "Upload Payment Screenshot *")
                            }
                        }
                    }
                }
                validationError?.let { msg ->
                    Surface(
                        color = CrimsonFire.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonFire,
                            modifier = Modifier
                                .padding(10.dp)
                                .testTag("deposit_validation_error")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = when {
                        isBank && !appConfig.hasBankDepositConfigured ->
                            "Bank Transfer is not configured yet. Please use eSewa QR."
                        amount < appConfig.minDeposit ->
                            "Minimum deposit is ₹${appConfig.minDeposit}."
                        amount > maxDeposit ->
                            "Maximum deposit is ₹$maxDeposit per request."
                        txnRefText.trim().length < 4 ->
                            if (isBank) {
                                "Enter a valid Bank Reference / Receipt ID (min 4 characters)."
                            } else {
                                "Enter a valid eSewa Transaction Ref / Code (min 4 characters)."
                            }
                        proofBase64.isBlank() ->
                            "Please upload your payment proof screenshot before submitting."
                        else -> null
                    }
                    if (err != null) {
                        validationError = err
                    } else {
                        onSubmit(amount, txnRefText, senderEsewaId, senderName, proofBase64, selectedMethod)
                    }
                },
                enabled = !isBusy && !isEncodingProof,
                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg),
                modifier = Modifier.testTag("submit_deposit_button")
            ) {
                Text("Submit Deposit", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WithdrawEsewaDialog(
    profile: UserProfile,
    minWithdrawal: Long,
    maxWithdrawal: Long,
    dailyLimit: Long,
    todayWithdrawalsUsed: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (amount: Long, esewaId: String, esewaName: String) -> Unit
) {
    val maxAllowed = minOf(profile.winningBalance, maxWithdrawal).coerceAtLeast(0L)
    val dailyLimitReached = todayWithdrawalsUsed >= dailyLimit
    val initialAmount = remember(profile.winningBalance, minWithdrawal, maxWithdrawal) {
        if (profile.winningBalance >= minWithdrawal) minOf(minWithdrawal, maxWithdrawal).toString()
        else profile.winningBalance.toString()
    }
    var amountText by remember { mutableStateOf(initialAmount) }
    var esewaId by remember { mutableStateOf("") }
    var esewaName by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val amount = amountText.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Withdraw to eSewa", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        (if (dailyLimitReached) CrimsonFire else if (profile.winningBalance >= minWithdrawal) EmeraldWin else WarningYellow).copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Withdrawable Winning Cash: ₹${profile.winningBalance}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (profile.winningBalance >= minWithdrawal) EmeraldWin else WarningYellow
                        )
                        Text(
                            "Today: $todayWithdrawalsUsed / $dailyLimit withdrawals used (NPT)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (dailyLimitReached) CrimsonFire else TacticalCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("withdraw_daily_limit_text")
                        )
                        Text(
                            "Per request: ₹$minWithdrawal – ₹$maxWithdrawal • eSewa ID only (Bank withdrawal disabled)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        if (dailyLimitReached) {
                            Text(
                                "Daily limit reached ($dailyLimit/$dailyLimit). You can withdraw again tomorrow (Nepal Time).",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonFire
                            )
                        } else if (profile.winningBalance < minWithdrawal) {
                            Text(
                                "Minimum withdrawal is ₹$minWithdrawal from Winning Cash (Play Cash ₹${profile.walletBalance} is for match entries only).",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
                if (profile.winningBalance > 0L && !dailyLimitReached) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (profile.winningBalance >= minWithdrawal) {
                            FilterChip(
                                selected = amount == minWithdrawal,
                                onClick = {
                                    amountText = minWithdrawal.toString()
                                    validationError = null
                                },
                                label = { Text("Min ₹$minWithdrawal") }
                            )
                        }
                        if (maxAllowed > 0L) {
                            FilterChip(
                                selected = amount == maxAllowed,
                                onClick = {
                                    amountText = maxAllowed.toString()
                                    validationError = null
                                },
                                label = { Text("Max ₹$maxAllowed") }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        if (it.all { ch -> ch.isDigit() } && it.length <= 7) {
                            amountText = it
                            validationError = null
                        }
                    },
                    label = { Text("Amount (₹$minWithdrawal – ₹$maxWithdrawal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    enabled = !dailyLimitReached,
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
                )
                OutlinedTextField(
                    value = esewaId,
                    onValueChange = {
                        if (it.length <= 80) {
                            esewaId = it
                            validationError = null
                        }
                    },
                    label = { Text("eSewa ID *") },
                    placeholder = { Text("e.g. 98XXXXXXXX or email") },
                    singleLine = true,
                    enabled = !dailyLimitReached,
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_esewa_id_input")
                )
                OutlinedTextField(
                    value = esewaName,
                    onValueChange = {
                        if (it.length <= 80) {
                            esewaName = it
                            validationError = null
                        }
                    },
                    label = { Text("Account Holder Name *") },
                    placeholder = { Text("eSewa Account Holder Name") },
                    singleLine = true,
                    enabled = !dailyLimitReached,
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_esewa_name_input")
                )
                validationError?.let { msg ->
                    Surface(
                        color = CrimsonFire.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonFire,
                            modifier = Modifier
                                .padding(10.dp)
                                .testTag("withdraw_validation_error")
                        )
                    }
                }
                Text(
                    "Amount is held in escrow until Staff transfers to your eSewa Wallet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = when {
                        profile.isEffectivelyBanned() ->
                            "Banned accounts cannot request withdrawals. Contact Staff/Admin."
                        dailyLimitReached ->
                            "Daily withdrawal limit reached ($dailyLimit/$dailyLimit today). Try again tomorrow (NPT)."
                        profile.winningBalance < minWithdrawal ->
                            "You need at least ₹$minWithdrawal in Winning Cash to withdraw (available: ₹${profile.winningBalance})."
                        amount < minWithdrawal ->
                            "Minimum withdrawal is ₹$minWithdrawal."
                        amount > maxWithdrawal ->
                            "Maximum withdrawal is ₹$maxWithdrawal per request."
                        amount > profile.winningBalance ->
                            "Insufficient Winning Cash (available: ₹${profile.winningBalance})."
                        esewaId.trim().length < 4 ->
                            "Enter a valid eSewa ID (min 4 characters)."
                        esewaName.trim().length < 2 ->
                            "Enter the eSewa Account Holder Name (min 2 characters)."
                        else -> null
                    }
                    if (err != null) {
                        validationError = err
                    } else {
                        onSubmit(amount, esewaId, esewaName)
                    }
                },
                enabled = !isBusy && !dailyLimitReached,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                modifier = Modifier.testTag("submit_withdraw_button")
            ) {
                Text(if (dailyLimitReached) "Daily Limit Reached" else "Request Withdrawal", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
