package uz.tilqulf.app.core

import kotlin.random.Random

enum class ExerciseType {
    /** Yangi soʻz bilan tanishish: soʻz, tarjima, misol, talaffuz. */
    INTRO,
    /** Inglizcha soʻz → toʻgʻri oʻzbekcha tarjimani tanlash (recognition). */
    CHOOSE_TRANSLATION,
    /** Faqat audio → toʻgʻri soʻzni tanlash (listening). */
    LISTEN_CHOOSE,
    /** Oʻzbekcha → inglizchasini yozish (active recall, eng kuchli mashq). */
    TYPE_WORD,
    /** Misol gapni ovoz chiqarib aytish (shadowing + nutqni tanish). */
    SPEAK,
    /** Aralashtirilgan soʻzlardan gap tuzish (grammatika, soʻz tartibi). */
    BUILD_SENTENCE,
}

data class Exercise(
    val uid: Int,
    val type: ExerciseType,
    val word: Word,
    val options: List<String> = emptyList(),
    val tokens: List<String> = emptyList(),
    val isReview: Boolean = false,
    val attempt: Int = 0,
) {
    val correctOption: String
        get() = when (type) {
            ExerciseType.CHOOSE_TRANSLATION -> word.uz
            ExerciseType.LISTEN_CHOOSE -> word.en
            else -> ""
        }
    val sentenceTokens: List<String> get() = word.exampleEn.split(' ').filter { it.isNotBlank() }
}

data class LessonPlan(val newWords: List<Word>, val reviewWords: List<Word>) {
    val isEmpty: Boolean get() = newWords.isEmpty() && reviewWords.isEmpty()
}

object LessonPlanner {
    /**
     * Darsga soʻz tanlash: avval muddati kelgan takrorlashlar (eng eskisi birinchi),
     * keyin tanlangan mavzulardan daraja va chastota boʻyicha yangi soʻzlar.
     */
    fun plan(
        all: List<Word>,
        states: Map<String, CardState>,
        now: Long,
        newCount: Int,
        maxReviews: Int,
        random: Random = Random.Default,
        topics: Set<String>? = null,
    ): LessonPlan {
        val due = all.filter { w -> states[w.id]?.let { it.dueAt <= now } == true }
            .sortedBy { states.getValue(it.id).dueAt }
            .take(maxReviews)
        // Yangi soʻzlar: tanlangan mavzulardan, avval oson daraja (A1 → A2 → B1), daraja ichida chastota tartibi.
        val fresh = all.filter { it.id !in states && (topics.isNullOrEmpty() || it.topic in topics) }
            .sortedBy { Topics.levelRank(it.level) }
            .take(newCount)
        if (due.isNotEmpty() || fresh.isNotEmpty()) return LessonPlan(fresh, due)
        // Hamma soʻz oʻrganilgan va hech biri muddati kelmagan: tasodifiy mustahkamlash.
        val learned = all.filter { it.id in states }.shuffled(random)
        val pool = learned.ifEmpty { all.shuffled(random) }
        return LessonPlan(emptyList(), pool.take(maxOf(5, newCount)))
    }
}

/**
 * Bitta dars sessiyasi. Notoʻgʻri javob berilgan mashq navbatning biroz keyingi
 * joyiga qayta qoʻyiladi, shuning uchun dars faqat hamma mashq toʻgʻri
 * bajarilgandagina tugaydi (mastery learning).
 */
