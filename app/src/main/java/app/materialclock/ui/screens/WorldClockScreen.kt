package app.materialclock.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialclock.core.WorldCity
import app.materialclock.data.HourFormat
import app.materialclock.data.WorldClockSettings
import app.materialclock.data.WorldClockStyle
import app.materialclock.ui.BottomSelectionBar
import app.materialclock.ui.ToolbarAction
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Exact uniform vertical spacing used between adjacent CityCards and every header element.
private val WORLD_VERTICAL_SPACING = 10.dp

// Consolidated CityCard dimensions and constants.
private val CITY_CARD_HEIGHT = 116.dp
private val CITY_CARD_CORNER = 28.dp
private const val CITY_CARD_OPACITY = 0.76f
private val CityJellySpring = spring<Float>(dampingRatio = 0.5f, stiffness = 480f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldClockScreen(
    cities: List<WorldCity>,
    home: ZoneId,
    nowUtcMillis: Long,
    settings: WorldClockSettings,
    onSelectionChange: (Boolean) -> Unit,
    onRemove: (WorldCity) -> Unit,
    onTogglePin: (WorldCity) -> Unit,
    onDeleteSelected: (Set<String>) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val use24h = when (settings.hourFormat) {
        HourFormat.SYSTEM -> android.text.format.DateFormat.is24HourFormat(LocalContext.current)
        HourFormat.H12 -> false
        HourFormat.H24 -> true
    }

    val measurer = rememberTextMeasurer()

    var selectedCities by remember { mutableStateOf(emptySet<String>()) }
    val inSelectionMode = selectedCities.isNotEmpty()
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(inSelectionMode) {
        onSelectionChange(inSelectionMode)
    }

    BackHandler(enabled = inSelectionMode) {
        selectedCities = emptySet()
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("Delete Cities") },
            text = { Text("Are you sure you want to delete the selected ${selectedCities.size} cities?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSelected(selectedCities)
                        selectedCities = emptySet()
                        showBatchDeleteConfirm = false
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {

        // The map sits behind everything, centred on the user's home time zone.
        val homeCentre = remember(home) { homeMapCentre(home) }
        WorldMapBackground(
            homeLongitude = homeCentre.first,
            homeLatitude = homeCentre.second,
            modifier = Modifier.fillMaxSize()
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(WORLD_VERTICAL_SPACING),
        ) {
            item(key = "main-clock", contentType = "header") {
                Crossfade(
                    targetState = settings.style,
                    animationSpec = tween(durationMillis = 500),
                    label = "clockStyleCrossfade"
                ) { style ->
                    if (style == WorldClockStyle.DIGITAL) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(WORLD_VERTICAL_SPACING),
                        ) {
                            HomeDigitalClock(
                                home = home,
                                nowUtcMillis = nowUtcMillis,
                                use24h = use24h,
                                showSeconds = settings.showSeconds,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                            )
                            HomeInfo(
                                home = home,
                                nowUtcMillis = nowUtcMillis,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(WORLD_VERTICAL_SPACING),
                        ) {
                            CityDial(
                                cities = cities,
                                nowUtcMillis = nowUtcMillis,
                                measurer = measurer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 61.dp)
                                    .aspectRatio(1f),
                            )
                            HomeInfo(
                                home = home,
                                nowUtcMillis = nowUtcMillis,
                            )
                        }
                    }
                }
            }

            items(cities, key = { it.key }, contentType = { "city" }) { city ->
                val isSelected = city.key in selectedCities

                CityCard(
                    city = city,
                    home = home,
                    nowUtcMillis = nowUtcMillis,
                    use24h = use24h,
                    showSeconds = settings.showSeconds,
                    isSelected = isSelected,
                    inSelectionMode = inSelectionMode,
                    onToggleSelect = {
                        selectedCities = if (isSelected) selectedCities - city.key else selectedCities + city.key
                    },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        val allSelected = cities.isNotEmpty() && selectedCities.size == cities.size
        BottomSelectionBar(
            visible = inSelectionMode,
            actions = listOf(
                ToolbarAction(
                    icon = if (allSelected) Icons.Rounded.Deselect else Icons.Rounded.SelectAll,
                    label = if (allSelected) "Deselect" else "Select all",
                    onClick = {
                        selectedCities = if (allSelected) emptySet() else cities.map { it.key }.toSet()
                    },
                ),
                ToolbarAction(
                    icon = Icons.Rounded.PushPin,
                    label = "Pin",
                    onClick = {
                        selectedCities.forEach { k ->
                            cities.find { it.key == k }?.let { if (it.pinnedAt == null) onTogglePin(it) }
                        }
                        selectedCities = emptySet()
                    },
                ),
                ToolbarAction(
                    icon = Icons.Outlined.PushPin,
                    label = "Unpin",
                    onClick = {
                        selectedCities.forEach { k ->
                            cities.find { it.key == k }?.let { if (it.pinnedAt != null) onTogglePin(it) }
                        }
                        selectedCities = emptySet()
                    },
                ),
                ToolbarAction(
                    icon = Icons.Rounded.Delete,
                    label = "Delete",
                    onClick = { showBatchDeleteConfirm = true },
                    tint = MaterialTheme.colorScheme.error,
                ),
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 6.dp)
        )
    }
}

@Composable
private fun HomeDigitalClock(
    home: ZoneId,
    nowUtcMillis: Long,
    use24h: Boolean,
    showSeconds: Boolean,
    modifier: Modifier = Modifier,
) {
    val instant = Instant.ofEpochMilli(nowUtcMillis)
    val local = instant.atZone(home)

    val hour = if (use24h) local.hour else ((local.hour % 12).takeIf { it != 0 } ?: 12)
    val meridiem = if (local.hour < 12) "AM" else "PM"
    val ink = MaterialTheme.colorScheme.onSurface

    val timeText = buildString {
        append(String.format(Locale.getDefault(), "%02d:%02d", hour, local.minute))
        if (showSeconds) {
            append(String.format(Locale.getDefault(), ":%02d", local.second))
        }
    }

    val timeFontSize = if (showSeconds) 52.sp else 76.sp
    val amPmFontSize = if (showSeconds) 24.sp else 32.sp
    val amPmBottomPadding = if (showSeconds) 10.dp else 14.dp

    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = timeText,
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = timeFontSize,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            color = ink,
            maxLines = 1,
            softWrap = false,
        )
        if (!use24h) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = meridiem,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = amPmFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = ink,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = amPmBottomPadding)
            )
        }
    }
}

