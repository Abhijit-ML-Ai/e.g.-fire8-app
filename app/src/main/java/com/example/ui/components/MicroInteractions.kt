package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 1. Search Expand — smooth spring-expanding search pill
@Composable
fun ExpandableSearchBar(
    query: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search rooms, map, host...",
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val cornerRadius by animateDpAsState(
        targetValue = if (expanded) 14.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "searchCorner"
    )

    LaunchedEffect(expanded) {
        if (expanded) {
            delay(100L)
            runCatching { focusRequester.requestFocus() }
        } else {
            focusManager.clearFocus()
        }
    }

    AnimatedContent(
        targetState = expanded,
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(
                initialScale = 0.92f,
                transformOrigin = TransformOrigin(1f, 0.5f),
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
            )) togetherWith (fadeOut(tween(140)) + scaleOut(
                targetScale = 0.92f,
                transformOrigin = TransformOrigin(1f, 0.5f)
            ))
        },
        modifier = modifier,
        label = "searchExpand"
    ) { isOpen ->
        if (!isOpen) {
            Surface(
                onClick = { onExpandedChange(true) },
                color = SlateCard,
                border = BorderStroke(
                    1.dp,
                    if (query.isNotBlank()) SolarAmber.copy(alpha = 0.75f) else BorderSteel
                ),
                shape = RoundedCornerShape(cornerRadius),
                modifier = Modifier.testTag("arena_search_button")
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search rooms",
                        tint = if (query.isNotBlank()) SolarAmber else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            Surface(
                color = ElevatedSlate,
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.75f)),
                shape = RoundedCornerShape(cornerRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = SolarAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                            cursorBrush = SolidColor(SolarAmber),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("arena_search_input")
                        )
                    }
                    IconButton(
                        onClick = {
                            onQueryChange("")
                            onExpandedChange(false)
                        },
                        modifier = Modifier.testTag("arena_search_close")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close search",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// 2. Skeleton Handoff — smooth shimmer placeholder cards while tournaments load
@Composable
fun ArenaTournamentSkeletonList(
    count: Int = 3,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "skeletonShimmer")
    val shimmerOffset by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            CarbonSurface,
            ElevatedSlate,
            BorderSteel.copy(alpha = 0.65f),
            ElevatedSlate,
            CarbonSurface
        ),
        start = Offset(shimmerOffset, 0f),
        end = Offset(shimmerOffset + 320f, 180f)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("arena_skeleton_loader"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            Surface(
                color = SlateCard,
                border = BorderStroke(1.dp, BorderSteel.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .background(brush)
                    )
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(brush)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(brush)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(brush)
                            )
                        }
                    }
                }
            }
        }
    }
}

// 3. Tab Pill Glide — sliding spring indicator across segmented tabs
data class GlidingTabItem(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String
)

@Composable
fun GlidingModeTabBar(
    items: List<GlidingTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccent = items.getOrNull(selectedIndex)?.accent ?: SolarAmber
    Surface(
        color = CarbonSurface,
        border = BorderStroke(1.dp, BorderSteel),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .height(44.dp)
        ) {
            val count = items.size.coerceAtLeast(1)
            val tabWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex.coerceIn(0, count - 1),
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "tabPillOffset"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(activeAccent)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val tint = if (isSelected) ObsidianBg else item.accent
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(index) }
                            )
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = tint,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// 4. Toggle Squash — springy squash-and-stretch toggle switch
@Composable
fun SquashToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checkedTrackColor: Color = SolarAmber,
    uncheckedTrackColor: Color = BorderSteel,
    checkedThumbColor: Color = ObsidianBg,
    uncheckedThumbColor: Color = TextPrimary,
    contentDescriptionText: String = "Toggle"
) {
    val haptic = LocalHapticFeedback.current
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "squashThumbProgress"
    )
    val squashX = remember { Animatable(1f) }
    val squashY = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(checked) {
        scope.launch {
            squashX.snapTo(1.32f)
            squashX.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
        scope.launch {
            squashY.snapTo(0.76f)
            squashY.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                role = Role.Switch
                contentDescription = contentDescriptionText
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        val trackColor = androidx.compose.ui.graphics.lerp(uncheckedTrackColor, checkedTrackColor, thumbProgress.coerceIn(0f, 1f))
        val thumbColor = androidx.compose.ui.graphics.lerp(uncheckedThumbColor, checkedThumbColor, thumbProgress.coerceIn(0f, 1f))
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset((thumbProgress * 22.dp.toPx()).roundToInt(), 0) }
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = squashX.value
                        scaleY = squashY.value
                    }
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

// 5. Origin-Aware Menu — floating popup scaling cleanly from its trigger corner
data class OriginMenuAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color = TextPrimary,
    val badge: String? = null,
    val testTag: String? = null,
    val onClick: () -> Unit
)

