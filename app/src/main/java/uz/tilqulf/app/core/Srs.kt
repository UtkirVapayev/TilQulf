package uz.tilqulf.app.core

import kotlin.math.max
import kotlin.math.roundToInt

const val DAY_MS: Long = 24L * 60 * 60 * 1000

/** Bitta soʻzning oraliqli takrorlash (SRS) holati. */
data class CardState(
    val reps: Int = 0,
    val intervalDays: Int = 0,
    val ease: Double = 2.5,
    val dueAt: Long = 0L,
    val lapses: Int = 0,
) {
    fun encode(): String = "$reps;$intervalDays;$ease;$dueAt;$lapses"

    companion object {
        fun decode(s: String?): CardState? {
            val p = s?.split(';') ?: return null
            if (p.size != 5) return null
            return try {
                CardState(p[0].toInt(), p[1].toInt(), p[2].toDouble(), p[3].toLong(), p[4].toInt())
            } catch (e: NumberFormatException) {
                null
            }
        }
    }
}

/**
 * SuperMemo-2 algoritmi (Anki va boshqa SRS tizimlarining asosi).
 * quality: 0..5 (5 = mukammal eslash, <3 = unutilgan).
 */
object Sm2 {
    fun review(state: CardState, quality: Int, now: Long): CardState {
        val q = quality.coerceIn(0, 5)
        val ease = max(1.3, state.ease + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))
        if (q < 3) {
            return state.copy(
                reps = 0, intervalDays = 1, ease = ease,
                dueAt = now + DAY_MS, lapses = state.lapses + 1,
            )
        }
        val reps = state.reps + 1
        val interval = when (reps) {
            1 -> 1
            2 -> 6
            else -> max(state.intervalDays + 1, (state.intervalDays * ease).roundToInt())
        }
        return state.copy(reps = reps, intervalDays = interval, ease = ease, dueAt = now + interval * DAY_MS)
    }

    /** Dars davomidagi xatolar sonini SM-2 sifat bahosiga aylantiradi. */
    fun qualityFor(mistakes: Int, isNew: Boolean): Int = when {
        mistakes <= 0 -> 5
        mistakes == 1 -> if (isNew) 4 else 3
        mistakes == 2 && isNew -> 3
        else -> 2
    }
}
