package app.materialclock.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import app.materialclock.data.AnalogLook
import app.materialclock.data.ClockSettings
import app.materialclock.data.ColourSource
import app.materialclock.data.DarkMode
import app.materialclock.data.WidgetAppearance
import app.materialclock.data.WidgetConfig
import kotlin.math.roundToInt
import app.materialclock.ui.theme.toAmoledBlack

/**
 * The widget's colours, resolved without Compose.
 *
 * `ColorScheme` is a plain data class (only the *theming* composable is a composable), so the same
 * `Palette` entries and the same `toAmoledBlack` transform the app uses are reachable from a
 * `BroadcastReceiver`. That matters: "match the app" has to mean the identical colours, not an
 * approximation of them.
 */
object WidgetColours {

    fun resolve(context: Context, config: WidgetConfig, appSettings: ClockSettings): FaceRenderer.Colours {
        val scheme = scheme(context, config, appSettings)

        // Seven roles, not one accent repeated.
        //
        // Every one of these is drawn on the *neutral* surface family, and that is deliberate:
        // M3 guarantees contrast within a container/on-container pair and for the accent roles
        // against `surface`, but it guarantees nothing for tertiary-on-primaryContainer. So the
        // face stays a surface role, one that in a dynamic scheme is already wallpaper-tinted, and
        // the three hands are free to be genuinely different colours on top of it.
        //
        // The hands run primary → tertiary → secondary in that order, and the order is the point.
        // In a *dynamic* scheme `secondary` is a desaturated near-copy of `primary`, and putting
        // those two on the hour and minute hands makes the pair read as one colour. By contrast
        // `tertiary` is rotated well off the seed. So the two hands the eye actually reads take
        // primary and tertiary, and secondary goes to the second hand, which is a hairline in
        // motion and does not have to fight for separation.
        //
        // The minor indices drop to `onSurfaceVariant` so a dial with four numerals and eight dots
        // reads as two levels rather than twelve equal marks.
        val classic = FaceRenderer.Colours(
            face = scheme.surfaceContainerHigh.toArgb(),
            onFace = scheme.onSurface.toArgb(),
            minor = scheme.onSurfaceVariant.toArgb(),
            outline = scheme.outlineVariant.toArgb(),
            accent = scheme.primary.toArgb(),
            hourHand = scheme.primary.toArgb(),
            minuteHand = scheme.tertiary.toArgb(),
            secondHand = scheme.secondary.toArgb(),
            // Neutral, because the pin sits on top of all three hands and matching any one of them
            // would make that hand look severed at the centre.
            pin = scheme.onSurface.toArgb(),
        )
        if (config.look == AnalogLook.CLASSIC) return classic

        fun mix(a: Int, b: Int, t: Float) = ColorUtils.blendARGB(a, b, t)

        val dark = isDark(context, config, appSettings)
        val primary = scheme.primary.toArgb()

        // Classic ("Watch"): a deep dial on the pale card, mint numerals, a yellow-toned hour hand
        // and a blue-toned minute hand: all of them roles of the scheme, so a different wallpaper
        // or palette gives a different, equally matched watch. No fixed black or white.
        if (config.look == AnalogLook.WATCH) {
            val face = if (dark) {
                mix(cardSurface(scheme, true), primary, 0.22f)
            } else {
                mix(primary, scheme.onPrimaryContainer.toArgb(), 0.50f)
            }
            val numeral = if (dark) primary else scheme.primaryContainer.toArgb()
            val hour = if (dark) scheme.tertiary.toArgb() else scheme.tertiaryContainer.toArgb()
            val minute = if (dark) scheme.secondary.toArgb() else scheme.secondaryContainer.toArgb()
            return FaceRenderer.Colours(
                face = face,
                onFace = numeral,
                minor = mix(numeral, face, 0.50f),
                outline = mix(numeral, face, 0.80f),
                accent = primary,
                hourHand = hour,
                minuteHand = minute,
                secondHand = hour,
                pin = hour,
            )
        }

        // The finished designs (Ripple, Bold, Digit, Orbit, Day, Pebble) share one colour story,
        // vivid and clear in both modes:
        //   - the dial is a tinted surface (not grey, not black);
        //   - big numerals and the date badge take the full main colour in the dark (a bright
        //     tone on a deep dial) and the deepest tone of it in the light (a dark tone on a
        //     pale dial);
        //   - the hour hand is a quiet slate, the minute hand the lively colour, and the second
        //     hand and the dot that circles the rim use the tertiary colour.
        val face = if (dark) {
            mix(scheme.surfaceContainerHigh.toArgb(), primary, 0.12f)
        } else {
            mix(scheme.primaryContainer.toArgb(), scheme.surface.toArgb(), 0.55f)
        }
        val numeral = if (dark) primary else scheme.onPrimaryContainer.toArgb()
        val hour = if (dark) {
            mix(scheme.onSurfaceVariant.toArgb(), face, 0.30f)
        } else {
            scheme.onSurfaceVariant.toArgb()
        }
        val minute = if (dark) scheme.onPrimaryContainer.toArgb() else primary
        val second = scheme.tertiary.toArgb()
        val onFace = scheme.onSurface.toArgb()

        // Digit draws its big time in a tone only a little off the dial's own.
        val tonal = mix(face, numeral, 0.40f)

        return FaceRenderer.Colours(
            face = face,
            onFace = if (config.look == AnalogLook.BOLD) numeral else if (config.look == AnalogLook.DIGIT) tonal else onFace,
            minor = if (config.look == AnalogLook.DIGIT) tonal else mix(numeral, face, 0.55f),
            outline = mix(onFace, face, 0.85f),
            accent = primary,
            hourHand = hour,
            minuteHand = minute,
            secondHand = second,
            pin = second,
            orbitTop = primary,
            orbitOnTop = scheme.onPrimary.toArgb(),
            orbitBottom = scheme.secondary.toArgb(),
            orbitOnBottom = scheme.onSecondary.toArgb(),
            orbitRight = scheme.tertiary.toArgb(),
            orbitOnRight = scheme.onTertiary.toArgb(),
            orbitTrack = scheme.surfaceContainerHighest.toArgb(),
            // Day's badge: the full main colour, its text the scheme's own "on" colour.
            badge = primary,
            onBadge = scheme.onPrimary.toArgb(),
        )
    }

