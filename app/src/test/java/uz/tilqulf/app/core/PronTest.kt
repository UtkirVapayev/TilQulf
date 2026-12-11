package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class PronTest {
    private fun asset(name: String) =
        listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }.readText()

    private val book by lazy { PronParser.parse(asset("pronunciation.txt")) }

    @Test
    fun contentIsWellFormed() {
        assertTrue(book.sets.size >= 10)
        assertEquals(book.sets.size, book.sets.map { it.id }.toSet().size)
        for (s in book.sets) {
            assertTrue(s.id, s.pairs.size >= 6 && s.tips.isNotEmpty() && s.sounds.isNotEmpty())
            assertTrue(s.id, s.pairs.all { (a, b) -> a.isNotBlank() && b.isNotBlank() && !a.equals(b, true) })
            assertEquals(s.id, s.pairs.size, s.pairs.toSet().size)
        }
        assertTrue(book.shadows.size >= 30)
        assertTrue(book.shadows.map { it.level }.containsAll(listOf("A1", "A2", "B1", "B2", "C1")))
    }

    @Test
    fun pairQuestions() {
        val r = Random(5)
        for (s in book.sets) {
            val qs = MinimalPairQuiz.questions(s, r)
            assertEquals(12, qs.size)
            for (q in qs) {
                assertTrue(q.answer in q.options)
                when (q.kind) {
                    PairKind.WHICH -> assertEquals(listOf(q.answer), q.play)
                    PairKind.SAME_DIFFERENT -> assertEquals(
                        if (q.play[0] == q.play[1]) MinimalPairQuiz.SAME else MinimalPairQuiz.DIFFERENT, q.answer,
                    )
                }
            }
            assertTrue(qs.any { it.kind == PairKind.SAME_DIFFERENT })
        }
    }

    @Test
    fun speakVerdict() {
        assertEquals(SpeakVerdict.CORRECT, PairSpeakCheck.verdict(listOf("sheep"), "sheep", "ship"))
        assertEquals(SpeakVerdict.OTHER_WORD, PairSpeakCheck.verdict(listOf("ship", "sheep"), "sheep", "ship"))
        assertEquals(SpeakVerdict.CORRECT, PairSpeakCheck.verdict(listOf("the sheep"), "sheep", "ship"))
        assertEquals(SpeakVerdict.UNCLEAR, PairSpeakCheck.verdict(listOf("cheap"), "sheep", "ship"))
        assertEquals(SpeakVerdict.UNCLEAR, PairSpeakCheck.verdict(emptyList(), "sheep", "ship"))
    }

    @Test
    fun wordDiff() {
        val full = WordDiff.compare("Hello, my name is Anna.", "hello my name is anna")
        assertEquals(1f, full.score, 0.001f)
        val missing = WordDiff.compare("I like tea with milk.", "I like tea milk")
        assertEquals(listOf(true, true, true, false, true), missing.tokens.map { it.ok })
        assertEquals(0.8f, missing.score, 0.001f)
        val extra = WordDiff.compare("See you tomorrow!", "see you see tomorrow")
        assertEquals(3, extra.matched)
        assertEquals(1, extra.extra)
        val typo = WordDiff.compare("It was beautiful", "it was beautifull")
        assertEquals(3, typo.matched)
        assertFalse(WordDiff.compare("It was cold", "it was hot").tokens.last().ok)
        assertEquals(0f, WordDiff.compare("Hello", "").score, 0.001f)
        val dash = WordDiff.compare("A present — a plate", "a present a plate")
        assertEquals(1f, dash.score, 0.001f)
        assertEquals(1f, WordDiff.best("Nice to meet you.", listOf("nice to me too", "nice to meet you"))!!.score, 0.001f)
    }

    @Test
    fun dictationPicks() {
        val words = WordParser.parse(asset("words.tsv"))
        val d = Dictation.pick(words, "A1", Random(1), 20)
        assertEquals(20, d.size)
        assertTrue(d.all { Topics.levelRank(it.level) <= 0 && it.exampleEn.split(' ').size in 4..12 })
    }
}
