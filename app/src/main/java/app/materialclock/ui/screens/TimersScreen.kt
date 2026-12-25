package app.materialclock.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialclock.core.ClockTimer
import app.materialclock.core.TimerPreset
import app.materialclock.core.TimerState
import app.materialclock.ui.theme.ClockFace
import app.materialclock.ui.theme.Numerals
import java.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val RING_SIZE_DP = 300
private val BUTTON_VERTICAL_HEIGHT = 64.dp
private val PILL_HEIGHT = 64.dp
private val PILL_PADDING_H = 48.dp

private val TimerJellySpring = spring<Float>(
    dampingRatio = 0.44f,
    stiffness = 520f
)

private const val PRESET_HINT = "Long press a preset to edit it !"
private val EXCLUDED_PRESET_NAMES = setOf("study", "sport", "sports", "sleep")

private val DEFAULT_TIMER_PRESETS = listOf(
    TimerPreset(1L, "Short Break", 5 * 60),
    TimerPreset(2L, "Long Break", 15 * 60),
    TimerPreset(3L, "Focus", 25 * 60),
    TimerPreset(4L, "Nap", 30 * 60),
    TimerPreset(5L, "Workout", 45 * 60),
    TimerPreset(6L, "Deep Work", 50 * 60),
)

private val PICKER_CAP_HEIGHT = 34.dp
private val PICKER_ITEM_HEIGHT = 60.dp

private const val MAX_PRESETS = 9
private val TimerDeleteColor = Color(0xFFB3261E)

@Composable
fun TimersScreen(
    timer: ClockTimer?,
    draft: Duration,
    nowElapsedMillis: Long,
    presets: List<TimerPreset>,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onWind: (Int) -> Unit,
    onStart: () -> Unit,
    onPauseResume: () -> Unit,
    onAddTen: () -> Unit,
    onCancel: () -> Unit,
    onStartPreset: (TimerPreset) -> Unit,
    onEditPreset: (TimerPreset) -> Unit,
    onAddPreset: () -> Unit,
    contentPadding: PaddingValues,
    selectionRequestToken: Int = 0,
    onSelectionChange: (Boolean) -> Unit = {},
    onDeleteSelectedPresets: (Set<Long>) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val displayPresets = remember(presets) {
        val source = if (presets.isEmpty()) DEFAULT_TIMER_PRESETS else presets
        source
            .filterNot { it.name.trim().lowercase() in EXCLUDED_PRESET_NAMES }
            .sortedBy { it.totalSeconds }
            .take(MAX_PRESETS)
            .ifEmpty { DEFAULT_TIMER_PRESETS.sortedBy { it.totalSeconds }.take(MAX_PRESETS) }
    }

    var selectedPresets by remember { mutableStateOf(emptySet<Long>()) }
    var manualSelectionMode by remember { mutableStateOf(false) }
    val inSelectionMode = timer == null && (manualSelectionMode || selectedPresets.isNotEmpty())
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(selectionRequestToken) {
        if (selectionRequestToken > 0 && timer == null && displayPresets.isNotEmpty()) {
            manualSelectionMode = true
        }
    }

    LaunchedEffect(inSelectionMode) {
        onSelectionChange(inSelectionMode)
    }

    LaunchedEffect(timer) {
        if (timer != null) {
            selectedPresets = emptySet()
            manualSelectionMode = false
        }
    }

    BackHandler(enabled = inSelectionMode) {
        selectedPresets = emptySet()
        manualSelectionMode = false
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = {
                Text(
                    text = "Delete Presets?",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                val count = selectedPresets.size
                Text(
                    text = "Are you sure you want to delete the selected ${if (count == 1) "1 preset" else "$count presets"}?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Surface(
                    onClick = {
                        onDeleteSelectedPresets(selectedPresets)
                        selectedPresets = emptySet()
                        manualSelectionMode = false
                        showBatchDeleteConfirm = false
                    },
                    shape = CircleShape,
                    color = TimerDeleteColor,
                    contentColor = Color.White,
                    shadowElevation = 0.dp
                ) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 11.dp)
                    )
                }
            },
            dismissButton = {
                Surface(
                    onClick = { showBatchDeleteConfirm = false },
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outline),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp)
                    )
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = timer != null,
            transitionSpec = {
                val forward = targetState
                val slideSpec = spring<IntOffset>(
                    dampingRatio = 0.88f,
                    stiffness = Spring.StiffnessLow
                )
                val fadeSpec = tween<Float>(
                    durationMillis = 360,
                    easing = FastOutSlowInEasing
                )

                (if (forward) {
                    (slideInVertically(slideSpec) { it / 6 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutVertically(slideSpec) { -it / 6 } + fadeOut(fadeSpec))
                } else {
                    (slideInVertically(slideSpec) { -it / 6 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutVertically(slideSpec) { it / 6 } + fadeOut(fadeSpec))
                }) using SizeTransform(clip = false)
            },
            label = "timer-living-flow-state",
            modifier = Modifier.fillMaxSize(),
        ) { running ->
            if (running && timer != null) {
                RunningTimer(
                    timer = timer,
                    nowElapsedMillis = nowElapsedMillis,
                    onPauseResume = onPauseResume,
                    onAddTen = onAddTen,
                    onCancel = onCancel,
                    contentPadding = contentPadding,
                )
            } else {
                SetTimer(
                    draft = draft,
                    onDigit = onDigit,
                    onBackspace = onBackspace,
                    onStart = onStart,
                    onStartPreset = onStartPreset,
                    onEditPreset = onEditPreset,
                    presets = displayPresets,
                    selectedPresets = selectedPresets,
                    inSelectionMode = inSelectionMode,
                    onToggleSelectPreset = { id ->
                        selectedPresets = if (id in selectedPresets) {
                            selectedPresets - id
                        } else {
                            selectedPresets + id
                        }
                    },
                    contentPadding = contentPadding,
                )
            }
        }

        AnimatedVisibility(
            visible = inSelectionMode,
            enter = fadeIn(spring()) + slideInVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) { it },
            exit = fadeOut(spring()) + slideOutVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy)) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            val allSelected = displayPresets.isNotEmpty() && selectedPresets.size == displayPresets.size
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                SelectionToolbar(
                    actions = listOf(
                        ToolbarAction(
                            icon = if (allSelected) Icons.Rounded.Deselect else Icons.Rounded.SelectAll,
                            label = if (allSelected) "Deselect" else "Select all",
                            onClick = {
                                if (allSelected) {
                                    selectedPresets = emptySet()
                                    manualSelectionMode = false
                                } else {
                                    selectedPresets = displayPresets.map { it.id }.toSet()
                                }
                            },
                        ),
                        ToolbarAction(
                            icon = Icons.Rounded.Delete,
                            label = "Delete",
                            onClick = {
                                if (selectedPresets.isNotEmpty()) {
                                    showBatchDeleteConfirm = true
                                }
                            },
                            tint = TimerDeleteColor,
                        ),
                    )
                )
            }
        }
    }
}

