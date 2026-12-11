package uz.tilqulf.app.core

import kotlin.random.Random

/** "0 · Boshlangʻich" darajasidagi maxsus darslar turi. */
enum class StarterType { LETTERS, PHONICS, NUMBERS, GRAMMAR }

data class LetterInfo(val letter: String, val name: String, val word: String, val wordUz: String)

data class SoundGroup(val pattern: String, val note: String, val words: List<String>)

data class GrammarExample(val en: String, val uz: String)

data class GrammarItem(val sentence: String, val answer: String, val options: List<String>, val explain: String)

/** Soʻzlardan gap tuzish: [en] — toʻgʻri gap, [uz] — tarjimasi (vazifa sifatida koʻrsatiladi). */
data class OrderItem(val en: String, val uz: String)

/** Shaklni yozish: [sentence] da "___", [answers] — qabul qilinadigan javoblar, [hint] — qavs ichidagi yordam. */
data class TypeItem(val sentence: String, val answers: List<String>, val explain: String)

data class StarterLesson(
    val id: String,
    val type: StarterType,
    val title: String,
    val intro: List<String> = emptyList(),
    val letters: List<LetterInfo> = emptyList(),
    val groups: List<SoundGroup> = emptyList(),
    val numbers: List<Int> = emptyList(),
    val rules: List<String> = emptyList(),
    val examples: List<GrammarExample> = emptyList(),
    val items: List<GrammarItem> = emptyList(),
    val orders: List<OrderItem> = emptyList(),
    val typed: List<TypeItem> = emptyList(),
)

/**
 * Boʻlim: yoki maxsus darslar ([lessons]), yoki PRE darajali [wordsTopic] mavzusidagi lugʻat darslari.
 * [level] — CEFR darajasi (`@unit kalit | emoji | nom | A2`; koʻrsatilmasa — PRE).
 */
data class StarterUnit(
    val key: String,
    val emoji: String,
    val title: String,
    val lessons: List<StarterLesson> = emptyList(),
    val wordsTopic: String? = null,
    val level: String = "PRE",
)

object StarterParser {
    fun parse(text: String): List<StarterUnit> {
        val units = mutableListOf<StarterUnit>()
        var unit: StarterUnit? = null
        val lessons = mutableListOf<StarterLesson>()
        var cur: MutableMap<String, MutableList<String>>? = null
        var curId = ""

        fun flushLesson() {
            val c = cur ?: return
            lessons += buildLesson(curId, c)
            cur = null
        }
        fun flushUnit() {
            flushLesson()
            unit?.let { units += it.copy(lessons = lessons.toList()) }
            lessons.clear()
            unit = null
        }

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            when {
                line.startsWith("@unit ") || line.startsWith("@words ") -> {
                    flushUnit()
                    val p = line.substringAfter(' ').split('|').map { it.trim() }
                    val key = p[0]
                    val u = StarterUnit(
                        key, p.getOrElse(1) { "📗" }, p.getOrElse(2) { key },
                        level = p.getOrNull(3)?.takeIf { it.isNotEmpty() }?.uppercase() ?: "PRE",
                    )
                    if (line.startsWith("@words ")) units += u.copy(wordsTopic = key) else unit = u
                }
                line.startsWith("=== ") -> {
                    flushLesson()
                    curId = line.removePrefix("=== ").trim()
                    cur = mutableMapOf()
                }
                else -> {
                    val c = cur ?: continue
                    val k = line.substringBefore(':').trim()
                    c.getOrPut(k) { mutableListOf() } += line.substringAfter(':').trim()
                }
            }
        }
        flushUnit()
        return units
    }

    private fun buildLesson(id: String, m: Map<String, List<String>>): StarterLesson {
        fun one(k: String) = m[k]?.firstOrNull() ?: ""
        fun parts(s: String) = s.split('|').map { it.trim() }
        val type = StarterType.valueOf(one("type").uppercase())
        val numbers = one("range").split(Regex("\\s+")).mapNotNull { it.toIntOrNull() }.let { r ->
            if (r.size >= 2) (r[0]..r[1] step r.getOrElse(2) { 1 }).toList() else emptyList()
        }
        return StarterLesson(
            id = id,
            type = type,
            title = one("title").ifEmpty { id },
            intro = m["intro"].orEmpty(),
            letters = m["letter"].orEmpty().map { parts(it) }.filter { it.size >= 4 }
                .map { LetterInfo(it[0], it[1], it[2], it[3]) },
            groups = m["group"].orEmpty().map { parts(it) }.filter { it.size >= 3 }
                .map { p -> SoundGroup(p[0], p[1], p[2].split(',').map { it.trim() }.filter { it.isNotEmpty() }) },
            numbers = numbers,
            rules = m["rule"].orEmpty(),
            examples = m["ex"].orEmpty().map { parts(it) }.filter { it.size >= 2 }.map { GrammarExample(it[0], it[1]) },
            items = m["q"].orEmpty().map { parts(it) }.filter { it.size >= 2 }.map { p ->
                val opts = p.getOrElse(2) { "" }.split(";;").map { it.trim() }.filter { it.isNotEmpty() }
                GrammarItem(p[0], p[1], (opts + p[1]).distinct(), p.getOrElse(3) { "" })
            },
            orders = m["order"].orEmpty().map { parts(it) }.filter { it.size >= 2 }.map { OrderItem(it[0], it[1]) },
            typed = m["t"].orEmpty().map { parts(it) }.filter { it.size >= 2 }.map { p ->
                TypeItem(p[0], p[1].split('/').map { it.trim() }.filter { it.isNotEmpty() }, p.getOrElse(2) { "" })
            },
        )
    }
}