/**
 * Under the home clock, in both styles, spaced uniformly with [WORLD_VERTICAL_SPACING]:
 *     Date
 *     City Name
 *     Timezone Name
 */
@Composable
private fun HomeInfo(
    home: ZoneId,
    nowUtcMillis: Long,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val cityName = remember(home) { home.id.substringAfterLast('/').replace('_', ' ') }
    val formatter = remember(home, locale) {
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale).withZone(home)
    }
    val zoneName = run {
        val tz = java.util.TimeZone.getTimeZone(home.id)
        tz.getDisplayName(tz.inDaylightTime(java.util.Date(nowUtcMillis)), java.util.TimeZone.LONG, locale)
    }
    val noFontPadding = remember { PlatformTextStyle(includeFontPadding = false) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(WORLD_VERTICAL_SPACING),
    ) {
        Text(
            text = formatter.format(Instant.ofEpochMilli(nowUtcMillis)),
            style = MaterialTheme.typography.bodyLarge.copy(platformStyle = noFontPadding),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = cityName,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                platformStyle = noFontPadding,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = zoneName,
            style = MaterialTheme.typography.titleMedium.copy(platformStyle = noFontPadding),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun CityDial(
    cities: List<WorldCity>,
    nowUtcMillis: Long,
    measurer: TextMeasurer,
    modifier: Modifier = Modifier
) {
    val face = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.76f)
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val ghost = MaterialTheme.colorScheme.onSurfaceVariant
    val hourStyle = MaterialTheme.typography.headlineMedium.copy(color = ghost.copy(alpha = 0.55f))
    val pillStyle = MaterialTheme.typography.labelSmall.copy(color = onAccent, fontWeight = FontWeight.SemiBold)

    val hourLabels = remember(measurer, hourStyle) {
        (0 until 12).associateWith { i ->
            if (i % 3 == 0) {
                val label = if (i == 0) "12" else i.toString()
                measurer.measure(label, hourStyle)
            } else null
        }
    }

    Canvas(modifier) {
        val radius = size.minDimension / 2f
        val centerPoint = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)

        drawCircle(face, radius = radius, center = centerPoint)

        for (i in 0 until 12) {
            val angle = (i / 12f) * 2f * kotlin.math.PI.toFloat() - kotlin.math.PI.toFloat() / 2f
            val position = androidx.compose.ui.geometry.Offset(
                x = centerPoint.x + kotlin.math.cos(angle) * (radius - 44.dp.toPx()),
                y = centerPoint.y + kotlin.math.sin(angle) * (radius - 44.dp.toPx())
            )

            val measuredText = hourLabels[i]
            if (measuredText != null) {
                drawText(
                    textLayoutResult = measuredText,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        x = position.x - measuredText.size.width / 2f,
                        y = position.y - measuredText.size.height / 2f
                    )
                )
            } else {
                drawCircle(accent.copy(alpha = 0.45f), radius = 3.5.dp.toPx(), center = position)
            }
        }

        cities.forEach { city ->
            val local = city.timeAt(nowUtcMillis)
            val hours12 = (local.hour % 12) + local.minute / 60f
            val angle = hours12 / 12f * 360f - 90f
            val rad = angle * kotlin.math.PI.toFloat() / 180f
            val lineLength = radius - 62.dp.toPx()
            val tip = androidx.compose.ui.geometry.Offset(
                x = centerPoint.x + kotlin.math.cos(rad) * lineLength,
                y = centerPoint.y + kotlin.math.sin(rad) * lineLength
            )

            drawLine(accent, start = centerPoint, end = tip, strokeWidth = 2.dp.toPx())

            val measuredCityText = measurer.measure(city.city, pillStyle)
            val padH = 7.dp.toPx()
            val w = measuredCityText.size.width + padH * 2
            val h = measuredCityText.size.height + 5.dp.toPx()
            val flip = if (angle.mod(360f) in 90f..270f) 180f else 0f

            rotate(degrees = angle + flip, pivot = tip) {
                drawRoundRect(
                    color = accent,
                    topLeft = androidx.compose.ui.geometry.Offset(tip.x - w / 2f, tip.y - h / 2f),
                    size = androidx.compose.ui.geometry.Size(w, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(h / 2f)
                )
                drawText(
                    textLayoutResult = measuredCityText,
                    topLeft = androidx.compose.ui.geometry.Offset(tip.x - measuredCityText.size.width / 2f, tip.y - measuredCityText.size.height / 2f)
                )
            }
        }
        drawCircle(accent, radius = 7.dp.toPx(), center = centerPoint)
    }
}

/**
 * Consolidated CityCard with borderless Material 3 container selection
 * and an inside-left circular checkmark indicator during selection mode.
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
            MaterialTheme.colorScheme.primaryContainer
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

    val timeStyle = if (showSeconds) {
        MaterialTheme.typography.headlineMedium
    } else {
        MaterialTheme.typography.headlineLarge
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(CITY_CARD_CORNER),
        border = null,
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = inSelectionMode,
                enter = expandHorizontally(spring(dampingRatio = 0.8f, stiffness = 380f)) + fadeIn(tween(150)),
                exit = shrinkHorizontally(spring(dampingRatio = 0.8f, stiffness = 380f)) + fadeOut(tween(120)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        border = if (isSelected) null else BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(24.dp),
                    ) {
                        if (isSelected) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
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
}