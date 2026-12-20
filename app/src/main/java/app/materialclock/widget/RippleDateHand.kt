package app.materialclock.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The Ripple's second hand: the date, riding the rim.
 *
 * It is one picture that the clock turns once a minute, exactly like a second hand, so the date
 * glides round the dial without stopping. The date sits at the top of the picture, drawn along
 * the rim, and the small dot of the Ripple sits at the bottom, opposite it: as the picture turns,
 * the two always stay half a circle apart.
 */
object RippleDateHand {

    /** The text's height as a share of the dial's radius, and how far from the centre it rides. */
    private const val TEXT_SIZE = 0.20f
    private const val TEXT_DISTANCE = 0.72f

    /** Today's date as the dial writes it, e.g. "Fri 18". */
    fun dateText(): String {
        val locale = Locale.getDefault()
        val pattern = DateFormat.getBestDateTimePattern(locale, "EEEd")
        return SimpleDateFormat(pattern, locale).format(Date())
    }

    fun render(
        context: Context,
        colours: FaceRenderer.Colours,
        rMin: Float,
        dotLengthR: Float,
        dotWidthR: Float,
        pinDiameterR: Float,
        text: String = dateText(),
    ): Bitmap {
        val dotDistance = dotLengthR * rMin
        val dotRadius = dotWidthR * rMin / 2f
        val half = maxOf(dotDistance + dotRadius, TEXT_DISTANCE * rMin + TEXT_SIZE * rMin * 2.2f)
        val side = (2f * half).roundToInt().coerceAtLeast(2)

        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = side / 2f
        val cy = side / 2f

        // The dot, at the bottom of the picture.
        canvas.drawCircle(
            cx, cy + dotDistance, dotRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colours.secondHand },
        )

        // The date, at the top, centred on the line from the middle of the dial.
        val paint = TextInk.numeralPaint(context, TEXT_SIZE * rMin, width = 100f, weight = 600).apply {
            color = colours.onFace
        }
        val metrics = paint.fontMetrics
        val baseline = cy - TEXT_DISTANCE * rMin - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(text, cx - paint.measureText(text) / 2f, baseline, paint)

        // The pin, if this is the topmost hand.
        if (pinDiameterR > 0f) {
            canvas.drawCircle(
                cx, cy, pinDiameterR * rMin / 2f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colours.pin },
            )
        }
        return bitmap
    }
}