@Composable
private fun JellyAction(
    onClick: () -> Unit,
    hapticType: HapticFeedbackType = HapticFeedbackType.TextHandleMove,
    pulseActive: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable (onTriggeredClick: () -> Unit) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }

    val infinite = rememberInfiniteTransition(label = "timerControlPulse")
    val rawPulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.022f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "timerControlPulseScale"
    )

    val targetScale = when {
        isPressed -> 0.88f
        pulseActive -> rawPulse
        else -> 1f
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = TimerJellySpring,
        label = "timerJellyScale"
    )

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    isPressed = true
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    isPressed = false
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        content {
            haptic.performHapticFeedback(hapticType)
            onClick()
        }
    }
}

@Composable
private fun PresetHintTicker(text: String, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val style = MaterialTheme.typography.titleSmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    val velocityPxPerSec = with(density) { 36.dp.toPx() }
    val gapPx = with(density) { 56.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val fade = (28.dp.toPx() / size.width).coerceIn(0f, 0.5f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        fade to Color.Black,
                        1f - fade to Color.Black,
                        1f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        var textWidthPx by remember(text) { mutableStateOf(0f) }
        val phase = remember(text) { Animatable(0f) }

        LaunchedEffect(text, textWidthPx) {
            if (textWidthPx <= 0f) return@LaunchedEffect
            val durationMs = (((textWidthPx + gapPx) / velocityPxPerSec) * 1000f)
                .toInt()
                .coerceAtLeast(2000)
            while (isActive) {
                phase.snapTo(0f)
                phase.animateTo(1f, tween(durationMillis = durationMs, easing = LinearEasing))
            }
        }

        SubcomposeLayout(modifier = Modifier.fillMaxWidth()) { constraints ->
            val copies = (0 until 5).map { k ->
                subcompose("hint$k") {
                    Text(
                        text = text,
                        style = style,
                        color = color,
                        maxLines = 1,
                        softWrap = false
                    )
                }.first().measure(Constraints())
            }
            val first = copies.first()
            if (textWidthPx != first.width.toFloat()) textWidthPx = first.width.toFloat()
            val cycle = first.width + gapPx

            layout(constraints.maxWidth, first.height) {
                val shift = -phase.value * cycle
                copies.forEachIndexed { k, placeable ->
                    placeable.placeRelative((shift + k * cycle).toInt(), 0)
                }
            }
        }
    }
}

@Composable
private fun SetTimer(
    draft: Duration,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onStart: () -> Unit,
    onStartPreset: (TimerPreset) -> Unit,
    onEditPreset: (TimerPreset) -> Unit,
    presets: List<TimerPreset>,
    selectedPresets: Set<Long>,
    inSelectionMode: Boolean,
    onToggleSelectPreset: (Long) -> Unit,
    contentPadding: PaddingValues,
) {
    var hours by remember { mutableStateOf((draft.seconds / 3600).toInt()) }
    var mins by remember { mutableStateOf(((draft.seconds % 3600) / 60).toInt()) }
    var secs by remember { mutableStateOf((draft.seconds % 60).toInt()) }

    LaunchedEffect(draft) {
        val dHours = (draft.seconds / 3600).toInt()
        val dMins = ((draft.seconds % 3600) / 60).toInt()
        val dSecs = (draft.seconds % 60).toInt()

        if (hours != dHours || mins != dMins || secs != dSecs) {
            hours = dHours
            mins = dMins
            secs = dSecs
        }
    }

    val armed = hours > 0 || mins > 0 || secs > 0
    val scope = rememberCoroutineScope()
    var isStarting by remember { mutableStateOf(false) }

    val colonColor = MaterialTheme.colorScheme.primary
    val colonStyle = MaterialTheme.typography.displayMedium

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val setTop = contentPadding.calculateTopPadding()
        val setBottom = contentPadding.calculateBottomPadding() + 16.dp

        val wheelsBlock: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom
            ) {
                val labelStyle = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
                val color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f)

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        "Hours",
                        style = labelStyle,
                        color = color,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(22.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        "Minutes",
                        style = labelStyle,
                        color = color,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(22.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        "Seconds",
                        style = labelStyle,
                        color = color,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PICKER_ITEM_HEIGHT * 3),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        InfiniteWheelPicker(
                            range = 0..99,
                            initialValue = hours,
                            onValueChange = { hours = it }
                        )
                    }
                    Spacer(Modifier.width(22.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        InfiniteWheelPicker(
                            range = 0..59,
                            initialValue = mins,
                            onValueChange = { mins = it }
                        )
                    }
                    Spacer(Modifier.width(22.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        InfiniteWheelPicker(
                            range = 0..59,
                            initialValue = secs,
                            onValueChange = { secs = it }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Spacer(Modifier.weight(1f))
                    Box(modifier = Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                        Text(
                            ":",
                            style = colonStyle,
                            color = colonColor,
                            modifier = Modifier.offset(y = (-4).dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(modifier = Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                        Text(
                            ":",
                            style = colonStyle,
                            color = colonColor,
                            modifier = Modifier.offset(y = (-4).dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        val presetsBlock: @Composable (Boolean) -> Unit = { compactPresets ->
            PresetGrid(
                presets = displayPresets,
                selectedPresets = selectedPresets,
                inSelectionMode = inSelectionMode,
                onToggleSelect = { id ->
                    selectedPresets = if (id in selectedPresets) {
                        selectedPresets - id
                    } else {
                        selectedPresets + id
                    }
                },
                onStart = onStartPreset,
                onEdit = onEditPreset,
                compact = compactPresets
            )

            Spacer(Modifier.height(14.dp))

            PresetHintTicker(
                text = PRESET_HINT,
                modifier = Modifier.padding(horizontal = if (compactPresets) 12.dp else 24.dp)
            )
        }

        val startBlock: @Composable () -> Unit = {
            val containerColor by animateColorAsState(
                targetValue = if (armed && !isStarting) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
                label = "startContainer"
            )
            val contentColor by animateColorAsState(
                targetValue = if (armed && !isStarting) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
                label = "startContent"
            )

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                JellyAction(
                    onClick = {
                        if (!armed || isStarting) return@JellyAction
                        isStarting = true
                        scope.launch {
                            repeat(6) { onBackspace() }
                            val digits = "%02d%02d%02d".format(hours, mins, secs)
                            digits.forEach { onDigit(it) }
                            onStart()
                            delay(600)
                            isStarting = false
                        }
                    },
                    hapticType = HapticFeedbackType.LongPress,
                ) { triggeredClick ->
                    WidePill(
                        text = "Start",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = triggeredClick,
                        container = containerColor,
                        content = contentColor,
                        height = PILL_HEIGHT,
                        compact = true,
                        fillWidth = false,
                        contentPaddingH = PILL_PADDING_H,
                    )
                }
            }
        }

        if (maxWidth > maxHeight || maxWidth >= 600.dp) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = setTop, bottom = setBottom, start = 16.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    wheelsBlock()
                }
                Column(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            presetsBlock(true)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    startBlock()
                    Spacer(Modifier.height(6.dp))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = setTop, bottom = setBottom)
                    .heightIn(min = (maxHeight - setTop - setBottom).coerceAtLeast(0.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(14.dp))

                wheelsBlock()

                Spacer(Modifier.height(20.dp))

                presetsBlock(false)

                Spacer(Modifier.height(28.dp))

                startBlock()

                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

/* ── Infinite Wheel Picker (working smooth scroll + exact center snap) ────────────────────────── */

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InfiniteWheelPicker(
    range: IntRange,
    initialValue: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val count = range.last - range.first + 1
    val middlePoint = (Int.MAX_VALUE / 2) - ((Int.MAX_VALUE / 2) % count)
    val initialIndex = middlePoint + (initialValue - range.first)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LaunchedEffect(listState.firstVisibleItemIndex) {
        val actualValue = (listState.firstVisibleItemIndex % count) + range.first
        onValueChange(actualValue)
    }

    val itemHeight = PICKER_ITEM_HEIGHT

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        modifier = modifier
            .height(itemHeight * 3)
            .fillMaxWidth()
            .clipToBounds(),
        contentPadding = PaddingValues(vertical = itemHeight),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(Int.MAX_VALUE) { index ->
            val actualValue = (index % count) + range.first
            val isSelected by remember {
                derivedStateOf { listState.firstVisibleItemIndex == index }
            }

            val targetScale = if (isSelected) 1f else 0.84f
            val animatedScale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
                label = "scaleAnim"
            )

            val targetColor = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
            }
            val animatedColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                label = "colorAnim"
            )

            Box(
                modifier = Modifier
                    .requiredHeight(itemHeight)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = animatedScale
                        scaleY = animatedScale
                    }
                ) {
                    Numerals(
                        text = "%02d".format(actualValue),
                        capHeight = PICKER_CAP_HEIGHT,
                        color = animatedColor,
                        width = ClockFace.TIMER_WIDTH,
                        weight = ClockFace.TIMER_WEIGHT,
                        slashedZero = true
                    )
                }
            }
        }
    }
}

/* ── Preset Grid ───────────────────────────────────────────────────────────────────────────────── */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetGrid(
    presets: List<TimerPreset>,
    selectedPresets: Set<Long>,
    inSelectionMode: Boolean,
    onToggleSelect: (Long) -> Unit,
    onStart: (TimerPreset) -> Unit,
    onEdit: (TimerPreset) -> Unit,
    compact: Boolean = false
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 12.dp else 24.dp)
    ) {
        val gap = if (compact) 10.dp else 12.dp
        val chipWidth = ((maxWidth - gap * 2) / 3f).coerceAtLeast(88.dp)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(gap),
            modifier = Modifier.fillMaxWidth()
        ) {
            presets.forEach { preset ->
                val isSelected = preset.id in selectedPresets
                PresetChip(
                    preset = preset,
                    chipWidth = chipWidth,
                    isSelected = isSelected,
                    inSelectionMode = inSelectionMode,
                    onClick = {
                        if (inSelectionMode) {
                            onToggleSelect(preset.id)
                        } else {
                            onStart(preset)
                        }
                    },
                    onLongClick = {
                        if (inSelectionMode) {
                            onToggleSelect(preset.id)
                        } else {
                            onEdit(preset)
                        }
                    },
                    compact = compact
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetChip(
    preset: TimerPreset,
    chipWidth: Dp,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    compact: Boolean = false
) {
    val timeLabel = "%02d:%02d:%02d".format(
        preset.totalSeconds / 3600,
        (preset.totalSeconds % 3600) / 60,
        preset.totalSeconds % 60
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = TimerJellySpring,
        label = "presetChipScale"
    )

    val verticalPadding = if (compact) 5.dp else 6.dp

    Box(
        modifier = Modifier
            .width(chipWidth)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            border = selectionRing(isSelected),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 50.dp else 54.dp)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = verticalPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        velocity = 30.dp
                    )
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        velocity = 30.dp
                    )
                )
            }
        }

        SelectionTick(
            visible = isSelected && inSelectionMode,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-6).dp, y = (-6).dp)
        )
    }
}

