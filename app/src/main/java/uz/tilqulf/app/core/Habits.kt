package uz.tilqulf.app.core

import kotlin.random.Random

/** Seriya (streak) holati: seriya uzunligi, oxirgi faol kun (epochDay) va “seriya himoyasi” soni. */
data class StreakState(val streak: Int = 0, val lastDay: Long = NO_DAY, val freezes: Int = 0) {
    companion object {
        const val NO_DAY = -1L
    }
}

/**
 * Seriya va uni himoyalash: har [EARN_EVERY] kunlik seriyada 1 ta himoya beriladi (koʻpi bilan [MAX_FREEZES]).
 * Oʻtkazib yuborilgan kunlar himoyalar bilan qoplansa — seriya uzilmaydi.
 */
object Streak {
    const val MAX_FREEZES = 2
    const val EARN_EVERY = 7

    /** Oxirgi faol kundan keyin oʻtkazib yuborilgan kunlar (bugun hisobga olinmaydi). */
    private fun missed(s: StreakState, today: Long): Long =
        if (s.lastDay < 0) Long.MAX_VALUE else today - s.lastDay - 1

    /** Bugun mashq qilinganda yangi holat. */
    fun onActivity(s: StreakState, today: Long): StreakState {
        if (s.lastDay == today) return s
        val gap = missed(s, today)
        val (base, left) = when {
            s.streak <= 0 || gap == Long.MAX_VALUE -> 0 to s.freezes
            gap <= 0 -> s.streak to s.freezes
            gap <= s.freezes -> s.streak to (s.freezes - gap.toInt())
            else -> 0 to s.freezes
        }
        val next = base + 1
        val earned = if (next % EARN_EVERY == 0) 1 else 0
        return StreakState(next, today, (left + earned).coerceAtMost(MAX_FREEZES))
    }

    /** Hozir koʻrsatiladigan seriya: bugun/kecha faol boʻlgan yoki oʻtkazilgan kunlar himoya bilan qoplanadi. */
    fun current(s: StreakState, today: Long): Int {
        val gap = missed(s, today)
        return if (gap <= s.freezes.toLong()) s.streak else 0
    }

    /** Bugun mashq qilinmasa, ertaga seriya uziladimi (himoya qolmagan boʻlsa — ha). */
    fun atRisk(s: StreakState, today: Long): Boolean =
        current(s, today) > 0 && s.lastDay != today && missed(s, today) >= s.freezes.toLong()
}

/** Kunlik vazifa: [counter] hisoblagichi bugun [target] ga yetsa, [xp] bonus beriladi. */
data class Quest(val id: String, val emoji: String, val title: String, val counter: String, val target: Int, val xp: Int)

/** Kunlik vazifalar: har kuni 3 ta (bittasi doim dars), kun raqamidan aniqlanadi — kun davomida oʻzgarmaydi. */
object Quests {
    const val XP_COUNTER = "xp"

    private val lessonQuests = listOf(
        Quest("lesson1", "📘", "1 ta darsni tugating", "lessons", 1, 10),
        Quest("lesson2", "📚", "2 ta darsni tugating", "lessons", 2, 20),
    )
    private val others = listOf(
        Quest("xp60", "⚡", "Bugun 60 XP toʻplang", XP_COUNTER, 60, 15),
        Quest("perfect", "🎯", "Bitta darsni xatosiz tugating", "perfect", 1, 20),
        Quest("game", "🎮", "1 ta mini oʻyin oʻynang", "games", 1, 10),
        Quest("story", "📖", "1 ta hikoyani oʻqing", "stories", 1, 15),
        Quest("pron", "🗣️", "1 ta talaffuz mashqini bajaring", "pron", 1, 15),
        Quest("grammar", "📐", "1 ta grammatika mavzusini oʻting", "grammar", 1, 15),
    )
    val all: List<Quest> = lessonQuests + others

    fun forDay(day: Long): List<Quest> {
        val r = Random(day)
        return listOf(lessonQuests[r.nextInt(lessonQuests.size)]) + others.shuffled(r).take(2)
    }

    /** [before] → [after] kunlik hisoblagichlar oʻzgarganda yangi bajarilgan vazifalar. */
    fun newlyDone(quests: List<Quest>, before: Map<String, Int>, after: Map<String, Int>): List<Quest> =
        quests.filter { q -> (before[q.counter] ?: 0) < q.target && (after[q.counter] ?: 0) >= q.target }

    fun progress(q: Quest, daily: Map<String, Int>): Int = (daily[q.counter] ?: 0).coerceAtMost(q.target)
}

/**
 * Bosh ekran vidjeti uchun “soat soʻzi”: avval takrorlash vaqti kelgan soʻzlar, keyin oʻrganilganlar,
 * hech narsa boʻlmasa — chastotali roʻyxat boshidagi soʻzlar. [slot] (masalan, soat raqami) boʻyicha aylanadi.
 */
object WordOfMoment {
    fun pick(words: List<Word>, states: Map<String, CardState>, now: Long, slot: Long): Word? {
        if (words.isEmpty()) return null
        val due = words.filter { w -> states[w.id]?.let { it.dueAt <= now } == true }
        val learned = words.filter { it.id in states }
        val pool = when {
            due.isNotEmpty() -> due
            learned.isNotEmpty() -> learned
            else -> words.filter { it.level != "PRE" }.take(50).ifEmpty { words.take(50) }
        }
        return pool[Math.floorMod(slot, pool.size.toLong()).toInt()]
    }
}
