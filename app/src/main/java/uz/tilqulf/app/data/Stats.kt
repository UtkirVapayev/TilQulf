package uz.tilqulf.app.data

import android.content.Context
import java.time.LocalDate

class Stats(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("stats", Context.MODE_PRIVATE)

    val sessions: Int get() = sp.getInt("sessions", 0)
    val totalMinutes: Int get() = sp.getInt("minutes", 0)

    /** Ketma-ket kunlar seriyasi (streak). Kecha yoki bugun dars boʻlmasa — 0. */
    val streak: Int
        get() {
            val last = sp.getLong("last_day", Long.MIN_VALUE)
            val today = LocalDate.now().toEpochDay()
            return if (last == today || last == today - 1) sp.getInt("streak", 0) else 0
        }

    val doneToday: Boolean get() = sp.getLong("last_day", Long.MIN_VALUE) == LocalDate.now().toEpochDay()

    fun recordSession(durationMs: Long) {
        val today = LocalDate.now().toEpochDay()
        val last = sp.getLong("last_day", Long.MIN_VALUE)
        val newStreak = when (last) {
            today -> sp.getInt("streak", 0)
            today - 1 -> sp.getInt("streak", 0) + 1
            else -> 1
        }
        sp.edit()
            .putInt("sessions", sessions + 1)
            .putInt("minutes", totalMinutes + (durationMs / 60000L).toInt().coerceAtLeast(1))
            .putLong("last_day", today)
            .putInt("streak", newStreak)
            .apply()
    }
}
