package app.materialclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import app.materialclock.MainActivity
import app.materialclock.alarm.Notifications
import app.materialclock.ui.Tab
import app.materialclock.R
import app.materialclock.data.ClockSettings
import app.materialclock.data.ClockStore
import app.materialclock.core.WorldCity
import app.materialclock.data.WidgetBackground
import app.materialclock.data.WidgetConfig
import java.io.ByteArrayOutputStream
import java.time.ZoneId
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.flow.first

/**
 * Draws the World Clock widget: two panels side by side (or one above the other when the widget
 * is close to square), your first city on the left and your second city on the right.
 *
 * Material 3 colours: the first panel uses `primaryContainer`, the second `primary`, so the
 * pair reads as one light and one dark half in any theme, always with enough contrast.
 */
object WorldClockRenderer {

    private const val DATE_MIN_PANEL_HEIGHT_DP = 100f
    private const val AMPM_MIN_PANEL_WIDTH_DP = 80f
    private const val ONE_ROW_MAX_HEIGHT_DP = 100f

    private class Side(val label: String, val zone: ZoneId)

    suspend fun update(context: Context, manager: AppWidgetManager, appWidgetId: Int) =
        WidgetRefresh.serialized(appWidgetId) {
        val store = ClockStore(context)
        val settings = store.settingsNow()
        val config = store.widgetConfigNow(appWidgetId) ?: WidgetConfig()
        val cities = store.cities.first()
            .sortedWith(
                compareByDescending<WorldCity> { it.pinnedAt != null }
                    .thenByDescending { it.pinnedAt ?: 0L }
                    .thenBy { it.city },
            )

        val home = settings.world.homeZoneOverride
            ?.let { runCatching { ZoneId.of(it) }.getOrNull() }
            ?: ZoneId.systemDefault()
        val homeSide = Side("Home", home)

        // 1. The cities chosen in this widget's settings (Home is one of the choices).
        val chosen = config.cityKeys.mapNotNull { key ->
            if (key == HOME_CITY_KEY) homeSide
            else cities.firstOrNull { worldCityKey(it) == key }?.let { Side(it.city, it.zone) }
        }

        // 2. Whatever is missing is filled from the app: its first two cities, or Home next to
        //    the only city there is.
        val fallback = if (cities.size >= 2) cities.take(2).map { Side(it.city, it.zone) }
        else listOf(homeSide) + cities.map { Side(it.city, it.zone) }

        val sides = (chosen + fallback + Side("UTC", ZoneId.of("UTC")))
            .distinctBy { it.label + it.zone.id }
            .take(2)

        val options = WidgetRefresh.optionsFor(context, manager, appWidgetId)
        WidgetRefresh.push(context, manager, appWidgetId) { build(context, settings, config, sides[0], sides[1], options) }
    }

    /**
     * The widget as the editor's live preview shows it: one size, [w] by [h] pixels, with the two
     * cities chosen exactly as [update] chooses them.
     */
    fun previewViews(
        context: Context,
        settings: ClockSettings,
        config: WidgetConfig,
        cities: List<WorldCity>,
        w: Int,
        h: Int,
    ): RemoteViews {
        val ordered = cities.sortedWith(
            compareByDescending<WorldCity> { it.pinnedAt != null }
                .thenByDescending { it.pinnedAt ?: 0L }
                .thenBy { it.city },
        )
        val home = settings.world.homeZoneOverride
            ?.let { runCatching { ZoneId.of(it) }.getOrNull() }
            ?: ZoneId.systemDefault()
        val homeSide = Side("Home", home)
        val chosen = config.cityKeys.mapNotNull { key ->
            if (key == HOME_CITY_KEY) homeSide
            else ordered.firstOrNull { worldCityKey(it) == key }?.let { Side(it.city, it.zone) }
        }
        val fallback = if (ordered.size >= 2) ordered.take(2).map { Side(it.city, it.zone) }
        else listOf(homeSide) + ordered.map { Side(it.city, it.zone) }
        val sides = (chosen + fallback + Side("UTC", ZoneId.of("UTC")))
            .distinctBy { it.label + it.zone.id }
            .take(2)
        return one(context, settings, config, sides[0], sides[1], w, h)
    }

