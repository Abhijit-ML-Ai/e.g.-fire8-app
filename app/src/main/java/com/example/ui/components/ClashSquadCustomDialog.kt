package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.FreeFireWeapons
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NepalTimeHelper

private val NavyPanel = Color(0xFF141B2D)
private val NavyPanelDeep = Color(0xFF0E1320)
private val NavyBorder = Color(0xFF28334D)
private val GoldBright = Color(0xFFF7C932)

private data class CsMapOption(
    val name: String,
    @DrawableRes val imageRes: Int?
)

private val CS_MAP_OPTIONS = listOf(
    CsMapOption("Bermuda", R.drawable.map_bermuda_cs_1798425418581),
    CsMapOption("Purgatory", R.drawable.map_purgatory_cs_1798425418031),
    CsMapOption("Kalahari", R.drawable.map_kalahari_cs_1798425418454),
    CsMapOption("Alpine", R.drawable.map_alpine_cs_1798425418606),
    CsMapOption("NeXTerra", R.drawable.map_nexterra_cs_1798425418251),
    CsMapOption("Random", null)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateUserClashSquadDialog(
    availableCoins: Long,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        mapName: String,
        teamType: String,
        entryFee: Long,
        winningPrize: Long,
        maxSlots: Long,
        scheduledTimeText: String,
        rulesSummary: String,
        csRounds: Long,
        csDefaultCoin: Long,
        csLimitedAmmo: Boolean,
        csCharacterSkill: Boolean,
        csGunAttributes: Boolean,
        csFallDamage: Boolean,
        csAirdrop: Boolean,
        csAllGuns: Boolean,
        csAllowedGuns: List<String>,
        csHeadshotOnly: Boolean
    ) -> Unit
) {
    var teamType by remember { mutableStateOf("1V1") }
    val maxSlots = 2L
    var title by remember { mutableStateOf("Clash Squad 1v1") }
    var userEditedTitle by remember { mutableStateOf(false) }
    var mapName by remember { mutableStateOf("Bermuda") }
    var entryFeeText by remember { mutableStateOf("50") }
    var scheduleText by remember { mutableStateOf(NepalTimeHelper.currentNepalTimeFormatted()) }
    val rulesText = "Clash Squad custom room. Upload Booyah winning screenshot after match. No panel/hacks."

    var csRounds by remember { mutableLongStateOf(13L) }
    var csDefaultCoin by remember { mutableLongStateOf(1500L) }
    var unlimitedAmmo by remember { mutableStateOf(true) }
    var characterSkill by remember { mutableStateOf(true) }
    var gunAttributes by remember { mutableStateOf(false) }
    var fallDamage by remember { mutableStateOf(true) }
    var airdrop by remember { mutableStateOf(false) }
    var headshotOnly by remember { mutableStateOf(false) }

    var allGuns by remember { mutableStateOf(true) }
    var selectedCategories by remember { mutableStateOf(FreeFireWeapons.CATEGORY_MAP.keys.toSet()) }
    var selectedGuns by remember { mutableStateOf(FreeFireWeapons.ALL_GUNS.toSet()) }
    var showGunList by remember { mutableStateOf(false) }

    val entryFee = entryFeeText.toLongOrNull() ?: 0L
    val winPrize = Tournament.computeClashSquadWinnerPrize(entryFee, 20L)
    val hasSufficientCoins = availableCoins > 0L && entryFee >= 1L && availableCoins >= entryFee

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Surface(
            color = NavyPanelDeep,
            modifier = Modifier
                .fillMaxSize()
                .testTag("create_cs_custom_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top Bar matching mockup
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "Create Clash Squad Custom",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Gold Trophy Hosting Banner
                    Surface(
                        color = NavyPanel,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NavyBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Host Clash Squad",
                                tint = GoldBright,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Host your own Clash Squad room and invite players to join!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Team Format (1V1 • 2V2 • 3V3 • 4V4)
                    SectionGoldHeader("Team Format")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("1V1", "2V2", "3V3", "4V4").forEach { fmt ->
                            val selected = teamType == fmt
                            Surface(
                                color = if (selected) GoldBright.copy(alpha = 0.14f) else NavyPanel,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) GoldBright else NavyBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(48.dp)
                                    .clickable {
                                        val oldFmtLower = teamType.lowercase()
                                        val newFmtLower = fmt.lowercase()
                                        teamType = fmt
                                        val defaultTitle = "Clash Squad $newFmtLower"
                                        if (!userEditedTitle || title.isBlank()) {
                                            title = defaultTitle
                                            userEditedTitle = false
                                        } else if (title.contains(oldFmtLower, ignoreCase = true)) {
                                            title = title.replace(oldFmtLower, newFmtLower, ignoreCase = true)
                                        }
                                    }
                                    .testTag("cs_format_$fmt")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = fmt,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) GoldBright else Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Room Title
                    Text(
                        text = "Room Title",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { next ->
                            if (next.length <= 100) {
                                title = next
                                userEditedTitle = next.isNotBlank() && next != "Clash Squad ${teamType.lowercase()}"
                            }
                        },
                        placeholder = { Text("Enter room title...", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldBright,
                            unfocusedBorderColor = NavyBorder,
                            focusedContainerColor = NavyPanel,
                            unfocusedContainerColor = NavyPanel,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_cs_title_input")
                    )

                    // Select Map (3x2 panoramic thumbnail grid)
                    Text(
                        text = "Select Map",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CS_MAP_OPTIONS.chunked(3).forEach { rowMaps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowMaps.forEach { option ->
                                    MapThumbnailCard(
                                        option = option,
                                        selected = mapName == option.name,
                                        onClick = { mapName = option.name },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Round Option (directly under Select Map as requested)
                    SectionGoldHeader("Round Option")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(7L, 11L, 13L, 15L).forEach { rnd ->
                            val selected = csRounds == rnd
                            Surface(
                                color = if (selected) GoldBright.copy(alpha = 0.14f) else NavyPanel,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) GoldBright else NavyBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(44.dp)
                                    .clickable { csRounds = rnd }
                                    .testTag("cs_round_$rnd")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$rnd Rds",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) GoldBright else TextPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Default Coin compact row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Coin:",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        listOf(500L, 1500L, 3000L, 9999L).forEach { coin ->
                            val selected = csDefaultCoin == coin
                            FilterChip(
                                selected = selected,
                                onClick = { csDefaultCoin = coin },
                                label = { Text(coin.toString(), style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldBright.copy(alpha = 0.2f),
                                    selectedLabelColor = GoldBright
                                )
                            )
                        }
                    }

                    // Custom Room Settings (2-column sleek panel with Headshot Only ON/OFF)
                    SectionGoldHeader("Custom Room Settings")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = NavyPanel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NavyBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CompactGoldSwitch("Unlimited Ammo", unlimitedAmmo) { unlimitedAmmo = it }
                                CompactGoldSwitch("Character Skill", characterSkill) { characterSkill = it }
                                CompactGoldSwitch("Gun Attributes", gunAttributes) { gunAttributes = it }
                            }
                        }
                        Surface(
                            color = NavyPanel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NavyBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CompactGoldSwitch("Fall Damage", fallDamage) { fallDamage = it }
                                CompactGoldSwitch("Airdrop", airdrop) { airdrop = it }
                                CompactGoldSwitch(
                                    label = "Headshot Only",
                                    checked = headshotOnly,
                                    testTag = "cs_headshot_switch"
                                ) { headshotOnly = it }
                            }
                        }
                    }

                    // Allowed Guns (All Guns + AR, SMG, Shotgun, Sniper, Pistol, Melee)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Allowed Guns",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (allGuns) "All (${FreeFireWeapons.ALL_GUNS.size})" else "${selectedGuns.size} selected",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright
                        )
                    }

                    // Prominent All Guns toggle chip
                    GunCategoryPill(
                        label = "All Guns",
                        icon = Icons.Default.SportsEsports,
                        selected = allGuns,
                        onClick = {
                            allGuns = true
                            selectedCategories = FreeFireWeapons.CATEGORY_MAP.keys.toSet()
                            selectedGuns = FreeFireWeapons.ALL_GUNS.toSet()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cs_guns_all")
                    )

                    // 3x2 Category grid matching mockup
                    val categoryEntries = listOf(
                        Triple("AR", Icons.Default.TrackChanges, FreeFireWeapons.AR_GUNS),
                        Triple("SMG", Icons.Default.Adjust, FreeFireWeapons.SMG_GUNS),
                        Triple("Shotgun", Icons.Default.GpsFixed, FreeFireWeapons.SHOTGUN_GUNS),
                        Triple("Sniper", Icons.Default.MyLocation, FreeFireWeapons.SNIPER_GUNS),
                        Triple("Pistol", Icons.Default.TrackChanges, FreeFireWeapons.PISTOL_GUNS),
                        Triple("Melee", Icons.Default.Hardware, FreeFireWeapons.MELEE_UTILITY)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        categoryEntries.chunked(3).forEach { rowCats ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowCats.forEach { (catName, icon, weapons) ->
                                    val catSelected = allGuns || selectedCategories.contains(catName)
                                    GunCategoryPill(
                                        label = catName,
                                        icon = icon,
                                        selected = catSelected,
                                        onClick = {
                                            val updatedCats = if (allGuns) {
                                                // Tapping a category from All Guns narrows right to it for fast one-tap pick
                                                setOf(catName)
                                            } else {
                                                selectedCategories.toMutableSet().apply {
                                                    if (contains(catName) && size > 1) remove(catName) else add(catName)
                                                }
                                            }
                                            selectedCategories = updatedCats
                                            allGuns = updatedCats.size == FreeFireWeapons.CATEGORY_MAP.size
                                            selectedGuns = updatedCats.flatMap { FreeFireWeapons.CATEGORY_MAP[it].orEmpty() }.toSet()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("cs_gun_cat_$catName")
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = if (showGunList) GoldBright.copy(alpha = 0.22f) else TacticalCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (showGunList) GoldBright else TacticalCyan.copy(alpha = 0.85f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clickable { showGunList = !showGunList }
                            .testTag("cs_pick_individual_guns_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Pick Individual Guns",
                                tint = if (showGunList) GoldBright else TacticalCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (showGunList) {
                                    "Hide Individual Guns (${if (allGuns) "All" else selectedGuns.size})"
                                } else {
                                    "Pick Individual Guns"
                                },
                                color = if (showGunList) GoldBright else TacticalCyan,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (showGunList) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = if (showGunList) GoldBright else TacticalCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (showGunList) {
                        Surface(
                            color = NavyPanel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FlowRow(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FreeFireWeapons.ALL_GUNS.forEach { gun ->
                                    val isSelected = allGuns || selectedGuns.contains(gun)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            val updated = if (allGuns) {
                                                FreeFireWeapons.ALL_GUNS.toMutableSet().apply { remove(gun) }
                                            } else {
                                                selectedGuns.toMutableSet().apply {
                                                    if (contains(gun)) remove(gun) else add(gun)
                                                }
                                            }
                                            allGuns = updated.size == FreeFireWeapons.ALL_GUNS.size
                                            selectedGuns = updated
                                            selectedCategories = FreeFireWeapons.CATEGORY_MAP.entries
                                                .filter { (_, list) -> list.any { updated.contains(it) } }
                                                .map { it.key }
                                                .toSet()
                                        },
                                        label = {
                                            Text(
                                                text = gun,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = NavyPanelDeep,
                                            labelColor = TextSecondary,
                                            selectedContainerColor = GoldBright.copy(alpha = 0.24f),
                                            selectedLabelColor = GoldBright
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelected,
                                            borderColor = NavyBorder,
                                            selectedBorderColor = GoldBright,
                                            selectedBorderWidth = 1.5.dp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Entry Fee, Wallet Notice & Nepal Match Time
                    Surface(
                        color = NavyPanel,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            (if (hasSufficientCoins) EmeraldWin else CrimsonFire).copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = entryFeeText,
                                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 5) entryFeeText = it },
                                    label = { Text("Entry Fee ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("user_cs_entry_input")
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Winner Prize", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(
                                        text = "₹$winPrize",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = EmeraldWin,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    val platformFee = Tournament.computeClashSquadCommission(entryFee, 20L)
                                    if (entryFee >= 1L) {
                                        Text(
                                            text = "Platform fee: ₹$platformFee",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            modifier = Modifier.testTag("cs_platform_fee_label")
                                        )
                                    }
                                }
                            }
                            Text(
                                text = when {
                                    availableCoins <= 0L -> "Wallet: ₹0 • Deposit coins first to host a room"
                                    entryFee < 1L -> "Minimum Entry ₹1 required (coins auto-deduct on create)"
                                    availableCoins < entryFee -> "Insufficient balance (₹$availableCoins) for ₹$entryFee entry"
                                    else -> "Wallet: ₹$availableCoins • Auto-deducts ₹$entryFee (Slot #1) • Auto-closes in 10m if no joiner"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasSufficientCoins) EmeraldWin else CrimsonFire
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = scheduleText,
                                    onValueChange = { if (it.length <= 80) scheduleText = it },
                                    label = { Text("Match Time (Nepal NPT)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cs_match_time_input")
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { scheduleText = NepalTimeHelper.currentNepalTimeFormatted() },
                                    label = { Text("Now") },
                                    modifier = Modifier.testTag("cs_match_time_now_chip")
                                )
                            }
                        }
                    }

                    // Inline Cancel / Create Row (always cleanly visible above system 3-button navigation bar)
                    val createEnabled = title.trim().length >= 3 && hasSufficientCoins && (allGuns || selectedGuns.isNotEmpty())
                    val disabledReason = when {
                        title.trim().length < 3 -> "Enter a room title (at least 3 characters)"
                        availableCoins <= 0L -> "Deposit coins to create a Clash Squad room"
                        entryFee < 1L -> "Enter a valid entry fee (min ₹1)"
                        availableCoins < entryFee -> "Insufficient balance (₹$availableCoins) for ₹$entryFee entry"
                        !allGuns && selectedGuns.isEmpty() -> "Select at least one gun"
                        else -> null
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!createEnabled && disabledReason != null) {
                            Text(
                                text = disabledReason,
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonFire
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, NavyBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = NavyPanel,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Text("Cancel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    val finalGuns = if (allGuns || selectedGuns.isEmpty()) {
                                        FreeFireWeapons.ALL_GUNS
                                    } else {
                                        FreeFireWeapons.ALL_GUNS.filter { selectedGuns.contains(it) }
                                    }
                                    onCreate(
                                        title,
                                        mapName,
                                        teamType,
                                        entryFee,
                                        winPrize,
                                        maxSlots,
                                        scheduleText,
                                        rulesText,
                                        csRounds,
                                        csDefaultCoin,
                                        !unlimitedAmmo,
                                        characterSkill,
                                        gunAttributes,
                                        fallDamage,
                                        airdrop,
                                        allGuns || selectedGuns.size == FreeFireWeapons.ALL_GUNS.size,
                                        finalGuns,
                                        headshotOnly
                                    )
                                },
                                enabled = createEnabled,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = ObsidianBg,
                                    disabledContainerColor = BorderSteel,
                                    disabledContentColor = TextMuted
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("submit_user_cs_room_button")
                            ) {
                                Text(
                                    text = "Create",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Generous scroll breathing room so buttons never sit behind 3-button nav bars
                    Spacer(Modifier.height(64.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionGoldHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = GoldBright,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.3.sp
    )
}

@Composable
private fun MapThumbnailCard(
    option: CsMapOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NavyPanel,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) GoldBright else NavyBorder),
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("cs_map_${option.name}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (option.imageRes != null) {
                Image(
                    painter = painterResource(id = option.imageRes),
                    contentDescription = option.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.45f to Color.Black.copy(alpha = 0.15f),
                                    1f to Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Random map",
                    tint = if (selected) GoldBright else Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.Center)
                        .padding(bottom = 12.dp)
                )
            }
            Text(
                text = option.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) GoldBright else Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

@Composable
private fun CompactGoldSwitch(
    label: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = GoldBright,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = NavyBorder,
                uncheckedBorderColor = NavyBorder
            ),
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun GunCategoryPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) GoldBright.copy(alpha = 0.14f) else NavyPanel,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) GoldBright else NavyBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) GoldBright else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) GoldBright else Color.White,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClashSquadSettingsCard(tournament: Tournament) {
    Surface(
        color = CarbonSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Clash Squad Custom Settings", style = MaterialTheme.typography.titleSmall, color = TacticalCyan)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SettingPill("${tournament.csRounds} Rounds", SolarGold)
                SettingPill("Coin ${tournament.csDefaultCoin}", SolarAmber)
                SettingPill(if (!tournament.csLimitedAmmo) "Unlimited Ammo" else "Limited Ammo", EmeraldWin)
                SettingPill(if (tournament.csHeadshotOnly) "Headshot: ON" else "Headshot: OFF", if (tournament.csHeadshotOnly) CrimsonFire else TextSecondary)
                SettingPill(if (tournament.csCharacterSkill) "Skill: ON" else "Skill: OFF", TextPrimary)
                SettingPill(if (tournament.csGunAttributes) "Attributes: ON" else "Attributes: OFF", TextPrimary)
                SettingPill(if (tournament.csFallDamage) "Fall Dmg: ON" else "Fall Dmg: OFF", TextSecondary)
                SettingPill(if (tournament.csAirdrop) "Airdrop: ON" else "Airdrop: OFF", TextSecondary)
            }
            val guns = tournament.effectiveAllowedGuns
            Text(
                text = if (tournament.csAllGuns || guns.size >= FreeFireWeapons.ALL_GUNS.size) {
                    "Allowed Guns: All ${FreeFireWeapons.ALL_GUNS.size} Guns & Utilities (${guns.take(8).joinToString(", ")}...)"
                } else {
                    "Allowed Guns (${guns.size}): ${guns.joinToString(", ")}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SettingPill(text: String, color: Color) {
    Surface(
        color = ObsidianBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CreatorRoomCredentialsDialog(
    tournament: Tournament,
    existingCreds: RoomCredentials?,
    onDismiss: () -> Unit,
    onSave: (roomId: String, pass: String, note: String, reveal: Boolean) -> Unit
) {
    var roomId by remember(existingCreds) { mutableStateOf(existingCreds?.roomId ?: "") }
    var pass by remember(existingCreds) { mutableStateOf(existingCreds?.roomPassword ?: "") }
    var note by remember(existingCreds) { mutableStateOf(existingCreds?.note ?: "Join 10 mins before start") }
    var reveal by remember(tournament.roomRevealed) { mutableStateOf(true) }
    val opponentJoined = !tournament.isUserCreated || tournament.joinedCount >= 2L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Host: Publish Room ID & Pass", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "As the room creator (Host), share Room ID & Password to go LIVE.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalCyan
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tournament.title, style = MaterialTheme.typography.titleSmall, color = SolarAmber)
                if (!opponentJoined) {
                    Surface(
                        color = CrimsonFire.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrimsonFire.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Wait for a random player to join first (${tournament.joinedCount}/${tournament.maxSlots}). Once someone joins, ID/Password unlocks and a fresh 10-min timer starts.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonFire,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = roomId,
                    onValueChange = { roomId = it },
                    label = { Text("Custom Room ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Room Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Host Note") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reveal to Joined Players", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(
                        checked = reveal && opponentJoined,
                        onCheckedChange = { if (opponentJoined) reveal = it },
                        enabled = opponentJoined
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(roomId, pass, note, reveal && opponentJoined) },
                enabled = opponentJoined && roomId.isNotBlank() && pass.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg)
            ) {
                Text(if (opponentJoined) "Publish & Go LIVE" else "Waiting Joiner", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
