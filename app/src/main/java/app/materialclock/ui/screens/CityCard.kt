package app.materialclock.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialclock.core.WorldCity
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

// The very same size and corner as an alarm card (116 dp tall, 28 dp corner).
private val CITY_CARD_HEIGHT = 116.dp
private val CITY_CARD_CORNER = 28.dp

// 33% see-through: the card is 67% solid, and the map shows through the rest.
private const val CITY_CARD_OPACITY = 0.67f

// The same springy press the stopwatch and timer buttons have.
private val CityJellySpring = spring<Float>(dampingRatio = 0.5f, stiffness = 480f)

/**
 * One city:
 *
 *  - top left, its name; top right, a round sun or moon badge for day or night there;
 *  - bottom left, the time there;
 *  - bottom right, the country and how far ahead of or behind home it is.
 *
 * The details on the right glide like a headline whenever they are too long to fit (which is
 * common when the time shows seconds), so nothing is ever cut off. There is no outline: the card
 * is a plain see-through shape.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CityCard(
    city: WorldCity,
    home: ZoneId,
    nowUtcMillis: Long,
    use24h: Boolean,
    showSeconds: Boolean,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onToggleSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val local = city.timeAt(nowUtcMillis)
    val night = city.isNight(nowUtcMillis)
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = CityJellySpring,
        label = "cityCardScale"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = CITY_CARD_OPACITY)
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "cityCardContainer"
    )
    val inkColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "cityCardInk"
    )
    val softInkColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "cityCardSoftInk"
    )

    // The round badge: warm for day, cool for night.
    val badgeColor = if (night) {
        if (darkTheme) Color(0xFF2B3552) else Color(0xFFDDE4F5)
    } else {
        if (darkTheme) Color(0xFF4A3A16) else Color(0xFFFFEBC9)
    }
    val badgeIconColor = if (night) {
        if (darkTheme) Color(0xFFB4C6F7) else Color(0xFF53679A)
    } else {
        if (darkTheme) Color(0xFFFFC857) else Color(0xFFF0A000)
    }

    val timeOnly = buildString {
        val hour = if (use24h) local.hour else (local.hour % 12).takeIf { it != 0 } ?: 12
        if (use24h) {
            append(String.format(Locale.getDefault(), "%02d:%02d", hour, local.minute))
        } else {
            append(String.format(Locale.getDefault(), "%d:%02d", hour, local.minute))
        }
        if (showSeconds) append(String.format(Locale.getDefault(), ":%02d", local.second))
    }
    val amPm = if (use24h) "" else if (local.hour < 12) "am" else "pm"

    val instant = Instant.ofEpochMilli(nowUtcMillis)
    val diffSeconds = city.zone.rules.getOffset(instant).totalSeconds -
        home.rules.getOffset(instant).totalSeconds
    val diffString = if (diffSeconds == 0) {
        "Same time as home"
    } else {
        val totalMins = kotlin.math.abs(diffSeconds) / 60
        val h = totalMins / 60
        val m = totalMins % 60
        val direction = if (diffSeconds > 0) "ahead" else "behind"
        val parts = buildList {
            if (h > 0) add(if (h == 1) "1 hr" else "$h hrs")
            if (m > 0) add(if (m == 1) "1 min" else "$m mins")
        }
        "${parts.joinToString(" ")} $direction"
    }
    val countryString = city.country.ifBlank { city.region }

    // With seconds the time is longer, so it is set a little smaller and the details get more room.
    val timeStyle = if (showSeconds) {
        MaterialTheme.typography.headlineMedium
    } else {
        MaterialTheme.typography.headlineLarge
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(CITY_CARD_CORNER),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = CITY_CARD_HEIGHT)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { if (inSelectionMode) onToggleSelect() },
                onLongClick = onToggleSelect
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
        ) {
            // Top: the name, and the day or night badge.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = city.city,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = inkColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (city.pinnedAt != null) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = softInkColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)) {
                        AnimatedContent(
                            targetState = night,
                            transitionSpec = {
                                (fadeIn(tween(220)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy))) togetherWith
                                    (fadeOut(tween(140)) + scaleOut(tween(140)))
                            },
                            label = "cityCardSunMoon"
                        ) { isNight ->
                            Icon(
                                imageVector = if (isNight) Icons.Outlined.Bedtime else Icons.Outlined.LightMode,
                                contentDescription = if (isNight) "Night" else "Day",
                                tint = badgeIconColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.size(4.dp))

            // Bottom: the time on the left, the details on the right.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeOnly,
                        style = timeStyle.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = inkColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (amPm.isNotEmpty()) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = amPm,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = inkColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                // Both lines are right-aligned when they fit, and glide like a headline when not.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 14.dp, bottom = 2.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            text = countryString,
                            style = MaterialTheme.typography.bodyMedium,
                            color = softInkColor,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.End,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                velocity = 30.dp
                            )
                        )
                    }
                    Spacer(Modifier.size(2.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            text = diffString,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) inkColor else MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.End,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                velocity = 30.dp
                            )
                        )
                    }
                }
            }
        }
    }
}