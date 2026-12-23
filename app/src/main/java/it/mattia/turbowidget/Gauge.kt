package it.mattia.turbowidget

import android.graphics.*

/** Draws a circular temperature gauge. */
object Gauge {
    fun draw(temp: Float?, label: String, max: Float): Bitmap {
        val s = 360
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rect = RectF(24f, 24f, s - 24f, s - 24f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 26f; strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#262B3A")
        }
        c.drawArc(rect, 135f, 270f, false, p)
        if (temp != null) {
            val ratio = temp / max
            p.color = Color.parseColor(
                if (ratio < 0.6f) "#2EE6A8" else if (ratio < 0.8f) "#FFB020" else "#FF4D6A")
            c.drawArc(rect, 135f, 270f * ratio.coerceIn(0f, 1f), false, p)
        }
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; color = Color.WHITE; textSize = 92f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        c.drawText(temp?.let { "${it.toInt()}°" } ?: "--", s / 2f, s / 2f + 26f, t)
        t.textSize = 36f; t.color = Color.parseColor("#8B93A7"); t.letterSpacing = 0.1f
        c.drawText(label, s / 2f, s - 52f, t)
        return bmp
    }
}
