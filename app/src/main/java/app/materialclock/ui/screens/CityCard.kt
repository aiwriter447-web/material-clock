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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialclock.core.WorldCity
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

// The same size and the same shape as an alarm card: 116 dp tall, a big soft corner.
private val CITY_CARD_MIN_HEIGHT = 116.dp
private val CITY_CARD_CORNER = 48.dp

// How much of the card is solid. The rest lets the map behind it show through.
private const val CITY_CARD_OPACITY = 0.68f

/**
 * One city: its name, its country and UTC offset, how far ahead or behind home it is, and the
 * time there. The card is a little see-through, so the dotted map behind the list shows faintly
 * through it. A small sun or moon says whether it is day or night there.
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

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioHighBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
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
    val timeColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "cityCardTime"
    )
    val skyColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
            night -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.tertiary
        },
        animationSpec = tween(300),
        label = "cityCardSky"
    )

    val timeOnly = buildString {
        val hour = if (use24h) local.hour else (local.hour % 12).takeIf { it != 0 } ?: 12
        append(String.format(Locale.getDefault(), "%02d:%02d", hour, local.minute))
        if (showSeconds) append(String.format(Locale.getDefault(), ":%02d", local.second))
    }
    val amPm = if (use24h) "" else if (local.hour < 12) "am" else "pm"

    val instant = Instant.ofEpochMilli(nowUtcMillis)
    val diffSeconds = city.zone.rules.getOffset(instant).totalSeconds -
        home.rules.getOffset(instant).totalSeconds
    val diffString = if (diffSeconds == 0) {
        "Local Time Zone"
    } else {
        val totalMins = kotlin.math.abs(diffSeconds) / 60
        val h = totalMins / 60
        val m = totalMins % 60
        val dir = if (diffSeconds > 0) "Ahead" else "Behind"
        "${if (h > 0) "$h hours " else ""}${if (m > 0) "$m Minutes " else ""}$dir"
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(CITY_CARD_CORNER),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = CITY_CARD_MIN_HEIGHT)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            contentDescription = if (isNight) "night" else "daytime",
                            tint = skyColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = city.city,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = inkColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (city.pinnedAt != null) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = if (isSelected) inkColor else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(Modifier.size(4.dp))

                Text(
                    text = "${city.country.ifBlank { city.region }}  •  ${city.utcCode(nowUtcMillis)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = softInkColor,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )

                Spacer(Modifier.size(2.dp))

                Text(
                    text = diffString,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) inkColor else MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
            }

            Spacer(Modifier.width(12.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeOnly,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = timeColor,
                    maxLines = 1,
                    softWrap = false,
                )
                if (amPm.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = amPm,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = timeColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
            }
        }
    }
}