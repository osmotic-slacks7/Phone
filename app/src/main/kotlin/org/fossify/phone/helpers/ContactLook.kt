package org.fossify.phone.helpers

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperTextColor
import kotlin.math.abs

/** One UI style avatars and rounded cards for the Contacts tab. */
object ContactLook {
    private val palette = intArrayOf(
        0xFFF28B82.toInt(), // coral
        0xFF8AB4F8.toInt(), // blue
        0xFF81C995.toInt(), // green
        0xFFFDC671.toInt(), // amber
        0xFFC58AF9.toInt(), // purple
        0xFF6FD3E6.toInt(), // cyan
        0xFFF6A97A.toInt(), // orange
        0xFFA0B4E8.toInt(), // periwinkle
    )

    fun colorFor(name: String): Int {
        val key = name.trim().lowercase()
        if (key.isEmpty()) return palette[1]
        return palette[abs(key.hashCode()) % palette.size]
    }

    fun initials(name: String, max: Int = 2): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() && it.first().isLetterOrDigit() }
        if (words.isEmpty()) return ""
        val letters = if (words.size == 1 || max == 1) {
            words.first().take(1)
        } else {
            "${words.first().take(1)}${words.last().take(1)}"
        }
        return letters.uppercase()
    }

    /** Filled pastel circle with up to two initials, as in the Samsung contacts list. */
    fun initialsAvatar(context: Context, name: String, sizePx: Int): Drawable {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorFor(name) }
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, fill)
        drawCentredText(canvas, initials(name), sizePx, if (initials(name).length > 1) 0.36f else 0.44f)
        return BitmapDrawable(context.resources, bitmap)
    }

    /** Thin white ring with one initial, used on the favourite tiles. */
    fun ringAvatar(context: Context, name: String, sizePx: Int): Drawable {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = sizePx / 64f + 1f
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 170)
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - stroke, ring)
        drawCentredText(canvas, initials(name, 1), sizePx, 0.5f)
        return BitmapDrawable(context.resources, bitmap)
    }

    private fun drawCentredText(canvas: Canvas, text: String, sizePx: Int, scale: Float) {
        if (text.isEmpty()) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = sizePx * scale
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val y = sizePx / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(text, sizePx / 2f, y, paint)
    }

    private fun isLight(color: Int) = ColorUtils.calculateLuminance(color) > 0.5

    /** One UI puts white cards on a light grey page, and lighter cards on a dark page. */
    fun pageColor(context: Context): Int {
        val background = context.getProperBackgroundColor()
        return if (isLight(background)) {
            ColorUtils.blendARGB(background, context.getProperTextColor(), 0.05f)
        } else {
            background
        }
    }

    fun cardColor(context: Context): Int {
        val background = context.getProperBackgroundColor()
        return if (isLight(background)) {
            ColorUtils.blendARGB(background, Color.WHITE, 0.7f)
        } else {
            ColorUtils.blendARGB(background, context.getProperTextColor(), 0.07f)
        }
    }

    fun dividerColor(context: Context): Int {
        return ColorUtils.setAlphaComponent(context.getProperTextColor(), 40)
    }

    fun cardBackground(color: Int, radiusPx: Float, roundTop: Boolean = true, roundBottom: Boolean = true): Drawable {
        val top = if (roundTop) radiusPx else 0f
        val bottom = if (roundBottom) radiusPx else 0f
        return GradientDrawable().apply {
            setColor(color)
            cornerRadii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
        }
    }

    fun tileBackground(name: String, radiusPx: Float): Drawable {
        val base = colorFor(name)
        val light = ColorUtils.blendARGB(base, Color.WHITE, 0.25f)
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(light, base)).apply {
            cornerRadius = radiusPx
        }
    }
}
