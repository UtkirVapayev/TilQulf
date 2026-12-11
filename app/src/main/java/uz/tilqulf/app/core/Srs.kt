package uz.tilqulf.app.core

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

const val DAY_MS: Long = 24L * 60 * 60 * 1000

/** Bitta soʻzning oraliqli takrorlash (SRS) holati. */
data class CardState(
    val reps: Int = 0,
    val intervalDays: Int = 0,
    /** FSRS barqarorligi: eslash ehtimoli 90% ga tushadigan kunlar soni. 0 = hali oʻrganilmagan. */
    val stability: Double = 0.0,
    /** FSRS qiyinligi: 1 (oson) .. 10 (qiyin). */
    val difficulty: Double = 0.0,
    val lastReview: Long = 0L,
    val dueAt: Long = 0L,
    val lapses: Int = 0,
) {
    fun encode(): String = "v2;$reps;$intervalDays;$stability;$difficulty;$lastReview;$dueAt;$lapses"

    companion object {
        fun decode(s: String?): CardState? {
            val p = s?.split(';') ?: return null
            return try {
                when {
                    p.size == 8 && p[0] == "v2" -> CardState(
                        reps = p[1].toInt(), intervalDays = p[2].toInt(),
                        stability = p[3].toDouble(), difficulty = p[4].toDouble(),
                        lastReview = p[5].toLong(), dueAt = p[6].toLong(), lapses = p[7].toInt(),
                    )
                    // Eski SM-2 formati: reps;interval;ease;due;lapses → FSRS holatiga oʻtkazish.
                    p.size == 5 -> {
                        val interval = p[1].toInt()
                        val ease = p[2].toDouble()
                        val due = p[3].toLong()
                        CardState(
                            reps = p[0].toInt(),
                            intervalDays = interval,
                            stability = max(1, interval).toDouble(),
                            difficulty = (11.0 - (ease - 1.3) / 1.2 * 6.0).coerceIn(1.0, 10.0),
                            lastReview = due - interval * DAY_MS,
                            dueAt = due,
                            lapses = p[4].toInt(),
                        )
                    }
                    else -> null
                }
            } catch (e: NumberFormatException) {
                null
            }
        }
    }
}

/**
 * FSRS-4.5 (Free Spaced Repetition Scheduler) — zamonaviy SRS algoritmi (Anki 23.10+ dagi).
 * Xotirani 3 koʻrsatkich bilan modellashtiradi: barqarorlik (S), qiyinlik (D) va eslash ehtimoli (R).
 * SM-2 ga nisbatan bir xil eslab qolish darajasiga ~20–30% kam takrorlash bilan erishadi.
 */
object Fsrs {
    const val AGAIN = 1
    const val HARD = 2
    const val GOOD = 3
    const val EASY = 4

    /** Maqsadli eslash ehtimoli: takrorlash vaqtida soʻzni 90% ehtimol bilan eslash. */
    const val DESIRED_RETENTION = 0.9
    const val MAX_INTERVAL = 36500

    private val w = doubleArrayOf(
        0.4872, 1.4003, 3.7145, 13.8206, 5.1618, 1.2298, 0.8975, 0.031, 1.6474,
        0.1367, 1.0461, 2.1072, 0.0793, 0.3246, 1.587, 0.2272, 2.8755,
    )
    private const val DECAY = -0.5
    private const val FACTOR = 19.0 / 81.0

    fun retrievability(elapsedDays: Double, stability: Double): Double =
        (1 + FACTOR * elapsedDays / stability).pow(DECAY)

    fun intervalDays(stability: Double): Int =
        (stability / FACTOR * (DESIRED_RETENTION.pow(1 / DECAY) - 1)).roundToInt().coerceIn(1, MAX_INTERVAL)

    private fun initStability(g: Int) = max(w[g - 1], 0.1)

    private fun initDifficulty(g: Int) = (w[4] - (g - 3) * w[5]).coerceIn(1.0, 10.0)

    private fun nextDifficulty(d: Double, g: Int): Double {
        val nd = d - w[6] * (g - 3)
        return (w[7] * initDifficulty(EASY) + (1 - w[7]) * nd).coerceIn(1.0, 10.0)
    }

    private fun recallStability(d: Double, s: Double, r: Double, g: Int): Double {
        val hardPenalty = if (g == HARD) w[15] else 1.0
        val easyBonus = if (g == EASY) w[16] else 1.0
        return s * (1 + exp(w[8]) * (11 - d) * s.pow(-w[9]) * (exp((1 - r) * w[10]) - 1) * hardPenalty * easyBonus)
    }

    private fun forgetStability(d: Double, s: Double, r: Double): Double =
        min(w[11] * d.pow(-w[12]) * ((s + 1).pow(w[13]) - 1) * exp((1 - r) * w[14]), s)

    fun review(state: CardState, grade: Int, now: Long): CardState {
        val g = grade.coerceIn(AGAIN, EASY)
        val isNew = state.stability <= 0.0
        val (s, d) = if (isNew) {
            initStability(g) to initDifficulty(g)
        } else {
            val elapsed = max(0.0, (now - state.lastReview).toDouble() / DAY_MS)
            val r = retrievability(elapsed, state.stability)
            val ns = if (g == AGAIN) forgetStability(state.difficulty, state.stability, r)
            else recallStability(state.difficulty, state.stability, r, g)
            ns to nextDifficulty(state.difficulty, g)
        }
        val interval = intervalDays(s)
        return state.copy(
            reps = if (g == AGAIN) 0 else state.reps + 1,
            intervalDays = interval,
            stability = s,
            difficulty = d,
            lastReview = now,
            dueAt = now + interval * DAY_MS,
            lapses = state.lapses + if (g == AGAIN && !isNew) 1 else 0,
        )
    }

    /** Dars davomidagi xatolar sonini FSRS bahosiga aylantiradi. */
    fun gradeFor(mistakes: Int, isNew: Boolean): Int = when {
        mistakes <= 0 -> GOOD
        isNew && mistakes == 1 -> HARD
        else -> AGAIN
    }
}
