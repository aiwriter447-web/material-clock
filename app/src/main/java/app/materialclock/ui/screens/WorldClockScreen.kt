package app.materialclock.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialclock.core.WorldCity
import app.materialclock.data.HourFormat
import app.materialclock.data.WorldClockSettings
import app.materialclock.data.WorldClockStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val WorldDeleteColor = Color(0xFFB3261E)

// Text with no spare space above or below its letters, so the gap between two lines of the home
// texts is the 10 dp of the list and nothing more.
private val TightLines = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

private val NoFontPadding = PlatformTextStyle(includeFontPadding = false)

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
    selectionRequestToken: Int = 0,
    modifier: Modifier = Modifier,
) {
    val use24h = when (settings.hourFormat) {
        HourFormat.SYSTEM -> android.text.format.DateFormat.is24HourFormat(LocalContext.current)
        HourFormat.H12 -> false
        HourFormat.H24 -> true
    }

    val measurer = rememberTextMeasurer()

    // How far every clock is moved, in minutes (animated, so the ruler can glide and settle).
    val shift = remember { Animatable(0f) }
    val shiftedNow = nowUtcMillis + shift.value.roundToInt() * 60_000L

    var selectedCities by remember { mutableStateOf(emptySet<String>()) }
    var manualSelectionMode by remember { mutableStateOf(false) }
    val inSelectionMode = manualSelectionMode || selectedCities.isNotEmpty()
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(selectionRequestToken) {
        if (selectionRequestToken > 0 && cities.isNotEmpty()) {
            manualSelectionMode = true
        }
    }

    LaunchedEffect(inSelectionMode) {
        onSelectionChange(inSelectionMode)
    }

    BackHandler(enabled = inSelectionMode) {
        selectedCities = emptySet()
        manualSelectionMode = false
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = {
                Text(
                    text = "Delete Cities?",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                val count = selectedCities.size
                Text(
                    text = "Are you sure you want to delete the selected ${if (count == 1) "1 city" else "$count cities"}?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Surface(
                    onClick = {
                        onDeleteSelected(selectedCities)
                        selectedCities = emptySet()
                        manualSelectionMode = false
                        showBatchDeleteConfirm = false
                    },
                    shape = CircleShape,
                    color = WorldDeleteColor,
                    contentColor = Color.White,
                    shadowElevation = 0.dp
                ) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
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
                    border = BorderStroke(
                        width = 1.25.dp,
                        color = MaterialTheme.colorScheme.outline
                    ),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp)
                    )
                }
            }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // The home clock, then its date, its city and its time zone, then the ruler: every gap
            // between them is the same 10 dp as the gap between two city cards.
            item(key = "main-clock", contentType = "header") {
                Crossfade(
                    targetState = settings.style,
                    animationSpec = tween(durationMillis = 500),
                    label = "clockStyleCrossfade"
                ) { style ->
                    if (style == WorldClockStyle.DIGITAL) {
                        HomeDigitalClock(
                            home = home,
                            nowUtcMillis = shiftedNow,
                            use24h = use24h,
                            showSeconds = settings.showSeconds,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        )
                    } else {
                        CityDial(
                            cities = cities,
                            nowUtcMillis = shiftedNow,
                            measurer = measurer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 61.dp)
                                .aspectRatio(1f),
                        )
                    }
                }
            }

            item(key = "home-date", contentType = "homeText") {
                val formatter = remember(home) {
                    DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()).withZone(home)
                }
                Text(
                    text = formatter.format(Instant.ofEpochMilli(shiftedNow)),
                    style = MaterialTheme.typography.titleMedium.copy(
                        lineHeightStyle = TightLines,
                        platformStyle = NoFontPadding,
                    ),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "home-city", contentType = "homeText") {
                val cityName = remember(home) { home.id.substringAfterLast('/').replace('_', ' ') }
                Text(
                    text = cityName,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        lineHeightStyle = TightLines,
                        platformStyle = NoFontPadding,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "home-zone", contentType = "homeText") {
                // "India Standard Time" ("British Summer Time" in summer), not just the zone's id.
                val locale = Locale.getDefault()
                val zoneName = run {
                    val tz = java.util.TimeZone.getTimeZone(home.id)
                    tz.getDisplayName(tz.inDaylightTime(java.util.Date(shiftedNow)), java.util.TimeZone.LONG, locale)
                }
                Text(
                    text = zoneName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        lineHeightStyle = TightLines,
                        platformStyle = NoFontPadding,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "time-shift", contentType = "shift") {
                TimeShiftSlider(
                    shift = shift,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            items(cities, key = { it.key }, contentType = { "city" }) { city ->
                val isSelected = city.key in selectedCities

                CityCard(
                    city = city,
                    home = home,
                    nowUtcMillis = shiftedNow,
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

        AnimatedVisibility(
            visible = inSelectionMode,
            enter = fadeIn(spring()) + slideInVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) { it },
            exit = fadeOut(spring()) + slideOutVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy)) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            val allSelected = selectedCities.size == cities.size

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
                                    selectedCities = emptySet()
                                    manualSelectionMode = false
                                } else {
                                    selectedCities = cities.map { it.key }.toSet()
                                }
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
                                manualSelectionMode = false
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
                                manualSelectionMode = false
                            },
                        ),
                        ToolbarAction(
                            icon = Icons.Rounded.Delete,
                            label = "Delete",
                            onClick = { showBatchDeleteConfirm = true },
                            tint = MaterialTheme.colorScheme.error,
                        ),
                    )
                )
            }
        }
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

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = timeFontSize,
                    lineHeight = timeFontSize,
                    lineHeightStyle = TightLines,
                    platformStyle = NoFontPadding,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                    fontFeatureSettings = "tnum"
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
                        lineHeightStyle = TightLines,
                        platformStyle = NoFontPadding,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = ink,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(bottom = amPmBottomPadding)
                )
            }
        }

    }
}

@Composable
private fun CityDial(
    cities: List<WorldCity>,
    nowUtcMillis: Long,
    measurer: TextMeasurer,
    modifier: Modifier = Modifier
) {
    // The dial's face is solid.
    val face = MaterialTheme.colorScheme.surfaceContainerHighest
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