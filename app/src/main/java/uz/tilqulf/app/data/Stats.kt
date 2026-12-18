package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.Streak
import uz.tilqulf.app.core.StreakState
import java.time.LocalDate

class Stats(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("stats", Context.MODE_PRIVATE)

    val sessions: Int get() = sp.getInt("sessions", 0)
    val totalMinutes: Int get() = sp.getInt("minutes", 0)

    private val state: StreakState
        get() = StreakState(
            sp.getInt("streak", 0),
            sp.getLong("last_day", StreakState.NO_DAY).let { if (it < 0) StreakState.NO_DAY else it },
            sp.getInt("freezes", 0),
        )

    private val today: Long get() = LocalDate.now().toEpochDay()

    /** Ketma-ket kunlar seriyasi. Oʻtkazilgan kunlar “seriya himoyasi” bilan qoplansa — uzilmaydi. */
    val streak: Int get() = Streak.current(state, today)

    /** Saqlangan seriya himoyalari soni (har 7 kunlik seriyada +1, koʻpi bilan 2). */
    val freezes: Int get() = state.freezes

    /** Bugun mashq qilinmasa seriya uziladi. */
    val streakAtRisk: Boolean get() = Streak.atRisk(state, today)

    val doneToday: Boolean get() = sp.getLong("last_day", StreakState.NO_DAY) == today

    fun recordSession(durationMs: Long) {
        val next = Streak.onActivity(state, today)
        sp.edit()
            .putInt("sessions", sessions + 1)
            .putInt("minutes", totalMinutes + (durationMs / 60000L).toInt().coerceAtLeast(1))
            .putLong("last_day", next.lastDay)
            .putInt("streak", next.streak)
            .putInt("freezes", next.freezes)
            .apply()
    }
}
