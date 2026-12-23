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
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(64, 96, 64, 96)
            addView(status); addView(allow); addView(start)
            addView(label("Il turbo non funziona? Insegnalo all'app"))
            val result = label("Parti con la modalità prestazioni SPENTA").apply { setTextIsSelectable(true) }
            fun run(job: () -> String) {
                result.text = "Un attimo..."
                Thread {
                    val message = job()
                    runOnUiThread { result.text = message }
                }.start()
            }
            fun button(title: String, action: () -> Unit) =
                addView(Button(context).apply { text = title; setOnClickListener { action() } })
            button("1. Memorizza (spenta)") { run { Learn.saveBefore(applicationContext) } }
            button("Apri impostazioni batteria") {
                try { startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY)) }
                catch (e: Exception) { result.text = "Aprile a mano da Impostazioni → Batteria" }
            }
            button("2. Confronta (accesa)") { run { Learn.compare(applicationContext) } }
            addView(result)

            addView(label("Tocca uno stile per usarlo"))
        }
        val names = mutableMapOf<Style, TextView>()
        fun mark() = names.forEach { (s, t) ->
            t.text = if (s == Widgets.style(this)) "✅ ${s.title}" else s.title
        }
        val d = resources.displayMetrics.density
        for (s in Style.values()) {
            val name = label(s.title)
            names[s] = name
            val preview = ImageView(this).apply {
                setImageBitmap(Renderer.draw(s, (300 * d).toInt(), (150 * d).toInt(), 52f, 33f, true))
                contentDescription = s.title
                setOnClickListener { Widgets.setStyle(context, s); mark() }
            }
            column.addView(name)
            column.addView(preview, LinearLayout.LayoutParams((300 * d).toInt(), (150 * d).toInt()))
        }
        mark()
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#3A4155"))
            addView(column)
        })
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
    }

    private fun label(value: String) = TextView(this).apply {
        text = value; textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        setPadding(0, 40, 0, 16)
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