    /** The Material colour scheme a widget should draw with (app theme, wallpaper or palette). */
    /** Whether this widget is dark: its own choice first, then the app's, then the phone's. */
    fun isDark(context: Context, config: WidgetConfig, appSettings: ClockSettings): Boolean =
        when (config.appearance) {
            // This widget's own choice wins over the app and over the phone.
            WidgetAppearance.LIGHT -> false
            WidgetAppearance.DARK -> true
            WidgetAppearance.AUTO -> when {
                config.colour == ColourSource.FOLLOW_APP -> when (appSettings.theme.darkMode) {
                    DarkMode.SYSTEM -> systemDark(context)
                    DarkMode.LIGHT -> false
                    DarkMode.DARK -> true
                }
                else -> systemDark(context)
            }
        }

    /**
     * The tonal card behind a widget (Material 3): a pale tint of the main colour in light mode,
     * a deep one in dark mode. Never plain white or black.
     */
    fun cardSurface(scheme: ColorScheme, dark: Boolean): Int =
        if (dark) {
            ColorUtils.blendARGB(scheme.surfaceContainer.toArgb(), scheme.primary.toArgb(), 0.10f)
        } else {
            ColorUtils.blendARGB(scheme.primaryContainer.toArgb(), scheme.surface.toArgb(), 0.55f)
        }

    /** [cardSurface] for a widget's own scheme and light/dark setting. */
    fun card(context: Context, config: WidgetConfig, appSettings: ClockSettings): Int =
        cardSurface(scheme(context, config, appSettings), isDark(context, config, appSettings))

    /** Text on [card]: the scheme's "on primary container", dark on pale and pale on deep. */
    fun cardInk(context: Context, config: WidgetConfig, appSettings: ClockSettings): Int =
        scheme(context, config, appSettings).onPrimaryContainer.toArgb()

    fun scheme(context: Context, config: WidgetConfig, appSettings: ClockSettings): ColorScheme {
        val dark = isDark(context, config, appSettings)

        val base: ColorScheme = when {
            config.colour == ColourSource.FOLLOW_APP -> {
                val t = appSettings.theme
                if (t.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dynamic(context, dark)
                } else if (dark) t.palette.dark else t.palette.light
            }
            config.colour == ColourSource.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                dynamic(context, dark)
            // Below API 31 "wallpaper colours" has nothing to read, so it falls back to the picked
            // palette rather than to grey.
            else -> if (dark) config.palette.dark else config.palette.light
        }

        val amoled = config.colour == ColourSource.FOLLOW_APP && appSettings.theme.amoledBlack
        val scheme = if (dark && amoled) base.toAmoledBlack() else base
        return scheme
    }

    /** [color] with its own alpha scaled by [opacity], 0 (gone) to 1 (as it is). */
    fun withOpacity(color: Int, opacity: Float): Int {
        val o = opacity.coerceIn(0f, 1f)
        if (o >= 1f) return color
        return ColorUtils.setAlphaComponent(color, (android.graphics.Color.alpha(color) * o).roundToInt())
    }

    private fun dynamic(context: Context, dark: Boolean): ColorScheme =
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

    /**
     * The host's night mode, not the app's.
     *
     * A widget is drawn into the launcher's window, so it has to follow the *system's* mode even
     * when the app itself is pinned to light or dark. Otherwise a dark home screen carries a white
     * clock.
     */
    private fun systemDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
}