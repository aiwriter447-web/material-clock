package app.materialclock.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** The furthest the clocks can be moved either way: a whole day. */
const val MAX_SHIFT_MINUTES = 24 * 60

private const val VISIBLE_HOURS = 9f

/**
 * A ruler for moving every clock on the World Clock screen forward or back in time, by up to 24
 * hours: drag it to the left to see the future and to the right to see the past. It settles on a
 * quarter of an hour. The round button puts it back to the present.
 *
 * [shift] holds the moved time in minutes; it is owned by the screen, so it keeps its place when
 * the ruler is scrolled out of sight and back.
 */
@Composable
fun TimeShiftSlider(
    shift: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()

    val ink = MaterialTheme.colorScheme.onSurface
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = soft)

    // "-4 h" ... "+4 h": made once, drawn many times.
    val labels = remember(measurer, labelStyle) {
        (-24..24).associateWith { h ->
            measurer.measure(if (h > 0) "+$h h" else "$h h", labelStyle)
        }
    }

    // An opaque bar: the cards and the ruler must read clearly over the map behind them.
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clipToBounds()
            ) {
                val widthPx = with(density) { maxWidth.toPx() }
                val pxPerHour = widthPx / VISIBLE_HOURS

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(pxPerHour) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        val settled = (shift.value / 15f).roundToInt() * 15f
                                        shift.animateTo(
                                            settled,
                                            spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    // Dragging left brings a later time under the marker.
                                    val minutes = -dragAmount / pxPerHour * 60f
                                    val before = (shift.value / 60f).roundToInt()
                                    val next = (shift.value + minutes)
                                        .coerceIn(-MAX_SHIFT_MINUTES.toFloat(), MAX_SHIFT_MINUTES.toFloat())
                                    scope.launch { shift.snapTo(next) }
                                    if ((next / 60f).roundToInt() != before) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                            )
                        }
                ) {
                    val centreX = size.width / 2f
                    val topY = size.height * 0.36f
                    val currentHours = shift.value / 60f

                    val first = floor((currentHours - VISIBLE_HOURS / 2f - 1f) * 2f).toInt()
                    val last = ceil((currentHours + VISIBLE_HOURS / 2f + 1f) * 2f).toInt()

                    for (i in first..last) {
                        val hours = i / 2f
                        if (hours < -24f || hours > 24f) continue
                        val x = centreX + (hours - currentHours) * pxPerHour
                        val major = i % 2 == 0

                        // Fade the ruler out toward its two ends.
                        val edge = (abs(x - centreX) / (size.width / 2f)).coerceIn(0f, 1f)
                        val fade = 1f - edge * edge * 0.65f

                        val tick = if (major) 18.dp.toPx() else 9.dp.toPx()
                        drawLine(
                            color = (if (major) ink else soft).copy(alpha = (if (major) 0.9f else 0.55f) * fade),
                            start = Offset(x, topY),
                            end = Offset(x, topY + tick),
                            strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )

                        if (major && i != 0) {
                            labels[i / 2]?.let { layout ->
                                drawText(
                                    textLayoutResult = layout,
                                    topLeft = Offset(x - layout.size.width / 2f, topY + tick + 4.dp.toPx()),
                                    alpha = fade,
                                )
                            }
                        }
                    }

                    // The marker that stays in the middle while the ruler slides under it.
                    drawLine(
                        color = accent,
                        start = Offset(centreX, topY - 2.dp.toPx()),
                        end = Offset(centreX, topY + 22.dp.toPx()),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // What the marker is pointing at: "0" for now, otherwise how far it is moved.
                Text(
                    text = shiftLabel(shift.value.roundToInt()),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp),
                )
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch {
                        shift.animateTo(
                            0f,
                            spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Back to now",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** "0", "+3 h", "-1 h 30 m": how far the clocks are moved. */
private fun shiftLabel(minutes: Int): String {
    if (minutes == 0) return "0"
    val sign = if (minutes > 0) "+" else "-"
    val total = abs(minutes)
    val h = total / 60
    val m = total % 60
    return buildString {
        append(sign)
        if (h > 0) append("$h h")
        if (h > 0 && m > 0) append(' ')
        if (m > 0) append("$m m")
    }
}