/** Inglizcha son nomlari (0–100). */
object NumberWords {
    private val small = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
    )
    private val tens = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    fun of(n: Int): String = when {
        n < 0 || n > 100 -> n.toString()
        n == 100 -> "one hundred"
        n < 20 -> small[n]
        n % 10 == 0 -> tens[n / 10]
        else -> "${tens[n / 10]}-${small[n % 10]}"
    }
}

enum class StarterKind { LISTEN_LETTER, CASE, FIRST_LETTER, LISTEN_WORD, LISTEN_SOUND, LISTEN_NUMBER, READ_NUMBER, CHOICE, ORDER, TYPE }

/**
 * Bitta savol. [display] — katta qilib koʻrsatiladigan matn (boʻlishi mumkin boʻlmasa — boʻsh),
 * [speak] — 🔊 orqali aytiladigan matn (null — tinglash yoʻq).
 */
data class StarterQuestion(
    val kind: StarterKind,
    val prompt: String,
    val display: String,
    val speak: String?,
    val options: List<String>,
    val answer: String,
    val explain: String = "",
    /** TYPE uchun qabul qilinadigan barcha javoblar. */
    val accepted: List<String> = listOf(answer),
)

object StarterQuiz {
    const val DEFAULT_LIMIT = 12

    /** Talaffuzi oʻxshash harflar guruhlari: chalgʻituvchi variantlar shulardan tanlanadi. */
    private val rhymes = listOf("BCDEGPTVZ", "AHJK", "FLMNSX", "IY", "QUW", "OR")
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"

    const val REVIEW_LIMIT = 20

    /** Savollar roʻyxati; elementlar koʻp boʻlsa (takrorlash darsi) — [REVIEW_LIMIT] tagacha. */
    fun questions(lesson: StarterLesson, random: Random = Random.Default, limit: Int? = null): List<StarterQuestion> {
        val perItem: List<List<StarterQuestion>> = when (lesson.type) {
            StarterType.LETTERS -> lesson.letters.map { letterQuestions(it, random) }
            StarterType.PHONICS -> phonicsQuestions(lesson, random)
            StarterType.NUMBERS -> lesson.numbers.map { numberQuestions(it, lesson.numbers, random) }
            StarterType.GRAMMAR -> return grammarQuestions(lesson, random)
        }
        val items = perItem.filter { it.isNotEmpty() }
        return interleave(items, random, limit ?: if (items.size > DEFAULT_LIMIT) REVIEW_LIMIT else DEFAULT_LIMIT)
    }

    /** Har elementdan avval bittadan savol (hammasi qamrab olinadi), keyin ikkinchi aylana va h.k. */
    private fun interleave(items: List<List<StarterQuestion>>, random: Random, limit: Int): List<StarterQuestion> {
        val shuffled = items.map { it.shuffled(random) }.shuffled(random)
        val out = mutableListOf<StarterQuestion>()
        var round = 0
        while (out.size < limit && shuffled.any { it.size > round }) {
            out += shuffled.mapNotNull { it.getOrNull(round) }.shuffled(random).take(limit - out.size)
            round++
        }
        return out
    }

