package it.mattia.turbowidget

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        status = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER; setTextColor(Color.WHITE) }
        val allow = Button(this).apply {
            text = "Autorizza Shizuku"
            setOnClickListener {
                if (Shizuku.pingBinder()) Shizuku.requestPermission(1)
                else Toast.makeText(context, "Avvia prima Shizuku", Toast.LENGTH_LONG).show()
            }
        }
        val start = Button(this).apply {
            text = "Avvia monitoraggio"
            setOnClickListener { startForegroundService(Intent(context, MonitorService::class.java)) }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            setBackgroundColor(Color.parseColor("#0E1018"))
            addView(status); addView(allow); addView(start)
        })
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        status.text = if (Device.hasShizuku()) "Shizuku collegato ✅" else "Shizuku non collegato ❌"
    }

    override fun onWindowFocusChanged(focus: Boolean) {
        super.onWindowFocusChanged(focus)
        if (focus) updateStatus()
    }
}
