package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PronScoreTest {
    private val target = "I would like a cup of tea."

    @Test
    fun perfectAndPartial() {
        assertEquals(100, PronScore.score(target, listOf("i would like a cup of tea"))!!.percent)
        val partial = PronScore.score(target, listOf("I would like a cap of tea"))!!
        assertTrue(partial.percent in 70..95)
        assertTrue(partial.diff.tokens.any { !it.ok && it.word == "cup" })
        val bad = PronScore.score(target, listOf("hello world"))!!
        assertTrue(bad.percent < 40)
    }

    @Test
    fun bestCandidateAndConfidence() {
        val r = PronScore.score(target, listOf("I would like a cap of tea", "I would like a cup of tea"))!!
        assertEquals("I would like a cup of tea", r.heard)
        assertEquals(96, r.percent) // 2-variant: 4% kamaytiriladi
        val low = PronScore.score(target, listOf("I would like a cup of tea"), floatArrayOf(0.1f))!!
        assertTrue(low.percent < 100)
        assertNull(PronScore.score(target, emptyList()))
        assertEquals("🌟 Ajoyib", PronScore.grade(95))
        assertEquals("🔁 Yana urinib koʻring", PronScore.grade(30))
    }
}