    /** [sizePx], or smaller if [text] would be wider than [maxWidth] at that size (never below 60%). */
    private fun fitCityPx(context: Context, text: String, sizePx: Float, maxWidth: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.google_sans_flex)
            fontVariationSettings = "'wght' 600"
            textSize = sizePx
        }
        val width = paint.measureText(text)
        return if (width <= maxWidth) sizePx else (sizePx * maxWidth / width).coerceAtLeast(sizePx * 0.60f)
    }

    private fun build(
        context: Context,
        settings: ClockSettings,
        config: WidgetConfig,
        left: Side,
        right: Side,
        options: Bundle,
    ): RemoteViews {
        val density = context.resources.displayMetrics.density
        fun px(dp: Float) = (dp * density).roundToInt().coerceAtLeast(1)

        val sizes: List<SizeF> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                ?.takeIf { it.isNotEmpty() }
                ?: emptyList()
        } else {
            emptyList()
        }

        if (sizes.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val map = sizes.associateWith { size ->
                one(context, settings, config, left, right, px(size.width), px(size.height))
            }
            return RemoteViews(map)
        }

        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
        val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minW)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minH)
        val portrait = one(context, settings, config, left, right, px(minW.toFloat()), px(maxH.toFloat()))
        val landscape = one(context, settings, config, left, right, px(maxW.toFloat()), px(minH.toFloat()))
        return RemoteViews(landscape, portrait)
    }

    /** One size, kept a little inside its cell (see [WidgetInset]). */
    private fun one(
        context: Context,
        settings: ClockSettings,
        config: WidgetConfig,
        left: Side,
        right: Side,
        w: Int,
        h: Int,
    ): RemoteViews {
        val m = WidgetInset.px(context)
        val views = oneInner(context, settings, config, left, right, (w - 2 * m).coerceAtLeast(1), (h - 2 * m).coerceAtLeast(1))
        views.setViewPadding(android.R.id.background, m, m, m, m)
        return views
    }

    private fun oneInner(
        context: Context,
        settings: ClockSettings,
        config: WidgetConfig,
        left: Side,
        right: Side,
        w: Int,
        h: Int,
    ): RemoteViews {
        val d = context.resources.displayMetrics.density
        val horizontal = w >= 1.3f * h
        val panelW = if (horizontal) w / 2f else w.toFloat()
        val panelH = if (horizontal) h.toFloat() else h / 2f
        val pwDp = panelW / d
        val phDp = panelH / d

        val is24 = DateFormat.is24HourFormat(context)
        val showDate = phDp >= DATE_MIN_PANEL_HEIGHT_DP
        // The 2x1 widget: narrow panels side by side. There AM/PM goes on a line of its own under
        // the time, so it no longer takes room from the time, which can then be bigger and bolder.
        val stacked = horizontal && pwDp < 110f
        val showAmpm = !is24 && (stacked || pwDp >= AMPM_MIN_PANEL_WIDTH_DP)

        // Text sizes: the time is as big as the panel's width and height allow; city and date
        // hang off it in fixed proportions.
        // A narrow panel (the 2x1 widget) gets proportionally bigger city names and a smaller
        // AM/PM, so the words stay readable at that size.
        val compact = pwDp < 110f
        val timeWidthEm = (if (compact) 2.65f else 2.8f) + (if (showAmpm) (if (compact) 0.50f else 0.62f) else 0f)
        val heightEm = 0.85f + 0.50f + (if (showDate) 0.44f else 0f)
        // Stacked: the widest time ("10:45") sets the width, and the three lines (name, time, AM/PM)
        // set the height; whichever allows less decides.
        val stackedLines = 0.40f * 1.2f + 1.0f + (if (showAmpm) 0.42f * 1.2f else 0f)
        val timePx = if (stacked) {
            min(panelW * 0.94f / 2.62f, panelH * 0.92f / stackedLines)
        } else {
            min(panelW * (if (compact) 1.0f else 0.96f) / timeWidthEm, panelH * 0.84f / heightEm)
        }
        val cityPx = timePx * (if (stacked) 0.40f else if (compact) 0.52f else 0.40f)
        val datePx = timePx * 0.34f
        val ampmPx = timePx * (if (stacked) 0.42f else if (compact) 0.42f else 0.46f)

        val scheme = WidgetColours.scheme(context, config, settings)
        val filled = config.background == WidgetBackground.FILLED
        // Two panels, as in the reference: the main colour's container on the left and the
        // tertiary colour on the right. In dark mode the left one goes deep and the right one
        // stays light, so the two still read as a pair.
        val dark = WidgetColours.isDark(context, config, settings)
        val panelA = if (dark) scheme.surfaceContainerHigh else scheme.primaryContainer
        val panelB = if (dark) scheme.tertiary else scheme.tertiaryContainer
        val bgA = WidgetColours.withOpacity(panelA.toArgb(), config.backgroundOpacity)
        val bgB = WidgetColours.withOpacity(panelB.toArgb(), config.backgroundOpacity)
        // With no card the text sits on the wallpaper, so both halves use the plain text colour.
        val onA = if (!filled) scheme.onSurface.toArgb() else if (dark) scheme.onSurface.toArgb() else scheme.onPrimaryContainer.toArgb()
        val timeA = if (filled) scheme.tertiary.toArgb() else scheme.onSurface.toArgb()
        val onB = if (!filled) scheme.onSurface.toArgb() else if (dark) scheme.onTertiary.toArgb() else scheme.onTertiaryContainer.toArgb()
        val timeB = onB

        val views = RemoteViews(
            context.packageName,
            when {
                stacked -> R.layout.widget_world_compact
                horizontal -> R.layout.widget_world_row
                else -> R.layout.widget_world_col
            },
        )

        val radius = WidgetCorner.radius(w.toFloat(), h.toFloat(), h / d < ONE_ROW_MAX_HEIGHT_DP)
        if (filled) {
            views.setViewVisibility(R.id.world_bg, View.VISIBLE)
            views.setImageViewIcon(R.id.world_bg, background(bgA, bgB, w, h, radius, horizontal).toIcon())
        } else {
            views.setViewVisibility(R.id.world_bg, View.GONE)
        }

        val datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMM")

        fun panel(side: Side, color: Int, timeColor: Int, city: Int, date: Int, time: Int, ampm: Int) {
            views.setTextViewText(city, side.label)
            views.setTextColor(city, color)
            // A name too long for its half is shrunk until it fits, and only then cut with "...".
            // It gets 80% of the half, not all of it: the capsule's rounded ends cut into the top
            // corners, so a name that fills its half pokes out past the curve. Scrolling text cannot be had in a widget: the launcher
            // decides when a view moves, and asking for it (setSelected) is not allowed on a
            // widget's views, which made the whole widget fail to load.
            views.setTextViewTextSize(city, TypedValue.COMPLEX_UNIT_PX, fitCityPx(context, side.label, cityPx, panelW * 0.80f))

            views.setString(time, "setTimeZone", side.zone.id)
            views.setCharSequence(time, "setFormat12Hour", if (is24) "HH:mm" else "h:mm")
            views.setCharSequence(time, "setFormat24Hour", "HH:mm")
            views.setTextColor(time, timeColor)
            views.setTextViewTextSize(time, TypedValue.COMPLEX_UNIT_PX, timePx)

            if (showAmpm) {
                views.setViewVisibility(ampm, View.VISIBLE)
                views.setString(ampm, "setTimeZone", side.zone.id)
                views.setCharSequence(ampm, "setFormat12Hour", "a")
                views.setCharSequence(ampm, "setFormat24Hour", "a")
                views.setTextColor(ampm, timeColor)
                views.setTextViewTextSize(ampm, TypedValue.COMPLEX_UNIT_PX, ampmPx)
            } else {
                views.setViewVisibility(ampm, View.GONE)
            }

            if (showDate) {
                views.setViewVisibility(date, View.VISIBLE)
                views.setString(date, "setTimeZone", side.zone.id)
                views.setCharSequence(date, "setFormat12Hour", datePattern)
                views.setCharSequence(date, "setFormat24Hour", datePattern)
                views.setTextColor(date, color)
                views.setTextViewTextSize(date, TypedValue.COMPLEX_UNIT_PX, datePx)
            } else {
                views.setViewVisibility(date, View.GONE)
            }
        }
        panel(left, onA, timeA, R.id.p1_city, R.id.p1_date, R.id.p1_time, R.id.p1_ampm)
        panel(right, onB, timeB, R.id.p2_city, R.id.p2_date, R.id.p2_time, R.id.p2_ampm)

        views.setOnClickPendingIntent(
            android.R.id.background,
            PendingIntent.getActivity(
                context,
                1,
                // Opens the app on the World Clock tab.
                Intent(context, MainActivity::class.java).putExtra(Notifications.EXTRA_TAB, Tab.WORLD.key),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        return views
    }

    /**
     * Two rounded halves in one rounded outline. The whole shape is drawn in the first colour,
     * then the second half is drawn over it with a plain rectangle clip, so the outer corners
     * stay smooth.
     */
    private fun background(a: Int, b: Int, w: Int, h: Int, radius: Float, horizontal: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = a })
        canvas.save()
        if (horizontal) canvas.clipRect(w / 2f, 0f, w.toFloat(), h.toFloat())
        else canvas.clipRect(0f, h / 2f, w.toFloat(), h.toFloat())
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = b })
        canvas.restore()
        return bmp
    }

    /** Lossless WEBP wrapped as data, same trick (and reason) as in ClockWidgetRenderer. */
    private fun Bitmap.toIcon(): Icon {
        val out = ByteArrayOutputStream(64 * 1024)
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSLESS
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        compress(format, 100, out)
        val bytes = out.toByteArray()
        return Icon.createWithData(bytes, 0, bytes.size)
    }
}

/** The key a World Clock widget stores for "my home time zone". */
internal const val HOME_CITY_KEY = "home"

/** The key a World Clock widget stores for one of the app's cities. */
internal fun worldCityKey(city: WorldCity): String = "${city.zone.id}|${city.city}"