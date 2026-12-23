package it.mattia.turbowidget

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.provider.Settings
import rikka.shizuku.Shizuku

object Device {
    fun hasShizuku(): Boolean = try {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (e: Exception) { false }

    /** Runs a command with shell privileges. Returns null on failure. */
    fun shell(cmd: String): String? {
        if (!hasShizuku()) return null
        return try {
            // newProcess is private in API 13, so it is called through reflection.
            val m = Shizuku::class.java.getDeclaredMethod(
                "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
            m.isAccessible = true
            val p = m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process
            val out = p.inputStream.bufferedReader().readText()
            if (p.waitFor() == 0) out else null
        } catch (e: Exception) { null }
    }

    fun batteryTemp(c: Context): Float? {
        val i = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val t = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
        return if (t > 0) t / 10f else null
    }

    /** Hottest CPU sensor (type 0) reported by the thermal service. */
    fun cpuTemp(): Float? {
        val out = shell("dumpsys thermalservice") ?: return null
        val current = out.substringAfter("Current temperatures from HAL", out)
            .substringBefore("Current cooling devices")
        return Regex("""mValue=([\d.]+), mType=0,""").findAll(current)
            .mapNotNull { it.groupValues[1].toFloatOrNull() }
            .filter { it > 0f && it < 150f }
            .maxOrNull()
    }

    // Vendor key: some Android versions refuse direct reads, so fall back to the shell.
    fun isTurbo(c: Context): Boolean {
        Learn.rules(c).firstOrNull()?.let { return Learn.get(it) == it.on }
        val value = try {
            Settings.System.getString(c.contentResolver, "power_mode")
        } catch (e: SecurityException) {
            shell("settings get system power_mode")?.trim()
        }
        return value == "high"
    }

    /** True only if the first value reads back as requested. */
    fun setTurbo(c: Context, on: Boolean): Boolean {
        val rules = Learn.rules(c)
        if (rules.isNotEmpty()) {
            rules.forEach { Learn.put(it, if (on) it.on else it.off) }
            val first = rules.first()
            val wanted = if (on) first.on else first.off
            return Learn.get(first) == (wanted ?: "null")
        }
        val value = if (on) "high" else "middle"
        shell("settings put system power_mode $value") ?: return false
        return shell("settings get system power_mode")?.trim() == value
    }
}
