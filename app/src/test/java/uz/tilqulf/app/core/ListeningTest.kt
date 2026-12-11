package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ListeningTest {
    private val sections: List<ListeningSection> by lazy {
        val file = listOf("src/main/assets/listening.txt", "app/src/main/assets/listening.txt")
            .map(::File).first { it.exists() }
        ListeningParser.parse(file.readText())
    }

    @Test
    fun parsesAllSections() {
        assertTrue(sections.size >= 6)
        assertEquals(sections.size, sections.map { it.id }.toSet().size)
        assertEquals(setOf(1, 2, 3, 4), sections.map { it.part }.toSet())
        for (s in sections) {
            assertTrue(s.id, s.lines.size >= 8)
            assertTrue(s.id, s.questions.size >= 9)
            assertTrue(s.id, s.context.isNotBlank() && s.limit in 1..3)
            assertTrue(s.id, Topics.levelRank(s.level) < 5)
            // Har bir soʻzlovchining ovozi berilgan.
            val speakers = s.lines.map { it.speaker }.toSet()
            assertEquals(s.id, speakers, s.voices.map { it.speaker }.toSet())
            assertTrue(s.id, s.voices.all { it.accent in setOf("GB", "US", "AU") })
        }
    }

    @Test
    fun answersAreInTranscriptAndWithinLimit() {
        for (s in sections) {
            val t = TextMatch.normalize(s.transcript)
            for (q in s.questions) {
                assertTrue("${s.id}: $q", q.isCorrect(q.correctAnswer()))
                assertTrue(q.explanation.isNotBlank())
                if (q is GapQuestion) {
                    assertTrue(q.sentence.contains("_____"))
                    assertTrue(q.strict)
                    for (a in q.answers) assertTrue("${s.id}: $a", GapQuestion.wordCount(a) <= s.limit)
                    assertTrue("${s.id}: ${q.answers}", q.answers.any { t.contains(TextMatch.normalize(it)) })
                }
                if (q is ChoiceQuestion) assertEquals(4, q.options.size)
            }
        }
    }

    @Test
    fun answersAppearInAudioOrder() {
        // IELTS'da savollar audio tartibida keladi.
        for (s in sections) {
            val t = TextMatch.normalize(s.transcript)
            var last = -1
            for (q in s.questions.filterIsInstance<GapQuestion>()) {
                val pos = q.answers.map { t.indexOf(TextMatch.normalize(it), last + 1) }.filter { it >= 0 }.minOrNull()
                assertTrue("${s.id}: ${q.answers} tartibda emas", pos != null)
                last = pos!!
            }
        }
    }

    @Test
    fun strictSpellingAndNumbers() {
        val g = GapQuestion("x _____", listOf("ten percent", "10%"), "e", maxWords = 2, strict = true)
        assertTrue(g.isCorrect("10%"))
        assertTrue(g.isCorrect("Ten percent"))
        assertFalse(g.isCorrect("ten persent"))
        val one = GapQuestion("x _____", listOf("Fletcher"), "e", maxWords = 1, strict = true)
        assertTrue(one.isCorrect("fletcher"))
        assertFalse(one.isCorrect("Flecher"))
        assertFalse(one.isCorrect("Mr Fletcher"))
        assertEquals(0, GapQuestion.wordCount("42"))
        assertEquals(1, GapQuestion.wordCount("14th"))
        // Reading rejimida 1 ta harf xatosi kechiriladi.
        assertTrue(GapQuestion("x", listOf("evaporation"), "e").isCorrect("evaporaton"))
    }

    @Test
    fun sessionAndBand() {
        val s = ListeningSession(sections.first())
        s.section.questions.forEachIndexed { i, q -> s.answer(i, q.correctAnswer()) }
        assertEquals(s.total, s.correctCount)
        s.answer(0, " ")
        assertEquals(s.total - 1, s.answeredCount)
        assertEquals(9.0, IeltsBand.listening(40, 40), 0.0)
        assertEquals(7.0, IeltsBand.listening(30, 40), 0.0)
        assertEquals(6.5, IeltsBand.listening(26, 40), 0.0)
        assertEquals(5.5, IeltsBand.listening(18, 40), 0.0)
        assertEquals(sections.minByOrNull { Topics.levelRank(it.level) }!!.level, ListeningPlanner.next(sections, emptyMap())!!.level)
    }
}