    private fun letterOptions(correct: String, random: Random): List<String> {
        val c = correct.uppercase()
        val group = rhymes.firstOrNull { c in it }.orEmpty().filter { it.toString() != c }.map { it.toString() }.shuffled(random)
        val rest = ALPHABET.map { it.toString() }.filter { it != c && it !in group }.shuffled(random)
        return ((group + rest).take(3) + c).shuffled(random)
    }

    private fun letterQuestions(l: LetterInfo, random: Random): List<StarterQuestion> {
        val up = l.letter.uppercase()
        val low = l.letter.lowercase()
        val listen = StarterQuestion(
            StarterKind.LISTEN_LETTER, "🔊 Tinglang: qaysi harf aytildi?", "", "$up.",
            letterOptions(up, random), up, "$up — “${l.name}” deb aytiladi.",
        )
        val case = StarterQuestion(
            StarterKind.CASE, "Bu kichik harfning bosh harfini toping:", low, null,
            letterOptions(up, random), up, "$low → $up (“${l.name}”).",
        )
        val first = StarterQuestion(
            StarterKind.FIRST_LETTER, "Bu soʻz qaysi harf bilan boshlanadi? (${l.wordUz})",
            "_" + l.word.drop(1), l.word,
            letterOptions(l.word.first().uppercase(), random), l.word.first().uppercase(),
            "${l.word} — ${l.wordUz}.",
        )
        return listOf(listen, case, first)
    }

    private fun phonicsQuestions(lesson: StarterLesson, random: Random): List<List<StarterQuestion>> {
        val allWords = lesson.groups.flatMap { it.words }.distinct()
        val patterns = lesson.groups.map { it.pattern }
        return lesson.groups.flatMap { g ->
            g.words.map { w ->
                val others = allWords.filter { it != w }.shuffled(random)
                // Avval boshqa guruhdagi oʻxshash uzunlikdagi soʻzlar — farqni eshitishga majburlaydi.
                val distract = others.sortedBy { kotlin.math.abs(it.length - w.length) }.take(3)
                val listenWord = StarterQuestion(
                    StarterKind.LISTEN_WORD, "🔊 Tinglang: qaysi soʻz aytildi?", "", w,
                    (distract + w).shuffled(random), w, "$w — ${g.pattern}: ${g.note}",
                )
                val qs = mutableListOf(listenWord)
                if (patterns.size >= 2) {
                    qs += StarterQuestion(
                        StarterKind.LISTEN_SOUND, "Bu soʻzda qaysi tovush (harf birikmasi) bor?", w, w,
                        patterns.shuffled(random).take(4).let { if (g.pattern in it) it else it.drop(1) + g.pattern }.shuffled(random),
                        g.pattern, "${g.pattern}: ${g.note}",
                    )
                }
                qs
            }
        }
    }

    private fun numberQuestions(n: Int, pool: List<Int>, random: Random): List<StarterQuestion> {
        // Chalgʻituvchilar: 13 ↔ 30 kabi adashtiriladigan sonlar + yaqin sonlar.
        val confusable = listOfNotNull(
            if (n in 13..19) (n - 10) * 10 else null,
            if (n in 30..90 && n % 10 == 0) n / 10 + 10 else null,
            n - 1, n + 1, n + 10, n - 10,
        ).filter { it in 0..100 && it != n }
        val nearPool = pool.filter { it != n }.shuffled(random)
        val opts = (confusable.shuffled(random).take(2) + nearPool).distinct().take(3) + n
        val word = NumberWords.of(n)
        return listOf(
            StarterQuestion(
                StarterKind.LISTEN_NUMBER, "🔊 Tinglang: qaysi son aytildi?", "", word,
                opts.shuffled(random).map { it.toString() }, n.toString(), "$n = $word",
            ),
            StarterQuestion(
                StarterKind.READ_NUMBER, "Bu son inglizcha qanday yoziladi?", n.toString(), null,
                opts.shuffled(random).map { NumberWords.of(it) }, word, "$n = $word",
            ),
        )
    }

