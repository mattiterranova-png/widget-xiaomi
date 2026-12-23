package it.mattia.turbowidget

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.*
import android.widget.Toast

class MonitorService : Service() {
    private val thread = HandlerThread("monitor").apply { start() }
    private val worker by lazy { Handler(thread.looper) }
    private val main = Handler(Looper.getMainLooper())

    private val tick = object : Runnable {
        override fun run() {
            if (getSystemService(PowerManager::class.java).isInteractive) refresh()
            worker.postDelayed(this, 5000)
        }
    }

    private fun refresh() = TurboWidgetProvider.render(this, Device.cpuTemp())

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("monitor", "Monitor", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "monitor")
            .setSmallIcon(R.drawable.ic_bolt)
            .setContentTitle("Turbo Widget attivo")
            .build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)

        val toggle = intent?.action == TOGGLE
        worker.removeCallbacks(tick)
        worker.post {
            if (toggle && !Device.setTurbo(!Device.isTurbo(this))) main.post {
                Toast.makeText(this, "Non riuscito: controlla Shizuku", Toast.LENGTH_LONG).show()
            }
            refresh()
            tick.run()
        }
        return START_STICKY
    }

    override fun onDestroy() { thread.quitSafely() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object { const val TOGGLE = "it.mattia.turbowidget.TOGGLE" }
}
