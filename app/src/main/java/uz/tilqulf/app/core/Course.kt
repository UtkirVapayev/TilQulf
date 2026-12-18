package uz.tilqulf.app.core

import kotlin.random.Random

/** CEFR darajasi kurs xaritasida. */
data class CourseLevel(val code: String, val title: String, val description: String)

data class CourseLesson(
    val id: String,
    val index: Int,
    val title: String,
    val words: List<Word>,
    /** Boshlangʻich darajadagi maxsus dars (alifbo, tovushlar, raqamlar, grammatika); null — lugʻat darsi. */
    val starter: StarterLesson? = null,
)

data class CourseUnit(
    val id: String,
    val level: String,
    val title: String,
    val emoji: String,
    val lessons: List<CourseLesson>,
)

/** 0 → C2 kurs xaritasi: daraja → boʻlim (mavzu) → dars (6 ta soʻz). */
object Course {
    const val LESSON_SIZE = 6
    const val MAX_LESSONS_PER_UNIT = 5

    val levels = listOf(
        CourseLevel("PRE", "0 · Boshlangʻich", "Alifbo, tovushlar, salomlashish, “to be”"),
        CourseLevel("A1", "A1 · Beginner", "Kundalik eng zarur soʻzlar va iboralar"),
        CourseLevel("A2", "A2 · Elementary", "Oddiy vaziyatlarda muloqot"),
        CourseLevel("B1", "B1 · Intermediate", "Mustaqil muloqot, akademik bogʻlovchilar"),
        CourseLevel("B2", "B2 · Upper-Intermediate", "Akademik lugʻat (AWL 1–5), kollokatsiyalar, erkin muhokama"),
        CourseLevel("C1", "C1 · Advanced", "AWL 6–10, phrasal verbs, akademik kollokatsiyalar, rasmiy uslub"),
        CourseLevel("C2", "C2 · Proficiency", "Idiomalar, nozik kollokatsiyalar, ona tilidek erkin uslub"),
    )

    private val emojis = mapOf(
        "core" to "⭐", "numbers" to "🔢", "family" to "👨‍👩‍👧", "home" to "🏠", "food" to "🍎",
        "nature" to "🌳", "travel" to "✈️", "work" to "💼", "study" to "🎓", "health" to "🩺",
        "shopping" to "🛒", "feelings" to "😊", "tech" to "💻", "academic" to "🧩",
        "hobbies" to "⚽", "society" to "🏛️", "culture" to "🎨",
        "ielts" to "📘", "ielts_c1" to "📕", "collocations" to "🔗",
        "greetings" to "👋", "starter" to "🌱",
        "phrasal" to "🧗", "colloc_adv" to "🔗", "idioms" to "🎭",
    )

    fun levelTitle(code: String): String = levels.firstOrNull { it.code == code }?.title ?: code