/* ── Running View ───────────────────────────────────────────────────────────────────────────────────── */

@Composable
private fun RunningTimer(
    timer: ClockTimer,
    nowElapsedMillis: Long,
    onPauseResume: () -> Unit,
    onAddTen: () -> Unit,
    onCancel: () -> Unit,
    contentPadding: PaddingValues
) {
    val remaining = timer.remaining(nowElapsedMillis)
    val secs = remaining.seconds
    val hasHours = secs >= 3600
    val text = if (hasHours) {
        "%d:%02d:%02d".format(secs / 3600, (secs % 3600) / 60, secs % 60)
    } else {
        "%02d:%02d".format((secs % 3600) / 60, secs % 60)
    }
    val running = timer.state == TimerState.RUNNING
    val scope = rememberCoroutineScope()
    var isCanceling by remember { mutableStateOf(false) }

    val rawCompletedFraction = (1f - timer.fractionLeft(nowElapsedMillis)).coerceIn(0f, 1f)
    val animatedFillProgress by animateFloatAsState(
        targetValue = rawCompletedFraction,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "timerFillProgress"
    )

    val context = LocalContext.current
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }

    val targetTime = remember(remaining) { java.time.LocalDateTime.now().plusSeconds(remaining.seconds) }
    val targetFormatter = remember(is24Hour) {
        if (is24Hour) java.time.format.DateTimeFormatter.ofPattern("HH:mm")
        else java.time.format.DateTimeFormatter.ofPattern("h:mm a")
    }
    val targetString = targetTime.format(targetFormatter).lowercase()

    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val refStyle = ClockFace.numerals(
        capHeight = 62.dp,
        width = ClockFace.TIMER_WIDTH,
        weight = ClockFace.TIMER_WEIGHT,
        slashedZero = true
    )
    val strokeWidthPx = with(density) { 18.dp.toPx() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val availH = maxHeight - contentPadding.calculateTopPadding() - contentPadding.calculateBottomPadding()
        val wide = maxWidth > maxHeight || maxWidth >= 600.dp
        val ringSize = if (wide) {
            minOf(RING_SIZE_DP.dp, (maxWidth - 48.dp) * 0.5f, availH - 16.dp).coerceAtLeast(140.dp)
        } else {
            minOf(RING_SIZE_DP.dp, maxWidth - 48.dp, availH - 190.dp).coerceAtLeast(160.dp)
        }

        val capHeight = remember(hasHours, density, refStyle, ringSize) {
            with(density) {
                val maxTextWidth = ringSize * 0.62f
                val ref = 62.dp
                val worstCase = if (hasHours) "88:88:88" else "88:88"
                val measured = measurer.measure(worstCase, refStyle).size.width.toDp()
                if (measured <= maxTextWidth) ref else ref * (maxTextWidth / measured)
            }
        }

        val ringBlock: @Composable () -> Unit = {
            Box(contentAlignment = Alignment.Center) {
                val waveAmplitude by animateFloatAsState(
                    targetValue = if (running) 1f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                    label = "waveAmplitude"
                )

                val waveSpeedFactor by animateFloatAsState(
                    targetValue = if (running) 1f else 0f,
                    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                    label = "waveSpeedFactor"
                )

                CircularWavyProgressIndicator(
                    progress = { animatedFillProgress },
                    modifier = Modifier.size(ringSize),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    stroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                    trackStroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                    gapSize = 10.dp,
                    wavelength = 76.dp,
                    amplitude = { waveAmplitude },
                    waveSpeed = (28.dp * waveSpeedFactor),
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Numerals(
                        text = text,
                        capHeight = capHeight,
                        color = MaterialTheme.colorScheme.onSurface,
                        width = ClockFace.TIMER_WIDTH,
                        weight = ClockFace.TIMER_WEIGHT,
                        slashedZero = true,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            targetString,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clearAndSetSemantics {
                                contentDescription = "Ends at $targetString"
                            }
                        )
                    }
                }
            }
        }

        val buttonsBlock: @Composable () -> Unit = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    JellyAction(
                        onClick = onPauseResume,
                        hapticType = HapticFeedbackType.LongPress,
                        pulseActive = running,
                    ) { triggeredClick ->
                        PauseResumeButton(running = running, onClick = triggeredClick)
                    }
                }
                Box(Modifier.weight(1f)) {
                    JellyAction(
                        onClick = onAddTen,
                        hapticType = HapticFeedbackType.TextHandleMove,
                    ) { triggeredClick ->
                        RunningActionPillButton(
                            text = "10s", // FIX: removed duplicate '+' from text
                            onClick = triggeredClick,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                // FIX: 7% reduced from 0.75 -> 0.68 to balance above row aesthetically
                val cancelWidth = (maxWidth * 0.68f).coerceAtMost(maxWidth)
                JellyAction(
                    onClick = {
                        if (isCanceling) return@JellyAction
                        isCanceling = true
                        scope.launch {
                            onCancel()
                            delay(500)
                            isCanceling = false
                        }
                    },
                    hapticType = HapticFeedbackType.LongPress,
                    modifier = Modifier.width(cancelWidth),
                ) { triggeredClick ->
                    Surface(
                        onClick = triggeredClick,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .requiredHeight(PILL_HEIGHT)
                            .clearAndSetSemantics { contentDescription = "Cancel button" }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // FIX: same 24dp box size as other icons, thicker bold stroke (2.8dp)
                            val strokePx = with(LocalDensity.current) { 2.8.dp.toPx() }
                            Canvas(modifier = Modifier.size(24.dp)) {
                                val inset = 5.5.dp.toPx()
                                drawLine(
                                    color = Color.Black,
                                    start = Offset(inset, inset),
                                    end = Offset(size.width - inset, size.height - inset),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color.Black,
                                    start = Offset(size.width - inset, inset),
                                    end = Offset(inset, size.height - inset),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        if (wide) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(
                        top = contentPadding.calculateTopPadding(),
                        bottom = contentPadding.calculateBottomPadding()
                    )
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    ringBlock()
                }
                Spacer(Modifier.width(24.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    buttonsBlock()
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(
                        top = contentPadding.calculateTopPadding(),
                        bottom = contentPadding.calculateBottomPadding()
                    )
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(0.7f))

                ringBlock()

                Spacer(Modifier.weight(0.8f))

                buttonsBlock()

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun PauseResumeButton(running: Boolean, onClick: () -> Unit) {
    val containerColor by animateColorAsState(
        targetValue = if (running) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "pauseResumeContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (running) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "pauseResumeContent"
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .fillMaxWidth()
            .requiredHeight(BUTTON_VERTICAL_HEIGHT)
    ) {
        AnimatedContent(
            targetState = running,
            transitionSpec = {
                val slideSpec = spring<IntOffset>(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow)
                val fadeSpec = tween<Float>(durationMillis = 300, easing = FastOutSlowInEasing)
                if (targetState) {
                    (slideInVertically(slideSpec) { it / 2 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutVertically(slideSpec) { -it / 2 } + fadeOut(fadeSpec))
                } else {
                    (slideInVertically(slideSpec) { -it / 2 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutVertically(slideSpec) { it / 2 } + fadeOut(fadeSpec))
                }
            },
            label = "pauseResumeLabel"
        ) { isRunning ->
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = if (isRunning) "Pause timer" else "Resume timer"
                }
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isRunning) "Pause" else "Resume",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun RunningActionPillButton(
    text: String,
    onClick: () -> Unit,
    container: Color,
    content: Color
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = Modifier
            .fillMaxWidth()
            .requiredHeight(BUTTON_VERTICAL_HEIGHT)
            .clearAndSetSemantics { contentDescription = "$text button" }
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // FIX: Custom thicker '+' icon (2.8dp bold stroke) matching pause/cancel weight, 24dp size
            val strokePx = with(LocalDensity.current) { 2.8.dp.toPx() }
            Canvas(modifier = Modifier.size(24.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val arm = 8.dp.toPx()
                drawLine(
                    color = Color.Black,
                    start = Offset(center.x - arm, center.y),
                    end = Offset(center.x + arm, center.y),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.Black,
                    start = Offset(center.x, center.y - arm),
                    end = Offset(center.x, center.y + arm),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
            Spacer(Modifier.width(6.dp)) // FIX: tighter gap between '+' and '10s'
            Text(text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
    }
}