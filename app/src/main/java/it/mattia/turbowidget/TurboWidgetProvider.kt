package it.mattia.turbowidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class TurboWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        // Battery only here: reading the CPU is slow and is left to the service.
        render(c, null)
    }

    companion object {
        fun render(c: Context, cpu: Float?) {
            val v = RemoteViews(c.packageName, R.layout.widget)
            v.setImageViewBitmap(R.id.cpu, Gauge.draw(cpu, "CPU", 95f))
            v.setImageViewBitmap(R.id.battery, Gauge.draw(Device.batteryTemp(c), "BATTERIA", 50f))

            val turbo = Device.isTurbo(c)
            v.setTextViewText(R.id.turbo, if (turbo) "⚡ TURBO ATTIVO" else "TURBO SPENTO")
            v.setInt(R.id.turbo, "setBackgroundResource",
                if (turbo) R.drawable.btn_on else R.drawable.btn_off)

            val toggle = Intent(c, MonitorService::class.java).setAction(MonitorService.TOGGLE)
            v.setOnClickPendingIntent(R.id.turbo, PendingIntent.getForegroundService(
                c, 1, toggle, PendingIntent.FLAG_IMMUTABLE))
            val open = Intent(c, MainActivity::class.java)
            v.setOnClickPendingIntent(R.id.gauges, PendingIntent.getActivity(
                c, 2, open, PendingIntent.FLAG_IMMUTABLE))

            AppWidgetManager.getInstance(c)
                .updateAppWidget(ComponentName(c, TurboWidgetProvider::class.java), v)
        }
    }
}
