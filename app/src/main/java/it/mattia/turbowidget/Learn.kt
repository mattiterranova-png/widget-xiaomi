package it.mattia.turbowidget

import android.content.Context
import java.io.File

/** Finds which system values change when performance mode is switched on by hand. */
object Learn {
    data class Rule(val space: String, val key: String, val off: String?, val on: String?)

    private val relevant = Regex("power|perf|thermal|turbo", RegexOption.IGNORE_CASE)
    private val noise = Regex("time|count|last|stamp", RegexOption.IGNORE_CASE)

    private fun read(): Map<Pair<String, String>, String>? {
        val out = Device.shell(
            "settings list system; echo @@; settings list secure; echo @@; settings list global; echo @@; getprop")
            ?: return null
        val spaces = listOf("system", "secure", "global", "prop")
        val values = mutableMapOf<Pair<String, String>, String>()
        out.split("@@\n").forEachIndexed { i, block ->
            val line = if (i == 3) Regex("""^\[(persist\.[^\]]+)]: \[(.*)]$""")
                       else Regex("""^([A-Za-z0-9_.:\-]+)=(.*)$""")
            block.lines().forEach { l ->
                line.find(l)?.let { values[spaces[i] to it.groupValues[1]] = it.groupValues[2] }
            }
        }
        return values
    }

    private fun snapshot(c: Context) = File(c.filesDir, "before.txt")

    fun saveBefore(c: Context): String {
        val values = read() ?: return "Errore: Shizuku non risponde"
        snapshot(c).writeText(values.entries.joinToString("\n") {
            "${it.key.first}\t${it.key.second}\t${it.value}"
        })
        return "Fatto ✅ Ora attiva la modalità prestazioni a mano, poi torna qui e premi 2."
    }

    fun compare(c: Context): String {
        if (!snapshot(c).exists()) return "Prima premi il pulsante 1"
        val after = read() ?: return "Errore: Shizuku non risponde"
        val before = snapshot(c).readLines().map { it.split("\t", limit = 3) }
            .filter { it.size == 3 }.associate { (it[0] to it[1]) to it[2] }
        snapshot(c).delete()
        val changed = (before.keys + after.keys)
            .filter { before[it] != after[it] && !noise.containsMatchIn(it.second) }
            .map { Rule(it.first, it.second, before[it], after[it]) }
        val rules = changed.filter { relevant.containsMatchIn(it.key) }
        // Settings go first: the first rule is the one used to read the current state.
            .sortedBy { it.space == "prop" }
        prefs(c).edit().putString("rules", rules.joinToString("\n") {
            "${it.space}\t${it.key}\t${it.off ?: "null"}\t${it.on ?: "null"}"
        }).apply()
        val list = changed.joinToString("\n") { "${it.space} ${it.key}: ${it.off} → ${it.on}" }
        return when {
            changed.isEmpty() -> "Non è cambiato niente. La modalità era spenta al passo 1 e accesa al passo 2?"
            rules.isEmpty() -> "Nessun valore riconosciuto. Mandami uno screenshot:\n\n$list"
            else -> "Imparato ✅ Spegni la modalità a mano e prova il turbo. Se non va, mandami uno screenshot:\n\n$list"
        }
    }

    private fun prefs(c: Context) = c.getSharedPreferences("turbo", Context.MODE_PRIVATE)

    fun rules(c: Context): List<Rule> = prefs(c).getString("rules", "").orEmpty().lines()
        .map { it.split("\t") }.filter { it.size == 4 }
        .map { Rule(it[0], it[1], it[2].takeIf { v -> v != "null" }, it[3].takeIf { v -> v != "null" }) }

    private fun quote(v: String) = "'" + v.replace("'", "'\\''") + "'"

    fun get(r: Rule): String? {
        val cmd = if (r.space == "prop") "getprop ${quote(r.key)}" else "settings get ${r.space} ${quote(r.key)}"
        return Device.shell(cmd)?.trim()
    }

    fun put(r: Rule, value: String?) {
        Device.shell(when {
            r.space == "prop" -> "setprop ${quote(r.key)} ${quote(value.orEmpty())}"
            value == null -> "settings delete ${r.space} ${quote(r.key)}"
            else -> "settings put ${r.space} ${quote(r.key)} ${quote(value)}"
        })
    }
}
