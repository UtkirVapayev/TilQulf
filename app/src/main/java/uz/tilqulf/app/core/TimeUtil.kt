package uz.tilqulf.app.core

import java.time.LocalDateTime
import java.time.LocalTime

object TimeUtil {
    fun parseHhMm(s: String): LocalTime? {
        val p = s.split(':')
        if (p.size != 2) return null
        val h = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return LocalTime.of(h, m)
    }

    fun format(h: Int, m: Int): String = "%02d:%02d".format(h, m)

    /** `now` dan qatʼiy keyingi eng yaqin shu vaqt (bugun yoki ertaga). */
    fun nextOccurrence(time: LocalTime, now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate().atTime(time)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }
}
