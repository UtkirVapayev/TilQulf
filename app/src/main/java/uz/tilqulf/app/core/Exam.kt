package uz.tilqulf.app.core

/** IELTS Writing topshirigʻi (Task 1 — jadval, Task 2 — insho). */
data class WritingTask(
    val id: String,
    val task: Int,
    val title: String,
    val prompt: String,
    val table: List<List<String>> = emptyList(),
) {
    val minWords: Int get() = if (task == 1) 150 else 250
    val minutes: Int get() = if (task == 1) 20 else 40
    val criteriaNames: List<String>
        get() = listOf(
            if (task == 1) "Task Achievement" else "Task Response",
            "Coherence and Cohesion",
            "Lexical Resource",
            "Grammatical Range and Accuracy",
        )

    /** Jadvalni oddiy matn koʻrinishida (AI uchun). */
    fun tableText(): String = table.joinToString("\n") { it.joinToString(" | ") }
}

/** IELTS Speaking toʻplami: Part 1 savollari, Part 2 kartasi, Part 3 savollari. */
data class SpeakingSet(
    val id: String,
    val title: String,
    val part1: List<String>,
    val cue: String,
    val cuePoints: List<String>,
    val part3: List<String>,
) {
    fun cueCard(): String = cue + "\nYou should say:\n" + cuePoints.joinToString("\n") { "• $it" }
}

/** Speaking javobi: savol, nutqdan matnga oʻgirilgan javob va davomiyligi. */
data class SpokenAnswer(val part: Int, val question: String, val transcript: String, val seconds: Int) {
    val words: Int get() = Exam.wordCount(transcript)
    /** Daqiqasiga soʻzlar soni (nutq tezligi). */
    val wpm: Int get() = if (seconds <= 0) 0 else (words * 60.0 / seconds).toInt()
}

object Exam {
    fun wordCount(text: String): Int =
        text.split(Regex("\\s+")).count { t -> t.any { it.isLetterOrDigit() } }

    private fun blocks(text: String): List<Pair<String, List<Pair<String, String>>>> {
        val out = mutableListOf<Pair<String, List<Pair<String, String>>>>()
        var id: String? = null
        var fields = mutableListOf<Pair<String, String>>()
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            if (line.startsWith("===")) {
                id?.let { out += it to fields }
                id = line.removePrefix("===").trim()
                fields = mutableListOf()
                continue
            }
            val i = line.indexOf(':')
            if (id != null && i > 0) fields += line.substring(0, i).trim().lowercase() to line.substring(i + 1).trim()
        }
        id?.let { out += it to fields }
        return out
    }

    fun parseWriting(text: String): List<WritingTask> = blocks(text).map { (id, f) ->
        fun one(k: String) = f.firstOrNull { it.first == k }?.second.orEmpty()
        val table = f.filter { it.first == "table" || it.first == "row" }
            .map { (_, v) -> v.split("|").map { it.trim() } }
        WritingTask(id, one("task").toIntOrNull() ?: 2, one("title").ifEmpty { id }, one("prompt"), table)
    }

    fun parseSpeaking(text: String): List<SpeakingSet> = blocks(text).map { (id, f) ->
        fun all(k: String) = f.filter { it.first == k }.map { it.second }
        SpeakingSet(
            id = id,
            title = all("title").firstOrNull() ?: id,
            part1 = all("p1"),
            cue = all("cue").firstOrNull().orEmpty(),
            cuePoints = all("say"),
            part3 = all("p3"),
        )
    }

    /** IELTS qoidasi: umumiy band — mezonlar oʻrtachasi, eng yaqin 0.5 ga yaxlitlanadi (.25 → yuqoriga). */
    fun overall(bands: List<Double>): Double {
        if (bands.isEmpty()) return 0.0
        val avg = bands.average()
        return Math.floor(avg * 2 + 0.5) / 2
    }
}