    /** Tanlash savollari avval (qoidani tanish), keyin gap tuzish va yozish (faol eslash) — aralashtirilgan. */
    private fun grammarQuestions(lesson: StarterLesson, random: Random): List<StarterQuestion> {
        val choice = lesson.items.shuffled(random).map { grammarQuestion(it, random) }
        val active = lesson.orders.map { o ->
            StarterQuestion(
                StarterKind.ORDER, "Soʻzlardan gap tuzing:", o.uz, null,
                tokens(o.en).shuffled(random), o.en, o.en,
            )
        } + lesson.typed.map { t ->
            StarterQuestion(
                StarterKind.TYPE, "Boʻsh joyga toʻgʻri shaklni yozing:", t.sentence, null,
                emptyList(), t.answers.first(), t.explain, accepted = t.answers,
            )
        }
        val half = choice.size / 2
        return choice.take(half) + (choice.drop(half) + active).shuffled(random)
    }

    /** Gapni soʻzlarga ajratadi (tinish belgilari soʻzga yopishgan holda qoladi). */
    fun tokens(sentence: String): List<String> = sentence.split(Regex("\\s+")).filter { it.isNotEmpty() }

    /** Javobni tekshirish: tanlash — aniq moslik, yozish — kichik xatoga chidamli, gap tuzish — tartib. */
    fun isCorrect(q: StarterQuestion, input: String): Boolean = when (q.kind) {
        StarterKind.TYPE -> q.accepted.any { TextMatch.isTypedAnswerCorrect(input, it) }
        StarterKind.ORDER -> TextMatch.normalize(input) == TextMatch.normalize(q.answer)
        else -> input == q.answer
    }

    private fun grammarQuestion(g: GrammarItem, random: Random) = StarterQuestion(
        StarterKind.CHOICE, "Toʻgʻri variantni tanlang:", g.sentence, null,
        g.options.shuffled(random), g.answer, g.explain,
    )
}

/**
 * Boshlangʻich dars sessiyasi: xato javob berilgan savol navbat oxiriga qaytadi (mastery),
 * aniqlik faqat birinchi urinishlar boʻyicha hisoblanadi.
 */
class StarterSession(val lesson: StarterLesson, questions: List<StarterQuestion>) {
    private val queue = ArrayDeque(questions)
    private val wrongOnce: MutableSet<StarterQuestion> = java.util.Collections.newSetFromMap(java.util.IdentityHashMap())
    private var solved = 0
    val total: Int = questions.size

    var correctFirstTry: Int = 0
        private set
    var answered: Int = 0
        private set

    /** Oxirgi javob natijasi (UI fikr-mulohaza koʻrsatishi uchun); [next] bilan tozalanadi. */
    var lastCorrect: Boolean? = null
        private set

    val current: StarterQuestion? get() = queue.firstOrNull()
    val isFinished: Boolean get() = queue.isEmpty()
    val remaining: Int get() = queue.size
    val tasksDone: Int get() = total
    val progress: Float get() = if (total == 0) 1f else solved.toFloat() / total
    val accuracy: Float get() = if (total == 0) 1f else correctFirstTry.toFloat() / total

    fun answer(option: String): Boolean {
        val q = current ?: return false
        if (lastCorrect != null) return lastCorrect == true
        val ok = StarterQuiz.isCorrect(q, option)
        answered++
        if (ok) solved++
        if (ok && q !in wrongOnce) correctFirstTry++
        if (!ok) wrongOnce += q
        lastCorrect = ok
        return ok
    }

    /** Keyingi savolga oʻtish: notoʻgʻri javob berilgan savol oxirga qaytadi. */
    fun next() {
        val q = queue.removeFirstOrNull() ?: return
        if (lastCorrect == false) queue.addLast(q)
        lastCorrect = null
    }
}

/** Grammatika mavzularini FSRS boʻyicha takrorlash: mavzu bitta karta, baho — dars aniqligidan. */
object GrammarReview {
    fun grade(accuracy: Float): Int = when {
        accuracy >= 0.9f -> Fsrs.GOOD
        accuracy >= 0.7f -> Fsrs.HARD
        else -> Fsrs.AGAIN
    }

    fun update(old: CardState?, accuracy: Float, now: Long): CardState =
        Fsrs.review(old ?: CardState(), grade(accuracy), now)

    /** Muddati kelgan mavzular (eng eskisi birinchi). */
    fun due(lessons: List<StarterLesson>, states: Map<String, CardState>, now: Long): List<StarterLesson> =
        lessons.filter { l -> states[l.id]?.let { it.dueAt <= now } == true }
            .sortedBy { states.getValue(it.id).dueAt }
}
