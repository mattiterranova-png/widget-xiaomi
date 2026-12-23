package it.mattia.turbowidget

import android.graphics.*
import kotlin.math.min

enum class Style(
    val title: String, val bg: String, val text: String, val dim: String,
    val track: String, val btnStart: String, val btnEnd: String
) {
    NEON("Neon", "#F20E1018", "#FFFFFF", "#8B93A7", "#262B3A", "#FF6A00", "#FF2D6F"),
    CHIARO("Chiaro", "#F5FFFFFF", "#111420", "#6B7280", "#E5E7EF", "#2563EB", "#7C3AED"),
    VETRO("Vetro", "#59000000", "#FFFFFF", "#D0D4DE", "#40FFFFFF", "#0891B2", "#2563EB"),
    BARRE("Barre", "#F2151A23", "#FFFFFF", "#8B93A7", "#2A3140", "#059669", "#0D9488"),
    MINIMAL("Minimal", "#FF000000", "#FFFFFF", "#6B6B6B", "#1C1C1C", "#B91C1C", "#B91C1C"),
    GAMING("Gaming", "#F20A0014", "#00F0FF", "#B48CFF", "#2A1650", "#C026D3", "#E11D48")
}

/** Draws the whole widget at any size. The bottom 30% is the turbo button. */
object Renderer {
    fun draw(s: Style, w: Int, h: Int, cpu: Float?, battery: Float?, turbo: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val u = min(w, h).toFloat()
        val pad = u * 0.06f
        val radius = if (s == Style.GAMING) u * 0.05f else u * 0.14f
        c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, fill(s.bg))
        if (s == Style.GAMING) {
            val border = fill("#00F0FF").apply { style = Paint.Style.STROKE; strokeWidth = u * 0.012f }
            c.drawRoundRect(RectF(pad / 3, pad / 3, w - pad / 3, h - pad / 3), radius, radius, border)
        }

        val area = RectF(pad, pad, w - pad, h * 0.70f)
        val side = area.width() >= area.height() * 1.1f
        val first = RectF(area)
        val second = RectF(area)
        if (side) {
            first.right = area.centerX(); second.left = area.centerX()
        } else {
            first.bottom = area.centerY(); second.top = area.centerY()
        }
        cell(c, s, first, cpu, "CPU", 95f)
        cell(c, s, second, battery, "BATT", 50f)

        val btn = RectF(pad, h * 0.72f, w - pad, h - pad)
        val bp = fill(if (turbo) s.btnStart else s.track)
        if (turbo) bp.shader = LinearGradient(btn.left, 0f, btn.right, 0f,
            Color.parseColor(s.btnStart), Color.parseColor(s.btnEnd), Shader.TileMode.CLAMP)
        val br = if (s == Style.GAMING) u * 0.03f else btn.height() / 2
        c.drawRoundRect(btn, br, br, bp)
        val label = if (turbo) "⚡ TURBO ON" else "TURBO OFF"
        val color = if (turbo) "#FFFFFF" else s.text
        text(c, label, btn.centerX(), btn.centerY(), btn.height() * 0.42f, color, btn.width() * 0.9f)
        return bmp
    }

    private fun cell(c: Canvas, s: Style, r: RectF, temp: Float?, name: String, max: Float) {
        val value = temp?.let { "${it.toInt()}°" } ?: "--"
        val ratio = ((temp ?: 0f) / max).coerceIn(0f, 1f)
        val heat = if (ratio < 0.6f) "#10B981" else if (ratio < 0.8f) "#F59E0B" else "#EF4444"
        val cx = r.centerX()
        val cy = r.centerY()
        val m = min(r.width(), r.height())

        when (s) {
            Style.MINIMAL -> {
                text(c, value, cx, cy - m * 0.10f, m * 0.55f, if (ratio < 0.8f) s.text else heat, r.width() * 0.9f)
                text(c, name, cx, cy + m * 0.32f, m * 0.14f, s.dim, r.width() * 0.9f)
            }
            Style.BARRE -> {
                val left = r.left + r.width() * 0.08f
                val width = r.width() * 0.84f
                text(c, name, cx, cy - m * 0.30f, m * 0.14f, s.dim, width)
                text(c, value, cx, cy - m * 0.03f, m * 0.34f, s.text, width)
                val bar = RectF(left, cy + m * 0.22f, left + width, cy + m * 0.34f)
                c.drawRoundRect(bar, bar.height() / 2, bar.height() / 2, fill(s.track))
                if (temp != null) {
                    bar.right = left + width * ratio
                    c.drawRoundRect(bar, bar.height() / 2, bar.height() / 2, fill(heat))
                }
            }
            else -> {
                val rad = m * 0.42f
                val oval = RectF(cx - rad, cy - rad, cx + rad, cy + rad)
                val p = fill(s.track).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = rad * if (s == Style.VETRO) 0.08f else 0.16f
                    strokeCap = if (s == Style.GAMING) Paint.Cap.BUTT else Paint.Cap.ROUND
                }
                if (s == Style.GAMING) {
                    for (i in 0 until 18) {
                        p.color = Color.parseColor(if (temp != null && i < ratio * 18) heat else s.track)
                        c.drawArc(oval, 135f + i * 15f, 11f, false, p)
                    }
                } else {
                    c.drawArc(oval, 135f, 270f, false, p)
                    if (temp != null) {
                        p.color = Color.parseColor(heat)
                        c.drawArc(oval, 135f, 270f * ratio, false, p)
                    }
                }
                text(c, value, cx, cy, rad * 0.58f, s.text, rad * 1.5f)
                text(c, name, cx, cy + rad * 0.68f, rad * 0.22f, s.dim, rad * 1.2f)
            }
        }
    }

    private fun fill(color: String) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.parseColor(color) }

    /** Centred text, shrunk if it does not fit. */
    private fun text(c: Canvas, t: String, x: Float, y: Float, size: Float, color: String, maxW: Float) {
        val p = fill(color).apply {
            textAlign = Paint.Align.CENTER; textSize = size
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val width = p.measureText(t)
        if (width > maxW) p.textSize = size * maxW / width
        c.drawText(t, x, y - (p.ascent() + p.descent()) / 2, p)
    }
}
