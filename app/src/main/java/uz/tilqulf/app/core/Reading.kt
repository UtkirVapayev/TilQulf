package uz.tilqulf.app.core

import kotlin.random.Random

/** True / False / Not Given javoblari. */
enum class Tfng(val label: String) {
    TRUE("TRUE"), FALSE("FALSE"), NOT_GIVEN("NOT GIVEN");

    companion object {
        fun parse(s: String): Tfng? = entries.firstOrNull { it.label.equals(s.trim(), ignoreCase = true) }
    }
}

sealed class ReadingQuestion {
    abstract val explanation: String
    abstract fun correctAnswer(): String
    abstract fun isCorrect(answer: String?): Boolean
}

data class TfngQuestion(val statement: String, val answer: Tfng, override val explanation: String) : ReadingQuestion() {
    override fun correctAnswer() = answer.label
    override fun isCorrect(answer: String?) = answer != null && Tfng.parse(answer) == this.answer
}

data class ChoiceQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    override val explanation: String,
) : ReadingQuestion() {
    override fun correctAnswer() = options[correctIndex]
    override fun isCorrect(answer: String?) = answer == options[correctIndex]
}

/** Matching headings: [paragraph] xatboshiga [heading] sarlavhasi mos keladi. */
data class HeadingQuestion(val paragraph: String, val heading: String, override val explanation: String) : ReadingQuestion() {
    override fun correctAnswer() = heading
    override fun isCorrect(answer: String?) = answer == heading
}

/** Sentence completion: "NO MORE THAN TWO WORDS". */
data class GapQuestion(
    val sentence: String,
    val answers: List<String>,
    override val explanation: String,
    val maxWords: Int = 2,
) : ReadingQuestion() {
    override fun correctAnswer() = answers.first()
    override fun isCorrect(answer: String?): Boolean {
        val a = answer?.trim().orEmpty()
        if (a.isEmpty()) return false
        if (a.split(Regex("\\s+")).size > maxWords) return false
        return answers.any { TextMatch.isTypedAnswerCorrect(a, it) }
    }
}

data class Paragraph(val label: String, val text: String)

data class Passage(
    val id: String,
    val title: String,
    val level: String,
    val topic: String,
    val minutes: Int,
    val paragraphs: List<Paragraph>,
    val questions: List<ReadingQuestion>,
    val distractorHeadings: List<String>,
) {
    val headings: List<String>
        get() = questions.filterIsInstance<HeadingQuestion>().map { it.heading } + distractorHeadings
    val fullText: String get() = paragraphs.joinToString("\n") { it.text }
}

object ReadingParser {
    fun parse(text: String): List<Passage> {
        val result = mutableListOf<Passage>()
        var id: String? = null
        val meta = mutableMapOf<String, String>()
        val paragraphs = mutableListOf<Paragraph>()
        val questions = mutableListOf<ReadingQuestion>()
        val distractors = mutableListOf<String>()
        var inQuestions = false

        fun flush() {
            val pid = id ?: return
            result += Passage(
                id = pid,
                title = meta["title"] ?: pid,
                level = meta["level"] ?: "B2",
                topic = meta["topic"] ?: "",
                minutes = meta["minutes"]?.toIntOrNull() ?: 15,
                paragraphs = paragraphs.toList(),
                questions = questions.toList(),
                distractorHeadings = distractors.toList(),
            )
            meta.clear(); paragraphs.clear(); questions.clear(); distractors.clear()
            inQuestions = false
        }

        val paraRe = Regex("^\\[([A-Z])]\\s*(.+)$")
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            if (line.startsWith("===")) {
                flush()
                id = line.removePrefix("===").trim()
                continue
            }
            if (id == null) continue
            if (line == "---") { inQuestions = true; continue }
            if (!inQuestions) {
                val m = paraRe.find(line)
                if (m != null) {
                    paragraphs += Paragraph(m.groupValues[1], m.groupValues[2])
                } else {
                    val idx = line.indexOf(':')
                    if (idx > 0) meta[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
                }
                continue
            }
            val f = line.split("|").map { it.trim() }
            when (f[0].uppercase()) {
                "TFNG" -> if (f.size >= 4) Tfng.parse(f[2])?.let { questions += TfngQuestion(f[1], it, f[3]) }
                "MCQ" -> if (f.size >= 5) {
                    val opts = f[2].split(";;").map { it.trim() }
                    val idx = (f[3].toIntOrNull() ?: 0) - 1
                    if (idx in opts.indices) questions += ChoiceQuestion(f[1], opts, idx, f[4])
                }
                "HEADING" -> if (f.size >= 4) questions += HeadingQuestion(f[1], f[2], f[3])
                "HEADX" -> if (f.size >= 2) distractors += f[1]
                "GAP" -> if (f.size >= 4) questions += GapQuestion(f[1], f[2].split("/").map { it.trim() }.filter { it.isNotEmpty() }, f[3])
            }
        }
        flush()
        return result
    }
}

