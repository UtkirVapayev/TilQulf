package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameTest {
    @Test
    fun xpRules() {
        assertEquals(20 + 5 * 8 + 20, Xp.lesson(8, 8))
        assertEquals(20 + 5 * 6, Xp.lesson(6, 8))
        assertEquals(15 + 4 * 13 + 20, Xp.quiz(13, 13))
        assertEquals(15, Xp.quiz(0, 13))
    }

    @Test
    fun levels() {
        assertEquals(0, Xp.forLevel(1))
        assertEquals(100, Xp.forLevel(2))
        assertEquals(300, Xp.forLevel(3))
        assertEquals(1, Xp.level(0))
        assertEquals(1, Xp.level(99))
        assertEquals(2, Xp.level(100))
        assertEquals(3, Xp.level(599))
        assertEquals(4, Xp.level(600))
        assertEquals(0.5f, Xp.progress(200), 0.001f)
        assertEquals("Yangi boshlovchi", Xp.rank(1))
    }

    @Test
    fun achievements() {
        val ids = Achievements.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val s = GameSnapshot(lessons = 1, perfectLessons = 1, bestStreak = 3, totalXp = 120)
        val newOnes = Achievements.newlyUnlocked(emptySet(), s).map { it.id }.toSet()
        assertEquals(setOf("first_lesson", "perfect_1", "streak_3"), newOnes)
        assertTrue(Achievements.newlyUnlocked(newOnes, s).isEmpty())
        val l10 = Achievements.all.first { it.id == "lessons_10" }
        assertEquals(0.1f, l10.progress(s), 0.001f)
    }
}
