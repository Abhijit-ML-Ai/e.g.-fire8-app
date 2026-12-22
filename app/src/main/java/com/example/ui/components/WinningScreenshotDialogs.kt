package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.Registration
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

@Composable
fun WinningScreenshotUploadDialog(
    tournamentTitle: String,
    existingRegistration: Registration?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSubmit: (victoryScreenshotBase64: String, historyScreenshotBase64: String, note: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var victoryBase64 by remember(existingRegistration?.id) {
        mutableStateOf(existingRegistration?.winningScreenshotBase64 ?: "")
    }
    var historyBase64 by remember(existingRegistration?.id) {
        mutableStateOf(existingRegistration?.historyScreenshotBase64 ?: "")
    }
    var note by remember(existingRegistration?.id) {
        mutableStateOf(existingRegistration?.screenshotNote ?: "")
    }
    var isEncodingVictory by remember { mutableStateOf(false) }
    var isEncodingHistory by remember { mutableStateOf(false) }
    val victoryBitmap = remember(victoryBase64) { decodeQrBase64(victoryBase64) }
    val historyBitmap = remember(historyBase64) { decodeQrBase64(historyBase64) }
    val bothUploaded = victoryBase64.isNotBlank() && historyBase64.isNotBlank() && !isEncodingVictory && !isEncodingHistory

    val victoryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncodingVictory = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeScreenshotUriToBase64(context, uri)
                }
                isEncodingVictory = false
                if (encoded != null) {
                    victoryBase64 = encoded
                } else {
                    onShowMessage("Could not process Proof 1 screenshot. Try a standard phone screenshot.")
                }
            }
        }
    }

    val historyPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncodingHistory = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeScreenshotUriToBase64(context, uri)
                }
                isEncodingHistory = false
                if (encoded != null) {
                    historyBase64 = encoded
                } else {
                    onShowMessage("Could not process Proof 2 screenshot. Try a standard phone screenshot.")
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("I Won the Match • Upload 2 Proofs", style = MaterialTheme.typography.headlineSmall)
                Text(tournamentTitle, style = MaterialTheme.typography.bodySmall, color = SolarAmber)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Upload BOTH screenshots below: (1) In-Game Victory Scoreboard and (2) Game History BOOYAH! screen. If opponent clicks 'I Lost', you are paid automatically & the room closes!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Fake Screenshot & Two-Sided Dispute Penalty Warning
                Surface(
                    color = CrimsonFire.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = "Fake Screenshot & Dispute Warning",
                            tint = CrimsonFire,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "WARNING: If BOTH players submit 'I Won' or any screenshot is fake/edited/wrong, Admin will inspect both players' screenshots in Admin Panel -> Fake winner gets Permanent BAN + Penalty MINUS from wallet!",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonFire
                        )
                    }
                }

                // PROOF 1: In-Game Victory Scoreboard
                ProofSlotCard(
                    stepTitle = "Proof 1: In-Game Victory Scoreboard",
                    exampleResId = R.drawable.proof_example_victory,
                    exampleCaption = "Example: Post-match VICTORY screen",
                    selectedBitmap = victoryBitmap,
                    buttonLabel = when {
                        isEncodingVictory -> "Processing HD Proof 1..."
                        victoryBitmap != null -> "Change Screenshot 1 (HD)"
                        else -> "Upload Screenshot 1 (In-Game HD)"
                    },
                    buttonTag = "pick_winning_screenshot_button",
                    isBusy = isBusy || isEncodingVictory,
                    isVictory = true,
                    onPick = {
                        victoryPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )

                // PROOF 2: Game History BOOYAH! Screen
                ProofSlotCard(
                    stepTitle = "Proof 2: Game History (After Match)",
                    exampleResId = R.drawable.proof_example_history,
                    exampleCaption = "Example: Profile -> History -> BOOYAH!",
                    selectedBitmap = historyBitmap,
                    buttonLabel = when {
                        isEncodingHistory -> "Processing HD Proof 2..."
                        historyBitmap != null -> "Change Screenshot 2 (HD)"
                        else -> "Upload Screenshot 2 (History HD)"
                    },
                    buttonTag = "pick_history_screenshot_button",
                    isBusy = isBusy || isEncodingHistory,
                    isVictory = false,
                    onPick = {
                        historyPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 200) note = it },
                    label = { Text("Winner Note (Optional)") },
                    placeholder = { Text("e.g. Booyah 4-0 victory • Slot #${existingRegistration?.slotNumber ?: 1}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Status Indicator before Submit appears
                Surface(
                    color = (if (bothUploaded) EmeraldWin else SolarAmber).copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, (if (bothUploaded) EmeraldWin else SolarAmber).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (bothUploaded) {
                            "Ready — tap Submit below."
                        } else {
                            "Proof 1: ${if (victoryBase64.isNotBlank()) "✓" else "Required"} • Proof 2: ${if (historyBase64.isNotBlank()) "✓" else "Required"} — Upload both to unlock Submit."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (bothUploaded) EmeraldWin else SolarAmber,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            AnimatedVisibility(visible = bothUploaded) {
                Button(
                    onClick = { onSubmit(victoryBase64, historyBase64, note) },
                    enabled = !isBusy && bothUploaded,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                    modifier = Modifier.testTag("submit_winning_screenshot_button")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Submit", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ProofSlotCard(
    stepTitle: String,
    exampleResId: Int,
    exampleCaption: String,
    selectedBitmap: ImageBitmap?,
    buttonLabel: String,
    buttonTag: String,
    isBusy: Boolean,
    isVictory: Boolean,
    onPick: () -> Unit
) {
    val uploaded = selectedBitmap != null
    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (uploaded) EmeraldWin.copy(alpha = 0.7f) else BorderSteel),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isVictory) Icons.Default.EmojiEvents else Icons.Default.History,
                        contentDescription = null,
                        tint = if (uploaded) EmeraldWin else SolarGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stepTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (uploaded) EmeraldWin else TextPrimary
                    )
                }
                if (uploaded) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Uploaded", tint = EmeraldWin, modifier = Modifier.size(16.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Image(
                        painter = painterResource(id = exampleResId),
                        contentDescription = exampleCaption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(exampleCaption, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }

                Surface(
                    color = ObsidianBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (uploaded) EmeraldWin.copy(alpha = 0.6f) else BorderSteel),
                    modifier = Modifier
                        .weight(1f)
                        .height(92.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedBitmap != null) {
                            Image(
                                bitmap = selectedBitmap,
                                contentDescription = stepTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        } else {
                            Text(
                                text = "Not uploaded yet",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onPick,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uploaded) EmeraldWin.copy(alpha = 0.16f) else TacticalCyan.copy(alpha = 0.18f),
                    contentColor = if (uploaded) EmeraldWin else TacticalCyan
                ),
                border = BorderStroke(1.dp, (if (uploaded) EmeraldWin else TacticalCyan).copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(buttonTag)
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun WinningScreenshotViewerDialog(
    registration: Registration,
    winningPrize: Long = 0L,
    onCreditFullPrize: (() -> Unit)? = null,
    onPenalizeFakeProof: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val victoryBitmap = remember(registration.winningScreenshotBase64) {
        decodeQrBase64(registration.winningScreenshotBase64)
    }
    val historyBitmap = remember(registration.historyScreenshotBase64) {
        decodeQrBase64(registration.historyScreenshotBase64)
    }
    var zoomedProof by remember { mutableStateOf<Pair<String, ImageBitmap>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Winner Proof Verification (Tap to Zoom)", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "#${registration.slotNumber} ${registration.inGameName} • UID ${registration.ffUid}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarAmber
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Tap any screenshot below to open full-screen Zoom-In check (pinch, drag, or +/- up to 5x) to spot fake/edited details.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                Text("1. In-Game Victory Scoreboard", style = MaterialTheme.typography.labelMedium, color = TacticalCyan)
                if (victoryBitmap != null) {
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clickable {
                                zoomedProof = "Proof 1 • In-Game Victory (${registration.inGameName})" to victoryBitmap
                            }
                            .testTag("zoom_victory_proof_${registration.userId}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = victoryBitmap,
                                contentDescription = "Player Victory Scoreboard Screenshot (Tap to zoom)",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.ZoomIn, null, tint = TacticalCyan, modifier = Modifier.size(14.dp))
                                    Text("Tap to Zoom", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                                }
                            }
                        }
                    }
                } else {
                    Text("Not uploaded yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }

                Text("2. Game History BOOYAH! Screen", style = MaterialTheme.typography.labelMedium, color = TacticalCyan)
                if (historyBitmap != null) {
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clickable {
                                zoomedProof = "Proof 2 • Game History (${registration.inGameName})" to historyBitmap
                            }
                            .testTag("zoom_history_proof_${registration.userId}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = historyBitmap,
                                contentDescription = "Player Game History Screenshot (Tap to zoom)",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.ZoomIn, null, tint = TacticalCyan, modifier = Modifier.size(14.dp))
                                    Text("Tap to Zoom", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                                }
                            }
                        }
                    }
                } else {
                    Text("Not uploaded yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }

                if (registration.screenshotNote.isNotBlank()) {
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderSteel),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Player Note", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                            Text(registration.screenshotNote, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }

                if (!registration.settled && onCreditFullPrize != null && winningPrize > 0L) {
                    Button(
                        onClick = onCreditFullPrize,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.EmojiEvents, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Approve & Pay Winner ₹$winningPrize", fontWeight = FontWeight.Bold)
                    }
                }

                if (onPenalizeFakeProof != null) {
                    Button(
                        onClick = onPenalizeFakeProof,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonFire.copy(alpha = 0.2f),
                            contentColor = CrimsonFire
                        ),
                        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Block, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fake Screenshot: Ban & Minus Wallet", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )

    zoomedProof?.let { (label, bmp) ->
        ZoomableProofDialog(
            title = label,
            subtitle = "#${registration.slotNumber} ${registration.inGameName} • FF UID: ${registration.ffUid}",
            bitmap = bmp,
            onDismiss = { zoomedProof = null }
        )
    }
}

@Composable
fun ZoomableProofDialog(
    title: String,
    subtitle: String,
    bitmap: ImageBitmap,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianBg,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar with Title, Zoom % badge, and 48dp Close IconButton
                Surface(
                    color = CarbonSurface,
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
                            Text(title, style = MaterialTheme.typography.titleMedium, color = TacticalCyan)
                            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                        }
                        Surface(
                            color = SlateCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${(scale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = TacticalCyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_zoom_proof_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Zoom View", tint = TextPrimary)
                        }
                    }
                }

                // Interactive Pinch / Drag / Double-tap Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ObsidianBg)
                        .clipToBounds()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        scale = 2.5f
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                if (nextScale <= 1.02f) {
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    val maxX = size.width * (nextScale - 1f) * 0.5f
                                    val maxY = size.height * (nextScale - 1f) * 0.5f
                                    offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                                    offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )
                }

                // Bottom Zoom Controls (48.dp+ touch targets)
                Surface(
                    color = CarbonSurface,
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    val next = (scale - 0.5f).coerceIn(1f, 5f)
                                    scale = next
                                    if (next <= 1.02f) {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                },
                                enabled = scale > 1.05f,
                                colors = ButtonDefaults.buttonColors(containerColor = SlateCard, contentColor = TextPrimary),
                                modifier = Modifier.testTag("zoom_out_button")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Zoom Out")
                            }
                            IconButton(
                                onClick = {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                },
                                modifier = Modifier.testTag("zoom_reset_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset Zoom 1x", tint = SolarAmber)
                            }
                            Button(
                                onClick = { scale = (scale + 0.75f).coerceIn(1f, 5f) },
                                enabled = scale < 4.95f,
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                                modifier = Modifier.testTag("zoom_in_button")
                            ) {
                                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Zoom In", fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = "Pinch or double-tap image to zoom • Drag to inspect IGN, Score, Date & Booyah details",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmMatchLossDialog(
    tournamentTitle: String,
    winningPrize: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmLoss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Confirm: I Lost the Match", style = MaterialTheme.typography.headlineSmall, color = CrimsonFire)
                Text(tournamentTitle, style = MaterialTheme.typography.bodySmall, color = SolarAmber)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Only tap Confirm after your custom match finishes and the other player won fairly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                Surface(
                    color = CrimsonFire.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = "Auto-Payout Warning",
                            tint = CrimsonFire,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "AUTO-PAYOUT WARNING: Confirming 'I Lost' automatically credits the ₹$winningPrize winning prize to the opponent who uploads 2 valid winning screenshots and deletes this custom room (no staff check needed). If a loser falsely taps 'I Won', Admin check triggers a 24h Temp Ban (1st time), Permanent BAN (2nd time) & Wallet Deduction!",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonFire
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmLoss,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire, contentColor = TextPrimary),
                modifier = Modifier.testTag("confirm_match_loss_button")
            ) {
                Text("Confirm I Lost", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun FakeProofPenaltyDialog(
    registration: Registration,
    availableBalance: Long,
    defaultPenalty: Long,
    targetStrikes: Long = 0L,
    autoWinnerName: String? = null,
    autoWinnerPrize: Long = 0L,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmBanAndDeduct: (amount: Long, reason: String) -> Unit
) {
    var penaltyText by remember(registration.id) { mutableStateOf(defaultPenalty.toString()) }
    var reasonText by remember(registration.id) {
        mutableStateOf("Fake Victory claim / edited screenshot submitted in disputed match")
    }
    val amount = penaltyText.toLongOrNull() ?: 0L
    val willBePermanent = targetStrikes >= 1L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Reject Fake Claim: Ban & Minus", style = MaterialTheme.typography.headlineSmall, color = CrimsonFire)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Player: ${registration.inGameName} (UID ${registration.ffUid})\nCurrent Wallet Total: ₹$availableBalance • Past Strikes: $targetStrikes/2",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Surface(
                    color = (if (willBePermanent) CrimsonFire else WarningYellow).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, (if (willBePermanent) CrimsonFire else WarningYellow).copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (willBePermanent) {
                            "2ND OFFENSE -> PERMANENT BAN + Wallet Deduction (Strike ${targetStrikes + 1}/2)."
                        } else {
                            "1ST OFFENSE -> 24-Hour TEMPORARY BAN + Wallet Deduction (Strike 1/2). Next fake claim = Permanent Ban."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (willBePermanent) CrimsonFire else WarningYellow,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (!autoWinnerName.isNullOrBlank() && autoWinnerPrize > 0L) {
                    Surface(
                        color = EmeraldWin.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Confirming also distributes ₹$autoWinnerPrize Winner Prize to $autoWinnerName and automatically deletes this custom room.",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldWin,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = penaltyText,
                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 6) penaltyText = it },
                    label = { Text("Penalty Minus Amount ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fake_penalty_amount_input")
                )
                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { if (it.length <= 200) reasonText = it },
                    label = { Text("Ban & Warning Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmBanAndDeduct(amount, reasonText) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonFire, contentColor = TextPrimary),
                modifier = Modifier.testTag("confirm_fake_ban_button")
            ) {
                Text(
                    if (willBePermanent) "Perm Ban & Minus ₹$amount" else "Temp Ban 24h & Minus ₹$amount",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