/** Bitta matn boʻyicha ishlash jarayoni. */
class ReadingSession(val passage: Passage, random: Random = Random.Default) {
    val headingOptions: List<String> = passage.headings.shuffled(random)
    private val answers = mutableMapOf<Int, String>()

    val total: Int get() = passage.questions.size
    fun answer(index: Int, value: String) {
        if (value.isBlank()) answers.remove(index) else answers[index] = value
    }
    fun answerOf(index: Int): String? = answers[index]
    val answeredCount: Int get() = answers.size
    val allAnswered: Boolean get() = answeredCount == total
    fun isCorrect(index: Int): Boolean = passage.questions[index].isCorrect(answers[index])
    val correctCount: Int get() = passage.questions.indices.count { isCorrect(it) }
}

object IeltsBand {
    /** Academic Reading jadvali (40 ballik shkalaga keltiriladi). */
    fun reading(correct: Int, total: Int): Double {
        if (total <= 0) return 0.0
        val raw = Math.round(correct.toDouble() * 40 / total).toInt()
        return when {
            raw >= 39 -> 9.0
            raw >= 37 -> 8.5
            raw >= 35 -> 8.0
            raw >= 33 -> 7.5
            raw >= 30 -> 7.0
            raw >= 27 -> 6.5
            raw >= 23 -> 6.0
            raw >= 19 -> 5.5
            raw >= 15 -> 5.0
            raw >= 13 -> 4.5
            raw >= 10 -> 4.0
            raw >= 6 -> 3.5
            raw >= 4 -> 3.0
            else -> 2.5
        }
    }

    fun format(band: Double): String = if (band % 1.0 == 0.0) band.toInt().toString() + ".0" else band.toString()
}

/** Natija: eng yaxshi toʻgʻri javoblar soni, savollar soni, oxirgi urinish vaqti. */
data class ReadingRecord(val correct: Int, val total: Int, val at: Long) {
    val ratio: Double get() = if (total == 0) 0.0 else correct.toDouble() / total
    fun encode() = "$correct;$total;$at"

    companion object {
        fun decode(s: String?): ReadingRecord? {
            val p = s?.split(";") ?: return null
            if (p.size != 3) return null
            return ReadingRecord(p[0].toIntOrNull() ?: return null, p[1].toIntOrNull() ?: return null, p[2].toLongOrNull() ?: return null)
        }
    }
}

object ReadingPlanner {
    /** Avval oʻqilmagan matnlar (daraja boʻyicha), keyin eng past natijali, tenglikda eng eskisi. */
    fun next(passages: List<Passage>, history: Map<String, ReadingRecord>): Passage? {
        if (passages.isEmpty()) return null
        passages.filter { it.id !in history }
            .minByOrNull { Topics.levelRank(it.level) }
            ?.let { return it }
        return passages.minWith(compareBy<Passage>({ history[it.id]!!.ratio }, { history[it.id]!!.at }))
    }
}