@Composable
fun OriginAwareMenuButton(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    actions: List<OriginMenuAction>,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    Box(modifier = modifier) {
        Box {
            Surface(
                onClick = { onExpandedChange(!expanded) },
                color = SlateCard,
                border = BorderStroke(
                    1.dp,
                    if (expanded || badgeCount > 0) SolarAmber.copy(alpha = 0.7f) else BorderSteel
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("arena_origin_menu_button")
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Quick actions menu",
                        tint = if (expanded || badgeCount > 0) SolarAmber else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (badgeCount > 0 && !expanded) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(CrimsonFire)
                )
            }
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, 145),
                onDismissRequest = { onExpandedChange(false) },
                properties = PopupProperties(focusable = true)
            ) {
                AnimatedVisibility(
                    visible = true,
                    enter = scaleIn(
                        initialScale = 0.65f,
                        transformOrigin = TransformOrigin(1f, 0f),
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(150)),
                    exit = scaleOut(
                        targetScale = 0.75f,
                        transformOrigin = TransformOrigin(1f, 0f),
                        animationSpec = tween(120)
                    ) + fadeOut(tween(100))
                ) {
                    Surface(
                        color = ElevatedSlate,
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 10.dp,
                        modifier = Modifier.widthIn(min = 210.dp, max = 260.dp)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            actions.forEach { action ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onExpandedChange(false)
                                            action.onClick()
                                        }
                                        .then(
                                            if (action.testTag != null) Modifier.testTag(action.testTag) else Modifier
                                        )
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.label,
                                        tint = action.tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!action.badge.isNullOrBlank()) {
                                        Surface(
                                            color = action.tint.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = action.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = action.tint,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 6. Magnetic Button — gentle spring pull & press scale toward finger position
fun Modifier.magneticPress(maxOffsetPx: Float = 9f): Modifier = composed {
    var pullX by remember { mutableFloatStateOf(0f) }
    var pullY by remember { mutableFloatStateOf(0f) }
    var pressed by remember { mutableStateOf(false) }

    val animX by animateFloatAsState(
        targetValue = pullX,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "magX"
    )
    val animY by animateFloatAsState(
        targetValue = pullY,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "magY"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "magScale"
    )

    this
        .graphicsLayer {
            translationX = animX
            translationY = animY
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pressed = true
                val cx = size.width / 2f
                val cy = size.height / 2f
                if (cx > 0f && cy > 0f) {
                    pullX = ((down.position.x - cx) / cx).coerceIn(-1f, 1f) * maxOffsetPx
                    pullY = ((down.position.y - cy) / cy).coerceIn(-1f, 1f) * maxOffsetPx
                }
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) break
                    if (cx > 0f && cy > 0f) {
                        pullX = ((change.position.x - cx) / cx).coerceIn(-1f, 1f) * maxOffsetPx
                        pullY = ((change.position.y - cy) / cy).coerceIn(-1f, 1f) * maxOffsetPx
                    }
                }
                pressed = false
                pullX = 0f
                pullY = 0f
            }
        }
}

// 7. Button to Progress — morphs pill label into spinner or check icon
enum class MorphButtonState { IDLE, LOADING, SUCCESS }

@Composable
fun ProgressMorphButton(
    text: String,
    state: MorphButtonState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = SolarAmber,
    contentColor: Color = ObsidianBg,
    enabled: Boolean = true,
    height: Dp = 44.dp
) {
    val targetBg = when (state) {
        MorphButtonState.SUCCESS -> EmeraldWin
        else -> if (enabled) containerColor else BorderSteel
    }
    Surface(
        onClick = { if (enabled && state == MorphButtonState.IDLE) onClick() },
        enabled = enabled && state == MorphButtonState.IDLE,
        color = targetBg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
            .height(height)
            .magneticPress(6f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = if (state == MorphButtonState.IDLE) 16.dp else 10.dp)
        ) {
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.75f)) togetherWith
                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.75f))
                },
                label = "btnProgressMorph"
            ) { s ->
                when (s) {
                    MorphButtonState.IDLE -> Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) contentColor else TextMuted,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MorphButtonState.LOADING -> CircularProgressIndicator(
                        color = contentColor,
                        strokeWidth = 2.4.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    MorphButtonState.SUCCESS -> Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Done",
                        tint = ObsidianBg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// 8. Velocity Tilt — subtle 3D perspective card tilt driven by drag velocity
fun Modifier.velocityTilt(maxTiltDegrees: Float = 4.5f): Modifier = composed {
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    val animTiltX by animateFloatAsState(
        targetValue = tiltX,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "tiltX"
    )
    val animTiltY by animateFloatAsState(
        targetValue = tiltY,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "tiltY"
    )

    this
        .graphicsLayer {
            rotationX = animTiltX
            rotationY = animTiltY
            cameraDistance = 12f * density
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val cx = (size.width / 2f).coerceAtLeast(1f)
                val cy = (size.height / 2f).coerceAtLeast(1f)
                tiltY = ((down.position.x - cx) / cx).coerceIn(-1f, 1f) * (maxTiltDegrees * 0.65f)
                tiltX = -((down.position.y - cy) / cy).coerceIn(-1f, 1f) * (maxTiltDegrees * 0.65f)
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) break
                    val delta = change.positionChange()
                    tiltX = (-delta.y * 0.14f + tiltX * 0.6f).coerceIn(-maxTiltDegrees, maxTiltDegrees)
                    tiltY = (delta.x * 0.14f + tiltY * 0.6f).coerceIn(-maxTiltDegrees, maxTiltDegrees)
                }
                tiltX = 0f
                tiltY = 0f
            }
        }
}