class LessonSession(
    plan: LessonPlan,
    private val allWords: List<Word>,
    private val speakingEnabled: Boolean,
    private val random: Random = Random.Default,
) {
    private val queue = ArrayDeque<Exercise>()
    private val mistakes = mutableMapOf<String, Int>()
    private val newIds = plan.newWords.map { it.id }.toSet()
    private val wordsInLesson = (plan.newWords + plan.reviewWords).distinctBy { it.id }
    private var nextUid = 0

    var completed: Int = 0
        private set
    var answered: Int = 0
        private set
    var correctFirstTry: Int = 0
        private set

    init {
        build(plan)
    }

    val current: Exercise? get() = queue.firstOrNull()
    val isFinished: Boolean get() = queue.isEmpty()
    val remaining: Int get() = queue.size
    val progress: Float
        get() = if (completed + queue.size == 0) 1f else completed.toFloat() / (completed + queue.size)

    private var tasksCompleted = 0

    /** Birinchi urinishdagi aniqlik, 0..1. */
    val accuracy: Float
        get() = if (tasksCompleted == 0) 1f else correctFirstTry.toFloat() / tasksCompleted

    private fun stagesForNew(): List<ExerciseType> = buildList {
        add(ExerciseType.INTRO)
        add(ExerciseType.CHOOSE_TRANSLATION)
        add(ExerciseType.LISTEN_CHOOSE)
        add(ExerciseType.TYPE_WORD)
        add(ExerciseType.BUILD_SENTENCE)
        if (speakingEnabled) add(ExerciseType.SPEAK)
    }

    private fun reviewTypes(): List<ExerciseType> = buildList {
        add(ExerciseType.TYPE_WORD)
        add(ExerciseType.LISTEN_CHOOSE)
        add(ExerciseType.BUILD_SENTENCE)
        add(ExerciseType.CHOOSE_TRANSLATION)
        if (speakingEnabled) add(ExerciseType.SPEAK)
    }

    private fun build(plan: LessonPlan) {
        val stages = stagesForNew()
        val n = plan.newWords.size
        // Pogʻonali (staggered) tartib: i-soʻzning s-bosqichi r = i + s raundga tushadi.
        // Natijada har bir soʻz kengayib boruvchi oraliqlarda takrorlanadi (interleaving).
        val newList = mutableListOf<Exercise>()
        if (n > 0) {
            for (r in 0 until n + stages.size - 1) {
                for (i in 0 until n) {
                    val s = r - i
                    if (s in stages.indices) newList += make(stages[s], plan.newWords[i], review = false)
                }
            }
        }
        val types = reviewTypes()
        val reviews = plan.reviewWords.shuffled(random).map { make(types.random(random), it, review = true) }

        if (newList.isEmpty()) {
            queue.addAll(reviews)
            return
        }
        // Takrorlashlarni yangi material orasiga teng taqsimlash.
        val merged = newList.toMutableList()
        if (reviews.isNotEmpty()) {
            val step = maxOf(1, merged.size / (reviews.size + 1))
            reviews.forEachIndexed { k, ex ->
                val pos = minOf(merged.size, (k + 1) * step + k)
                merged.add(pos, ex)
            }
        }
        queue.addAll(merged)
    }

    private fun distractors(word: Word, field: (Word) -> String, count: Int): List<String> {
        val correct = field(word)
        return allWords.asSequence()
            .filter { it.id != word.id }
            .map(field)
            .filter { it != correct }
            .distinct()
            .toList()
            .shuffled(random)
            .take(count)
    }

    private fun make(type: ExerciseType, word: Word, review: Boolean, attempt: Int = 0): Exercise {
        val uid = nextUid++
        return when (type) {
            ExerciseType.CHOOSE_TRANSLATION -> Exercise(
                uid, type, word, options = (distractors(word, Word::uz, 3) + word.uz).shuffled(random),
                isReview = review, attempt = attempt,
            )
            ExerciseType.LISTEN_CHOOSE -> Exercise(
                uid, type, word, options = (distractors(word, Word::en, 3) + word.en).shuffled(random),
                isReview = review, attempt = attempt,
            )
            ExerciseType.BUILD_SENTENCE -> {
                val tokens = word.exampleEn.split(' ').filter { it.isNotBlank() }
                var shuffled = tokens.shuffled(random)
                var tries = 0
                while (tokens.size > 1 && shuffled == tokens && tries++ < 10) shuffled = tokens.shuffled(random)
                Exercise(uid, type, word, tokens = shuffled, isReview = review, attempt = attempt)
            }
            else -> Exercise(uid, type, word, isReview = review, attempt = attempt)
        }
    }

    /** Joriy mashq natijasini qabul qiladi va navbatni yangilaydi. */
    fun submit(correct: Boolean) {
        val ex = queue.removeFirstOrNull() ?: return
        if (ex.type == ExerciseType.INTRO) {
            completed++
            return
        }
        answered++
        if (correct) {
            completed++
            tasksCompleted++
            if (ex.attempt == 0) correctFirstTry++
            return
        }
        mistakes[ex.word.id] = (mistakes[ex.word.id] ?: 0) + 1
        // Gapirish mashqi mikrofon/ovoz muammolari tufayli cheksiz aylanmasligi uchun faqat 1 marta qaytariladi.
        if (ex.type == ExerciseType.SPEAK && ex.attempt >= 1) {
            completed++
            tasksCompleted++
            return
        }
        val retry = make(ex.type, ex.word, ex.isReview, ex.attempt + 1)
        val pos = minOf(queue.size, 2 + random.nextInt(2))
        queue.add(pos, retry)
    }

    /** Har bir soʻz uchun SM-2 sifat bahosi. */
    fun results(): List<Pair<Word, Int>> = wordsInLesson.map { w ->
        w to Sm2.qualityFor(mistakes[w.id] ?: 0, w.id in newIds)
    }

    val wordCount: Int get() = wordsInLesson.size
    val newWordCount: Int get() = newIds.size
}