    /**
     * Soʻzlardan kurs boʻlimlarini quradi (fayldagi tartib = chastota tartibi saqlanadi).
     * [starter] berilsa, "PRE" darajasi uning tartibida quriladi: maxsus darslar + `@words` lugʻat boʻlimlari.
     * [grammar] boʻlimlari oʻz darajasidagi lugʻat boʻlimlari orasiga teng taqsimlab qoʻyiladi.
     */
    fun build(
        words: List<Word>,
        starter: List<StarterUnit> = emptyList(),
        grammar: List<StarterUnit> = emptyList(),
    ): List<CourseUnit> {
        val units = mutableListOf<CourseUnit>()

        fun wordUnits(level: String, topic: String, list: List<Word>, title: String? = null, emoji: String? = null): List<CourseUnit> {
            val parts = list.chunked(LESSON_SIZE).chunked(MAX_LESSONS_PER_UNIT)
            return parts.mapIndexed { pi, chunk ->
                val unitId = "$level-$topic-${pi + 1}"
                val name = (title ?: Topics.label(topic)) + if (parts.size > 1) " ${pi + 1}" else ""
                val ls = chunk.mapIndexed { li, ws -> CourseLesson("$unitId-${li + 1}", 0, "Dars ${li + 1}", ws) }
                CourseUnit(unitId, level, name, emoji ?: emojis[topic] ?: "📗", ls)
            }
        }

        fun specialUnit(prefix: String, level: String, su: StarterUnit) = CourseUnit(
            "$prefix-${su.key}", level, su.title, su.emoji,
            su.lessons.map { sl -> CourseLesson("$prefix-${sl.id}", 0, sl.title, emptyList(), sl) },
        )

        val topicOrder = Topics.keys.toList()
        for (level in levels.map { it.code }) {
            var ofLevel = words.filter { it.level.equals(level, ignoreCase = true) }
            if (level == "PRE") {
                for (su in starter) {
                    val topic = su.wordsTopic
                    if (topic != null) {
                        val list = ofLevel.filter { it.topic == topic }
                        ofLevel = ofLevel - list.toSet()
                        units += wordUnits(level, topic, list, su.title, su.emoji)
                    } else if (su.lessons.isNotEmpty()) {
                        units += specialUnit("PRE", level, su)
                    }
                }
            }
            val byTopic = ofLevel.groupBy { it.topic }.toList()
                .sortedBy { (t, _) -> topicOrder.indexOf(t).let { if (it < 0) Int.MAX_VALUE else it } }
            val wordList = spread(byTopic.map { (topic, list) -> wordUnits(level, topic, list) })
            val gram = grammar.filter { it.level.equals(level, ignoreCase = true) && it.lessons.isNotEmpty() }
                .map { specialUnit("G", level, it) }
            units += interleave(wordList, gram)
        }
        var i = 0
        return units.map { u -> u.copy(lessons = u.lessons.map { it.copy(index = i++) }) }
    }

    /**
     * Mavzular boʻlimlarini daraja ichida teng aralashtiradi: har bir mavzuning boʻlimlari daraja boʻylab
     * bir tekis tarqaladi (masalan, B2: AWL 1, AWL 2, Kollokatsiya 1, AWL 3 …), bir xil mavzu uzun blok boʻlib kelmaydi.
     * Har mavzu ichidagi tartib (chastota) saqlanadi; teng holatda mavzular tartibi.
     */
    internal fun <T> spread(groups: List<List<T>>): List<T> =
        groups.flatMapIndexed { g, list -> list.mapIndexed { k, u -> Triple((k + 0.5) / list.size, g, u) } }
            .sortedWith(compareBy({ it.first }, { it.second }))
            .map { it.third }

    /** Grammatika boʻlimlarini lugʻat boʻlimlari orasiga teng qadam bilan joylaydi (lugʻat bilan boshlanadi). */
    internal fun <T> interleave(main: List<T>, extra: List<T>): List<T> {
        if (extra.isEmpty()) return main
        if (main.isEmpty()) return extra
        // e-chi grammatika boʻlimi taxminan (e+1)/(extra+1) ulushdan keyin, lekin kamida bitta lugʻat boʻlimidan soʻng.
        val after = extra.indices.map { e -> maxOf(1, Math.round((e + 1).toDouble() * main.size / (extra.size + 1)).toInt()) }
        val out = mutableListOf<T>()
        var e = 0
        main.forEachIndexed { idx, m ->
            out += m
            while (e < extra.size && after[e] <= idx + 1) out += extra[e++]
        }
        while (e < extra.size) out += extra[e++]
        return out
    }

    fun lessons(units: List<CourseUnit>): List<CourseLesson> = units.flatMap { it.lessons }

    /** Dars uchun reja: darsning hali oʻrganilmagan soʻzlari + muddati kelgan takrorlashlar. */
    fun plan(
        lesson: CourseLesson,
        all: List<Word>,
        states: Map<String, CardState>,
        now: Long,
        maxReviews: Int = 10,
    ): LessonPlan {
        val fresh = lesson.words.filter { it.id !in states }
        val due = all.filter { w -> states[w.id]?.let { it.dueAt <= now } == true }
            .sortedBy { states.getValue(it.id).dueAt }
            .take(maxReviews)
        if (fresh.isNotEmpty()) return LessonPlan(fresh, due)
        // Dars soʻzlari oʻrganilgan: shu soʻzlarni mustahkamlash + muddati kelganlar.
        return LessonPlan(emptyList(), (lesson.words + due).distinctBy { it.id })
    }

