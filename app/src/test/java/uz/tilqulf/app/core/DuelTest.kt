package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class DuelTest {
    private val words by lazy {
        WordParser.parse(listOf("src/main/assets/words.tsv", "app/src/main/assets/words.tsv").map(::File).first { it.exists() }.readText())
    }

    @Test
    fun points() {
        assertEquals(0, Duel.points(false, 100))
        assertEquals(150, Duel.points(true, 0))
        assertEquals(125, Duel.points(true, 5000))
        assertEquals(100, Duel.points(true, 60_000))
    }

    @Test
    fun matchFlow() {
        val qs = Duel.questions("A1", words, Random(3))
        assertEquals(Duel.QUESTIONS, qs.size)
        assertTrue(qs.all { it.correct in it.options && LevelQuiz.DONT_KNOW !in it.options && it.options.size == 4 })
        val m = DuelMatch(listOf("Ali", "Vali"), qs)
        while (!m.turnOver) m.answer(m.current!!.correct, 1000)
        m.nextPlayer()
        while (!m.turnOver) { m.answer("xato", 1000) }
        m.nextPlayer()
        assertTrue(m.finished)
        assertEquals(10, m.correct(0))
        assertEquals(0, m.score(1))
        assertEquals(0, m.winner)
        val draw = DuelMatch(listOf("A", "B"), qs)
        repeat(2) { while (!draw.turnOver) draw.timeout(); draw.nextPlayer() }
        assertNull(draw.winner)
        assertFalse(draw.current != null)
    }
}
