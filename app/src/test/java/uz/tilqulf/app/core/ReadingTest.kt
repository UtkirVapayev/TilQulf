package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class ReadingTest {
    private val passages: List<Passage> by lazy {
        ReadingParser.parse(File("src/main/assets/reading.txt").readText())
    }

    @Test
    fun parsesAllPassages() {
        assertTrue("passages: ${passages.size}", passages.size >= 6)
        assertEquals(passages.size, passages.map { it.id }.toSet().size)
        for (p in passages) {
            assertTrue(p.id, p.paragraphs.size >= 4)
            assertTrue(p.id, p.questions.size >= 10)
            assertTrue(p.id, p.title.isNotBlank() && p.minutes > 0)
            assertTrue(p.id, Topics.levelRank(p.level) < 5)
        }
    }

    @Test
    fun headingsMatchParagraphs() {
        for (p in passages) {
            val hq = p.questions.filterIsInstance<HeadingQuestion>()
            assertEquals(p.id, p.paragraphs.map { it.label }.sorted(), hq.map { it.paragraph }.sorted())
            assertTrue(p.id, p.distractorHeadings.isNotEmpty())
            assertEquals(p.id, p.headings.size, p.headings.toSet().size)
        }
    }

    @Test
    fun questionsAreValid() {
        for (p in passages) {
            val text = p.fullText.lowercase()
            for (q in p.questions) {
                assertTrue(q.explanation.isNotBlank())
                assertTrue("${p.id}: $q", q.isCorrect(q.correctAnswer()))
                when (q) {
                    is ChoiceQuestion -> assertTrue(q.options.size == 4 && q.correctIndex in 0..3)
                    is GapQuestion -> {
                        assertTrue(q.sentence.contains("_____"))
                        for (a in q.answers) assertTrue("${p.id}: $a", a.split(" ").size <= q.maxWords)
                        assertTrue("${p.id}: ${q.answers}", q.answers.any { text.contains(it.lowercase()) })
                    }
                    else -> {}
                }
            }
            val kinds = p.questions.map { it::class }.toSet()
            assertEquals(p.id, 4, kinds.size)
        }
    }

    @Test
    fun sessionScoring() {
        val p = passages.first()
        val s = ReadingSession(p, Random(1))
        assertEquals(p.headings.toSet(), s.headingOptions.toSet())
        assertFalse(s.allAnswered)
        p.questions.forEachIndexed { i, q -> s.answer(i, q.correctAnswer()) }
        assertTrue(s.allAnswered)
        assertEquals(p.questions.size, s.correctCount)
        s.answer(0, "zzz")
        assertEquals(p.questions.size - 1, s.correctCount)
        s.answer(0, "")
        assertFalse(s.allAnswered)
    }

    @Test
    fun gapRules() {
        val g = GapQuestion("x _____", listOf("air quality"), "e")
        assertTrue(g.isCorrect("Air Quality"))
        assertTrue(g.isCorrect("air qualty"))
        assertFalse(g.isCorrect("the air quality"))
        assertFalse(g.isCorrect(""))
        assertTrue(TfngQuestion("s", Tfng.NOT_GIVEN, "e").isCorrect("not given"))
    }

    @Test
    fun bandTable() {
        assertEquals(9.0, IeltsBand.reading(40, 40), 0.0)
        assertEquals(9.0, IeltsBand.reading(15, 15), 0.0)
        assertEquals(7.0, IeltsBand.reading(30, 40), 0.0)
        assertEquals(6.0, IeltsBand.reading(9, 15), 0.0) // 24/40
        assertEquals(2.5, IeltsBand.reading(0, 15), 0.0)
        assertEquals("7.0", IeltsBand.format(7.0))
        assertEquals("6.5", IeltsBand.format(6.5))
    }

    @Test
    fun plannerOrder() {
        val first = ReadingPlanner.next(passages, emptyMap())
        assertNotNull(first)
        assertEquals("B2", first!!.level)
        val hist = passages.associate { it.id to ReadingRecord(15, 15, 100) }.toMutableMap()
        hist[passages[3].id] = ReadingRecord(5, 15, 200)
        assertEquals(passages[3].id, ReadingPlanner.next(passages, hist)!!.id)
        val r = ReadingRecord(7, 15, 123)
        assertEquals(r, ReadingRecord.decode(r.encode()))
    }
}
