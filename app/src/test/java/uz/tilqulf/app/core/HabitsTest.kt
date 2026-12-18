package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitsTest {
    private fun run(days: List<Long>): StreakState = days.fold(StreakState()) { s, d -> Streak.onActivity(s, d) }

    @Test
    fun streakGrowsAndEarnsFreeze() {
        val s = run((100L..106L).toList())
        assertEquals(7, s.streak)
        assertEquals(1, s.freezes)
        // Shu kuni ikkinchi marta — oʻzgarmaydi.
        assertEquals(s, Streak.onActivity(s, 106))
        // Koʻpi bilan 2 ta himoya.
        assertEquals(Streak.MAX_FREEZES, run((1L..40L).toList()).freezes)
    }

    @Test
    fun freezeCoversMissedDay() {
        val s = run((100L..106L).toList()) // 1 ta himoya
        assertEquals(7, Streak.current(s, 108)) // 107 oʻtkazildi — himoya qoplaydi
        val after = Streak.onActivity(s, 108)
        assertEquals(8, after.streak)
        assertEquals(0, after.freezes)
        // Himoya yoʻq — bir kun oʻtkazilsa uziladi.
        assertEquals(0, Streak.current(after, 110))
        assertEquals(1, Streak.onActivity(after, 110).streak)
    }

    @Test
    fun streakWithoutFreeze() {
        val s = run(listOf(10L, 11L, 12L))
        assertEquals(3, Streak.current(s, 12))
        assertEquals(3, Streak.current(s, 13))
        assertTrue(Streak.atRisk(s, 13))
        assertFalse(Streak.atRisk(s, 12))
        assertEquals(0, Streak.current(s, 14))
        assertEquals(0, Streak.current(StreakState(), 14))
        assertEquals(1, Streak.onActivity(StreakState(), 14).streak)
    }

    @Test
    fun questsAreStablePerDayAndIncludeLesson() {
        for (d in 0L..60L) {
            val q = Quests.forDay(d)
            assertEquals(q, Quests.forDay(d))
            assertEquals(3, q.size)
            assertEquals(3, q.map { it.id }.toSet().size)
            assertEquals("lessons", q.first().counter)
        }
        assertTrue((0L..60L).map { Quests.forDay(it).map { q -> q.id }.toSet() }.toSet().size > 5)
    }

    @Test
    fun questCompletion() {
        val quests = listOf(Quests.all.first { it.id == "lesson2" }, Quests.all.first { it.id == "xp60" })
        assertTrue(Quests.newlyDone(quests, emptyMap(), mapOf("lessons" to 1, "xp" to 30)).isEmpty())
        val done = Quests.newlyDone(quests, mapOf("lessons" to 1, "xp" to 30), mapOf("lessons" to 2, "xp" to 70))
        assertEquals(listOf("lesson2", "xp60"), done.map { it.id })
        // Allaqachon bajarilgan — qayta berilmaydi.
        assertTrue(Quests.newlyDone(quests, mapOf("lessons" to 2, "xp" to 70), mapOf("lessons" to 3, "xp" to 90)).isEmpty())
        assertEquals(2, Quests.progress(quests[0], mapOf("lessons" to 5)))
    }

    @Test
    fun wordOfMomentPrefersDueWords() {
        val words = (1..10).map { Word("w$it", "s$it", "Example $it.", "Misol $it.", "A1") }
        assertEquals("w1", WordOfMoment.pick(words, emptyMap(), 0, 0)?.en)
        val states = mapOf(words[4].id to CardState(reps = 1, dueAt = 50), words[7].id to CardState(reps = 1, dueAt = 500))
        assertEquals("w5", WordOfMoment.pick(words, states, 100, 3)?.en)
        assertEquals("w8", WordOfMoment.pick(words, states, 10, 1)?.en)
        assertNull(WordOfMoment.pick(emptyList(), emptyMap(), 0, 0))
    }
}
