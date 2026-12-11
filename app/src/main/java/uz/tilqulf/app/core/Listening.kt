package uz.tilqulf.app.core

/** Soʻzlovchi ovozi: jinsi va aksent (GB / US / AU). */
data class VoiceSpec(val speaker: String, val female: Boolean, val accent: String)

data class ScriptLine(val speaker: String, val text: String)

data class ListeningSection(
    val id: String,
    val title: String,
    val part: Int,
    val level: String,
    val limit: Int,
    val context: String,
    val voices: List<VoiceSpec>,
    val lines: List<ScriptLine>,
    val questions: List<ReadingQuestion>,
) {
    val transcript: String get() = lines.joinToString("\n") { it.text }

    /** IELTS koʻrsatmasi: "NO MORE THAN TWO WORDS AND/OR A NUMBER". */
    val instruction: String
        get() = when (limit) {
            1 -> "Write ONE WORD AND/OR A NUMBER for each answer."
            2 -> "Write NO MORE THAN TWO WORDS AND/OR A NUMBER for each answer."
            else -> "Write NO MORE THAN $limit WORDS AND/OR A NUMBER for each answer."
        }
}

object ListeningParser {
    fun parse(text: String): List<ListeningSection> {
        val result = mutableListOf<ListeningSection>()
        var id: String? = null
        val meta = mutableMapOf<String, String>()
        val voices = mutableListOf<VoiceSpec>()
        val lines = mutableListOf<ScriptLine>()
        val raw = mutableListOf<List<String>>()
        var inQuestions = false

        fun flush() {
            val sid = id ?: return
            val limit = meta["limit"]?.toIntOrNull() ?: 2
            val questions = raw.mapNotNull { f ->
                when (f[0].uppercase()) {
                    "GAP" -> if (f.size >= 4) {
                        GapQuestion(f[1], f[2].split("/").map { it.trim() }.filter { it.isNotEmpty() }, f[3], limit, strict = true)
                    } else null
                    "MCQ" -> if (f.size >= 5) {
                        val opts = f[2].split(";;").map { it.trim() }
                        val idx = (f[3].toIntOrNull() ?: 0) - 1
                        if (idx in opts.indices) ChoiceQuestion(f[1], opts, idx, f[4]) else null
                    } else null
                    else -> null
                }
            }
            result += ListeningSection(
                id = sid,
                title = meta["title"] ?: sid,
                part = meta["part"]?.toIntOrNull() ?: 1,
                level = meta["level"] ?: "B1",
                limit = limit,
                context = meta["context"] ?: "",
                voices = voices.toList(),
                lines = lines.toList(),
                questions = questions,
            )
            meta.clear(); voices.clear(); lines.clear(); raw.clear()
            inQuestions = false
        }

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            if (line.startsWith("===")) {
                flush()
                id = line.removePrefix("===").trim()
                continue
            }
            if (id == null) continue
            if (line == "---") { inQuestions = true; continue }
            if (inQuestions) {
                raw += line.split("|").map { it.trim() }
                continue
            }
            if (line.startsWith(">")) {
                val body = line.removePrefix(">").trim()
                val idx = body.indexOf(':')
                if (idx > 0) lines += ScriptLine(body.substring(0, idx).trim(), body.substring(idx + 1).trim())
                continue
            }
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx).trim().lowercase()
            val value = line.substring(idx + 1).trim()
            if (key == "voice") {
                val f = value.split("|").map { it.trim() }
                if (f.size >= 3) voices += VoiceSpec(f[0], f[1].equals("f", ignoreCase = true), f[2].uppercase())
            } else {
                meta[key] = value
            }
        }
        flush()
        return result
    }
}

/** Javoblar va natija. */
class ListeningSession(val section: ListeningSection) {
    private val answers = mutableMapOf<Int, String>()
    val total: Int get() = section.questions.size
    fun answer(index: Int, value: String) {
        if (value.isBlank()) answers.remove(index) else answers[index] = value
    }
    fun answerOf(index: Int): String? = answers[index]
    val answeredCount: Int get() = answers.size
    fun isCorrect(index: Int): Boolean = section.questions[index].isCorrect(answers[index])
    val correctCount: Int get() = section.questions.indices.count { isCorrect(it) }
}

object ListeningPlanner {
    fun next(sections: List<ListeningSection>, history: Map<String, ReadingRecord>): ListeningSection? =
        PracticePlanner.next(sections, history, { it.id }, { it.level })
}
