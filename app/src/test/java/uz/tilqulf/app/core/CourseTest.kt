package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class CourseTest {
    private val words: List<Word> by lazy {
        val f = listOf("src/main/assets/words.tsv", "app/src/main/assets/words.tsv").map(::File).first { it.exists() }
        WordParser.parse(f.readText())
    }
    private val units by lazy { Course.build(words) }
    private val lessons by lazy { Course.lessons(units) }

    @Test
    fun buildCoversEveryWordOnce() {
        assertTrue(units.isNotEmpty())
        assertEquals(lessons.size, lessons.map { it.id }.toSet().size)
        assertEquals(units.size, units.map { it.id }.toSet().size)
        assertEquals((0 until lessons.size).toList(), lessons.map { it.index })
        val ids = lessons.flatMap { l -> l.words.map { it.id } }
        assertEquals(words.size, ids.size)
        assertEquals(words.map { it.id }.toSet(), ids.toSet())
        assertTrue(lessons.all { it.words.size in 1..Course.LESSON_SIZE })
        assertTrue(units.all { it.lessons.size in 1..Course.MAX_LESSONS_PER_UNIT })
        // Darajalar tartibi: PRE → A1 → A2 → B1 → B2 → C1
        val levelOrder = units.map { it.level }.distinct()
        assertEquals(listOf("PRE", "A1", "A2", "B1", "B2", "C1", "C2"), levelOrder)
        assertEquals("greetings", lessons.first().words.first().topic)
    }

    @Test
    fun progressAndUnlocking() {
        val p0 = CourseProgress(lessons, emptyMap(), emptySet())
        assertEquals(lessons[0], p0.next)
        assertTrue(p0.isUnlocked(lessons[0]))
        assertFalse(p0.isUnlocked(lessons[1]))
        val p1 = CourseProgress(lessons, mapOf(lessons[0].id to 3), emptySet())
        assertEquals(lessons[1], p1.next)
        assertEquals(3, p1.starsOf(lessons[0]))
        assertNull(p1.starsOf(lessons[1]))
        // Soʻzlari oʻrganilgan dars bajarilgan hisoblanadi.
        val learned = lessons[0].words.map { it.id }.toSet() + lessons[1].words.map { it.id }
        val p2 = CourseProgress(lessons, emptyMap(), learned)
        assertEquals(lessons[2], p2.next)
        assertEquals(1, p2.starsOf(lessons[1]))
        assertEquals(2, p2.doneCount(lessons.take(5)))
    }

    @Test
    fun lessonPlan() {
        val l = lessons[3]
        val plan = Course.plan(l, words, emptyMap(), 0L)
        assertEquals(l.words, plan.newWords)
        val states = l.words.associate { it.id to CardState(reps = 1, dueAt = Long.MAX_VALUE) }
        val review = Course.plan(l, words, states, 0L)
        assertTrue(review.newWords.isEmpty())
        assertEquals(l.words.map { it.id }.toSet(), review.reviewWords.map { it.id }.toSet())
        assertEquals(3, Course.stars(0.95f))
        assertEquals(2, Course.stars(0.75f))
        assertEquals(1, Course.stars(0.3f))
    }

    @Test
    fun placement() {
        val genius = PlacementSession(words, Random(1))
        while (genius.current != null) genius.answer(genius.current!!.correct)
        assertEquals("C2", genius.result)
        assertEquals(listOf("A1", "A2", "B1", "B2", "C1", "C2"), genius.passed)

        val beginner = PlacementSession(words, Random(2))
        var n = 0
        while (beginner.current != null) { beginner.answer(LevelQuiz.DONT_KNOW); n++ }
        assertEquals("A1", beginner.result)
        assertEquals(beginner.perLevel, n)

        val mid = PlacementSession(words, Random(3))
        while (mid.current != null) {
            val q = mid.current!!
            mid.answer(if (mid.currentLevel == "A1") q.correct else LevelQuiz.DONT_KNOW)
        }
        assertEquals("A2", mid.result)

        val qs = LevelQuiz.questions("B2", words, 10, Random(4))
        assertEquals(10, qs.size)
        assertTrue(qs.all { it.options.size == 5 && it.correct in it.options && it.options.last() == LevelQuiz.DONT_KNOW })
        assertTrue(qs.all { it.options.dropLast(1).toSet().size == 4 })
    }

    /** Daraja ichida bir mavzu uzun blok boʻlib kelmaydi: B2 da kollokatsiyalar AWL orasida. */
    @Test
    fun topicsAreSpreadWithinLevel() {
        assertEquals(listOf("a1", "b1", "a2", "a3", "b2", "a4"), Course.spread(listOf(listOf("a1", "a2", "a3", "a4"), listOf("b1", "b2"))))
        val b2 = units.filter { it.level == "B2" && !it.id.startsWith("G-") }
        val firstColloc = b2.indexOfFirst { it.id.contains("collocations") }
        assertTrue("kollokatsiya $firstColloc / ${b2.size}", firstColloc in 1 until b2.size / 2)
        // Chastota tartibi saqlanadi: mavzu ichida 1, 2, 3 …
        val awl = b2.filter { it.id.startsWith("B2-ielts-") }.map { it.id.substringAfterLast('-').toInt() }
        assertEquals(awl.sorted(), awl)
    }
}
