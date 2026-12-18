package uz.tilqulf.app.core

import kotlin.random.Random

/**
 * Duel (bir telefonda 2 kishi, navbat bilan): ikkalasi bir xil savollarga javob beradi.
 * Ball: toʻgʻri javob 100 + tezlik bonusi (0–50; [SECONDS] soniyada kamayadi). Xato — 0.
 */
object Duel {
    const val QUESTIONS = 10
    const val SECONDS = 10

    fun points(correct: Boolean, millis: Long): Int {
        if (!correct) return 0
        val left = (SECONDS * 1000L - millis).coerceIn(0L, SECONDS * 1000L)
        return 100 + (left * 50 / (SECONDS * 1000L)).toInt()
    }

    fun questions(level: String, words: List<Word>, random: Random = Random.Default): List<QuizQuestion> =
        LevelQuiz.questions(level, words, QUESTIONS, random).map { it.copy(options = it.options.filter { o -> o != LevelQuiz.DONT_KNOW }) }
}

class DuelMatch(val names: List<String>, val questions: List<QuizQuestion>) {
    private val points = Array(names.size) { IntArray(questions.size) }
    private val right = Array(names.size) { BooleanArray(questions.size) }
    var player = 0
        private set
    var index = 0
        private set

    val current: QuizQuestion? get() = if (finished) null else questions.getOrNull(index)
    val finished: Boolean get() = player >= names.size
    /** Navbatdagi oʻyinchi oʻz savollarini tugatdi (telefonni keyingisiga berish vaqti). */
    val turnOver: Boolean get() = index >= questions.size

    fun answer(option: String, millis: Long): Boolean {
        val q = current ?: return false
        val ok = option == q.correct
        points[player][index] = Duel.points(ok, millis)
        right[player][index] = ok
        index++
        return ok
    }

    /** Vaqt tugadi — javobsiz. */
    fun timeout() {
        if (current == null) return
        index++
    }

    fun nextPlayer() {
        player++
        index = 0
    }

    fun score(p: Int): Int = points[p].sum()
    fun correct(p: Int): Int = right[p].count { it }

    /** Gʻolib indeksi; durang — null. */
    val winner: Int? get() {
        val s = names.indices.map { score(it) }
        val best = s.max()
        return if (s.count { it == best } > 1) null else s.indexOf(best)
    }
}
