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
        CourseLevel("B2", "B2 · Upper-Intermediate", "Akademik lugʻat (AWL 1–5), kollokatsiyalar, IELTS 6–7"),
        CourseLevel("C1", "C1 · Advanced", "Akademik lugʻat (AWL 6–10), IELTS 7.5+"),
        CourseLevel("C2", "C2 · Proficiency", "Idiomalar, phrasal verbs, nozik uslub, IELTS 9"),
    )

    private val emojis = mapOf(
        "core" to "⭐", "numbers" to "🔢", "family" to "👨‍👩‍👧", "home" to "🏠", "food" to "🍎",
        "nature" to "🌳", "travel" to "✈️", "work" to "💼", "study" to "🎓", "health" to "🩺",
        "shopping" to "🛒", "feelings" to "😊", "tech" to "💻", "academic" to "🧩",
        "ielts" to "📘", "ielts_c1" to "📕", "collocations" to "🔗",
        "greetings" to "👋", "starter" to "🌱",
    )

    fun levelTitle(code: String): String = levels.firstOrNull { it.code == code }?.title ?: code

    /**
     * Soʻzlardan kurs boʻlimlarini quradi (fayldagi tartib = chastota tartibi saqlanadi).
     * [starter] berilsa, "PRE" darajasi uning tartibida quriladi: maxsus darslar + `@words` lugʻat boʻlimlari.
     */
    fun build(words: List<Word>, starter: List<StarterUnit> = emptyList()): List<CourseUnit> {
        val units = mutableListOf<CourseUnit>()
        var lessonIndex = 0

        fun addWordUnits(level: String, topic: String, list: List<Word>, title: String? = null, emoji: String? = null) {
            val parts = list.chunked(LESSON_SIZE).chunked(MAX_LESSONS_PER_UNIT)
            parts.forEachIndexed { pi, chunk ->
                val unitId = "$level-$topic-${pi + 1}"
                val name = (title ?: Topics.label(topic)) + if (parts.size > 1) " ${pi + 1}" else ""
                val ls = chunk.mapIndexed { li, ws ->
                    CourseLesson("$unitId-${li + 1}", lessonIndex++, "Dars ${li + 1}", ws)
                }
                units += CourseUnit(unitId, level, name, emoji ?: emojis[topic] ?: "📗", ls)
            }
        }

        val topicOrder = Topics.keys.toList()
        for (level in levels.map { it.code }) {
            var ofLevel = words.filter { it.level.equals(level, ignoreCase = true) }
            if (level == "PRE") {
                for (su in starter) {
                    val topic = su.wordsTopic
                    if (topic != null) {
                        val list = ofLevel.filter { it.topic == topic }
                        ofLevel = ofLevel - list.toSet()
                        addWordUnits(level, topic, list, su.title, su.emoji)
                    } else if (su.lessons.isNotEmpty()) {
                        val unitId = "PRE-${su.key}"
                        val ls = su.lessons.map { sl -> CourseLesson("PRE-${sl.id}", lessonIndex++, sl.title, emptyList(), sl) }
                        units += CourseUnit(unitId, level, su.title, su.emoji, ls)
                    }
                }
            }
            val byTopic = ofLevel.groupBy { it.topic }.toList()
                .sortedBy { (t, _) -> topicOrder.indexOf(t).let { if (it < 0) Int.MAX_VALUE else it } }
            for ((topic, list) in byTopic) addWordUnits(level, topic, list)
        }
        return units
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
    private val order = listOf("A1", "A2", "B1", "B2", "C1").filter { lv -> all.count { it.level == lv } >= perLevel + 3 }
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
