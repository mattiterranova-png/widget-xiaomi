package it.mattia.turbowidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import kotlin.math.max
import kotlin.math.min

object Widgets {
    @Volatile private var lastCpu: Float? = null

    // Provider and default size in dp, used until the launcher reports the real one.
    private val kinds = listOf(
        Triple(SmallWidget::class.java, 150, 150),
        Triple(TurboWidgetProvider::class.java, 320, 160),
        Triple(LargeWidget::class.java, 320, 320))

    fun style(c: Context): Style {
        val name = c.getSharedPreferences("ui", Context.MODE_PRIVATE).getString("style", null)
        return Style.values().firstOrNull { it.name == name } ?: Style.NEON
    }

    fun setStyle(c: Context, s: Style) {
        c.getSharedPreferences("ui", Context.MODE_PRIVATE).edit().putString("style", s.name).apply()
        render(c)
    }

    fun render(c: Context, cpu: Float? = lastCpu) {
        lastCpu = cpu
        val manager = AppWidgetManager.getInstance(c)
        val style = style(c)
        val battery = Device.batteryTemp(c)
        val turbo = Device.isTurbo(c)
        val density = c.resources.displayMetrics.density

        val toggle = PendingIntent.getForegroundService(c, 1,
            Intent(c, MonitorService::class.java).setAction(MonitorService.TOGGLE),
            PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(c, 2,
            Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

        for ((provider, defaultW, defaultH) in kinds) {
            for (id in manager.getAppWidgetIds(ComponentName(c, provider))) {
                val options = manager.getAppWidgetOptions(id)
                // In portrait the real size is minimum width by maximum height.
                val wDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: defaultW
                val hDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: defaultH
                // Cap the bitmap so a large widget stays within the RemoteViews limit.
                val scale = min(density, 1000f / max(wDp, hDp))
                val bitmap = Renderer.draw(style,
                    max(1, (wDp * scale).toInt()), max(1, (hDp * scale).toInt()), cpu, battery, turbo)
                val v = RemoteViews(c.packageName, R.layout.widget)
                v.setImageViewBitmap(R.id.image, bitmap)
                v.setOnClickPendingIntent(R.id.open, open)
                v.setOnClickPendingIntent(R.id.turbo, toggle)
                manager.updateAppWidget(id, v)
            }
        }
    }
}

abstract class BaseWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = Widgets.render(c)
    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, options: Bundle) =
        Widgets.render(c)
}

class SmallWidget : BaseWidget()
class TurboWidgetProvider : BaseWidget()
class LargeWidget : BaseWidget()