    /** Aniqlik boʻyicha yulduzlar: ≥90% → 3, ≥70% → 2, aks holda 1. */
    fun stars(accuracy: Float): Int = when {
        accuracy >= 0.9f -> 3
        accuracy >= 0.7f -> 2
        else -> 1
    }
}

/** Kurs progressi: dars bajarilganmi (saqlangan yulduzlar yoki soʻzlari allaqachon oʻrganilgan). */
class CourseProgress(
    private val lessons: List<CourseLesson>,
    private val stars: Map<String, Int>,
    private val learned: Set<String>,
) {
    fun isDone(l: CourseLesson): Boolean = l.id in stars || (l.words.isNotEmpty() && l.words.all { it.id in learned })

    /** 0 = sakrab oʻtilgan, null = bajarilmagan. */
    fun starsOf(l: CourseLesson): Int? = stars[l.id] ?: if (isDone(l)) 1 else null

    /** Birinchi bajarilmagan dars (navbatdagi). Hammasi bajarilgan boʻlsa — null. */
    val next: CourseLesson? get() = lessons.firstOrNull { !isDone(it) }

    fun isUnlocked(l: CourseLesson): Boolean = isDone(l) || l.index <= (next?.index ?: Int.MAX_VALUE)

    fun doneCount(ls: List<CourseLesson>): Int = ls.count { isDone(it) }
}

data class QuizQuestion(val word: Word, val options: List<String>) {
    val correct: String get() = word.uz
}

/** Darajani aniqlash va daraja testlari uchun savollar. */
object LevelQuiz {
    const val DONT_KNOW = "Bilmayman"

    fun questions(level: String, all: List<Word>, count: Int, random: Random = Random.Default): List<QuizQuestion> {
        val pool = all.filter { it.level.equals(level, ignoreCase = true) && it.topic != "collocations" }
        return pool.shuffled(random).take(count).map { w ->
            val distract = pool.filter { it.id != w.id && it.uz != w.uz }.shuffled(random).map { it.uz }.distinct().take(3)
            QuizQuestion(w, (distract + w.uz).shuffled(random) + DONT_KNOW)
        }
    }
}

/**
 * Moslashuvchan darajani aniqlash testi: A1 dan boshlab har darajadan [perLevel] savol.
 * Darajada [passMark] tadan kam toʻgʻri javob boʻlsa — test toʻxtaydi va oʻsha daraja boshlanish nuqtasi boʻladi.
 */
class PlacementSession(
    private val all: List<Word>,
    private val random: Random = Random.Default,
    val perLevel: Int = 6,
    val passMark: Int = 5,
) {
    private val order = listOf("A1", "A2", "B1", "B2", "C1", "C2").filter { lv -> all.count { it.level == lv } >= perLevel + 3 }
    private var levelIdx = 0
    private var questions: List<QuizQuestion> = LevelQuiz.questions(order[0], all, perLevel, random)
    private var qIdx = 0
    private var correctHere = 0
    val passed = mutableListOf<String>()

    /** Natija: boshlash kerak boʻlgan daraja (hammasi oʻtilsa — oxirgi daraja). */
    var result: String? = null
        private set

    val current: QuizQuestion? get() = if (result == null) questions.getOrNull(qIdx) else null
    val currentLevel: String get() = order[levelIdx]
    val questionNumber: Int get() = levelIdx * perLevel + qIdx + 1
    val maxQuestions: Int get() = order.size * perLevel

    fun answer(option: String): Boolean {
        val q = current ?: return false
        val ok = option == q.correct
        if (ok) correctHere++
        qIdx++
        if (qIdx >= questions.size) finishLevel()
        return ok
    }

    private fun finishLevel() {
        if (correctHere >= passMark) {
            passed += order[levelIdx]
            if (levelIdx == order.lastIndex) {
                result = order.last()
                return
            }
            levelIdx++
            questions = LevelQuiz.questions(order[levelIdx], all, perLevel, random)
            qIdx = 0
            correctHere = 0
        } else {
            result = order[levelIdx]
        }
    }
}