// 9. Hold to Confirm — destructive confirmation with progress sweep + TalkBack onClick fallback
@Composable
fun HoldToConfirmButton(
    text: String,
    holdingText: String = "Keep holding...",
    holdDurationMillis: Int = 900,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CrimsonFire.copy(alpha = 0.22f),
    fillColor: Color = CrimsonFire,
    contentColor: Color = TextPrimary
) {
    val haptic = LocalHapticFeedback.current
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = holdDurationMillis, easing = FastOutSlowInEasing)
            )
            if (progress.value >= 0.99f) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isHolding = false
                onConfirmed()
            }
        } else {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 180)
            )
        }
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .semantics {
                role = Role.Button
                contentDescription = "$text. Hold to confirm."
                onClick {
                    onConfirmed()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        tryAwaitRelease()
                        isHolding = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(fillColor)
        )
        Text(
            text = if (isHolding) holdingText else text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
    }
}

// 10. Liquid Heart — fluid spring fill & particle burst favorite toggle
@Composable
fun LiquidHeartButton(
    favorited: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = CrimsonFire
) {
    val haptic = LocalHapticFeedback.current
    val scale = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }

    LaunchedEffect(favorited) {
        if (favorited) {
            burst.snapTo(0f)
            scale.snapTo(0.68f)
            scale.animateTo(
                targetValue = 1.24f,
                animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
            )
        }
    }
    LaunchedEffect(favorited) {
        if (favorited) {
            burst.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
        } else {
            burst.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = if (favorited) "Remove room from favorites" else "Save room to favorites"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            },
        contentAlignment = Alignment.Center
    ) {
        // Liquid ring & particle burst
        if (burst.value in 0.01f..0.99f) {
            Canvas(modifier = Modifier.size(44.dp)) {
                val p = burst.value
                val radius = size.minDimension * 0.48f * p
                val alpha = (1f - p).coerceIn(0f, 1f)
                drawCircle(
                    color = activeColor.copy(alpha = alpha * 0.55f),
                    radius = radius,
                    center = center
                )
                for (i in 0 until 6) {
                    val angle = (i * 60.0) * PI / 180.0
                    val dist = size.minDimension * (0.28f + 0.34f * p)
                    val dotCenter = Offset(
                        x = center.x + (cos(angle) * dist).toFloat(),
                        y = center.y + (sin(angle) * dist).toFloat()
                    )
                    drawCircle(
                        color = if (i % 2 == 0) activeColor.copy(alpha = alpha) else SolarAmber.copy(alpha = alpha),
                        radius = (3.5.dp.toPx() * (1f - p * 0.65f)).coerceAtLeast(1f),
                        center = dotCenter
                    )
                }
            }
        }

        Surface(
            color = ObsidianBg.copy(alpha = 0.68f),
            shape = CircleShape,
            border = BorderStroke(1.dp, if (favorited) activeColor.copy(alpha = 0.7f) else BorderSteel)
        ) {
            Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (favorited) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = if (favorited) activeColor else TextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                        }
                )
            }
        }
    }
}
