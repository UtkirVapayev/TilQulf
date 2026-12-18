package uz.tilqulf.app.core

/**
 * Progress zaxira nusxasi: SharedPreferences fayllarini oddiy matn formatiga yozish va qayta oʻqish.
 * Format: birinchi qator — [HEADER]; keyin har qator: fayl ⇥ kalit ⇥ tur ⇥ qiymat (tab, yangi qator va \ ekranlanadi).
 * Turlar: s — matn, i — Int, l — Long, f — Float, b — Boolean, S — matnlar toʻplami (elementlar \u001F bilan).
 */
object Backup {
    const val HEADER = "NowEnglish-backup 1"
    private const val SEP = '\u001F'

    fun encode(files: Map<String, Map<String, Any?>>): String = buildString {
        append(HEADER).append('\n')
        for ((file, map) in files.toSortedMap()) {
            for ((key, v) in map.toSortedMap()) {
                val (type, value) = when (v) {
                    is String -> "s" to v
                    is Int -> "i" to v.toString()
                    is Long -> "l" to v.toString()
                    is Float -> "f" to v.toString()
                    is Boolean -> "b" to v.toString()
                    is Set<*> -> "S" to v.map { it.toString() }.sorted().joinToString(SEP.toString())
                    else -> continue
                }
                append(esc(file)).append('\t').append(esc(key)).append('\t').append(type).append('\t').append(esc(value)).append('\n')
            }
        }
    }

    /** Notoʻgʻri fayl boʻlsa — null (hech narsa oʻzgartirilmaydi). */
    fun decode(text: String): Map<String, Map<String, Any>>? {
        val lines = text.split('\n')
        if (lines.firstOrNull()?.trim() != HEADER) return null
        val out = linkedMapOf<String, MutableMap<String, Any>>()
        for (line in lines.drop(1)) {
            if (line.isBlank()) continue
            val p = line.split('\t')
            if (p.size != 4) return null
            val file = unesc(p[0])
            val key = unesc(p[1])
            val raw = unesc(p[3])
            val v: Any = when (p[2]) {
                "s" -> raw
                "i" -> raw.toIntOrNull() ?: return null
                "l" -> raw.toLongOrNull() ?: return null
                "f" -> raw.toFloatOrNull() ?: return null
                "b" -> when (raw) { "true" -> true; "false" -> false; else -> return null }
                "S" -> if (raw.isEmpty()) emptySet<String>() else raw.split(SEP).toSet()
                else -> return null
            }
            out.getOrPut(file) { linkedMapOf() }[key] = v
        }
        return out
    }

    private fun esc(s: String) = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")

    private fun unesc(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    't' -> sb.append('\t')
                    'n' -> sb.append('\n')
                    else -> sb.append(s[i + 1])
                }
                i += 2
            } else {
                sb.append(c); i++
            }
        }
        return sb.toString()
    }
}
