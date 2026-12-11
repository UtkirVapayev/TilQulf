package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class DiagnosticTest {
    private fun asset(name: String) =
        listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }.readText()

    private val words by lazy { WordParser.parse(asset("words.tsv")) }
    private val grammar by lazy { StarterParser.parse(asset("grammar.txt")) }
    private fun bank(seed: Int) = DiagnosticBank(words, grammar, Random(seed))

    @Test
    fun everySkillHasLevelsAndValidQuestions() {
        val b = bank(1)
        for (sk in Skill.entries) {
            val lv = b.levels(sk)
            assertTrue("$sk: $lv", lv.size >= 3 && lv.first() == "A1")
            for (l in lv) {
                val qs = b.questions(sk, l, 3)
                assertEquals("$sk $l", 3, qs.size)
                for (q in qs) {
                    assertTrue("$sk $l ${q.display}", q.answer in q.options && q.options.size >= 3)
                    assertEquals(q.options.size, q.options.toSet().size)
                    if (sk == Skill.LISTENING) assertTrue(q.speak != null && q.display.isEmpty()) else assertNull(q.speak)
                }
            }
        }
        assertEquals(listOf("A1", "A2", "B1", "B2", "C1", "C2"), b.levels(Skill.VOCABULARY))
        assertEquals(listOf("A1", "A2", "B1", "B2", "C1", "C2"), b.levels(Skill.GRAMMAR))
    }

    private fun run(seed: Int, correct: (DiagQuestion) -> Boolean): DiagnosticSession {
        val s = DiagnosticSession(bank(seed))
        var guard = 0
        while (!s.isFinished && guard++ < 500) {
            val q = s.current!!
            s.answer(if (correct(q)) q.answer else q.options.first { it != q.answer })
        }
        assertTrue(s.isFinished)
        return s
    }

    @Test
    fun perfectAnswersReachTopAndWrongStayPre() {
        val top = run(2) { true }.result(0)
        val b = bank(2)
        for (sk in Skill.entries) assertEquals(b.levels(sk).last(), top.levels[sk])
        val zero = run(3) { false }
        assertEquals(8, zero.asked)
        assertEquals("PRE", zero.result(0).overall)
    }

    @Test
    fun ladderStopsAtLevelOfKnowledge() {
        val rank = mapOf("A1" to 0, "A2" to 1, "B1" to 2)
        // Faqat B1 gacha biladi, grammatikada esa faqat A1.
        val r = run(4) { q -> (rank[q.level] ?: 9) <= if (q.skill == Skill.GRAMMAR) 0 else 2 }.result(5)
        assertEquals("B1", r.levels[Skill.VOCABULARY])
        assertEquals("A1", r.levels[Skill.GRAMMAR])
        assertEquals(Skill.GRAMMAR, r.weakest)
        assertEquals("A2", r.overall) // (3+1+3+3)/4 = 2.5 → A2
        assertEquals(r, DiagnosticResult.decode(r.encode()))
        assertNull(DiagnosticResult.decode("x;y"))
    }

    @Test
    fun oneMistakePerLevelStillPasses() {
        // Har darajada birinchi savol xato, qolganlari toʻgʻri → 1/2 → qoʻshimcha savol → 2/3 → oʻtadi.
        var seen = ""
        var n = 0
        val s = run(6) { q ->
            val key = "${q.skill}${q.level}"
            if (key != seen) { seen = key; n = 0 }
            n++ > 0
        }
        val r = s.result(0)
        val b = bank(6)
        for (sk in Skill.entries) assertEquals(b.levels(sk).last(), r.levels[sk])
    }

    @Test
    fun adviceAndOverall() {
        for (sk in Skill.entries) for (lv in listOf("PRE", "A1", "B2", "C2")) assertTrue(Diagnostic.advice(sk, lv).size >= 3)
        assertEquals("C2", Diagnostic.overall(listOf("C2", "C2")))
        assertEquals("B1", Diagnostic.overall(listOf("A2", "B2")))
        assertEquals("PRE", Diagnostic.overall(emptyList()))
        assertEquals("A1", Diagnostic.nextLevel("PRE"))
        assertEquals("C2", Diagnostic.nextLevel("C2"))
    }

    @Test
    fun weeklyReport() {
        val log = mapOf(100L to 50, 98L to 20, 94L to 10, 90L to 30, 93L to 5)
        val r = WeeklyReport.build(log, 100)
        assertEquals(7, r.days.size)
        assertEquals(94L, r.days.first().first)
        assertEquals(80, r.total)
        assertEquals(35, r.previousTotal)
        assertEquals(3, r.activeDays)
        assertEquals(100L to 50, r.bestDay)
        assertEquals(128, r.changePercent)
        assertNull(WeeklyReport.build(emptyMap(), 100).changePercent)
        assertNull(WeeklyReport.build(emptyMap(), 100).bestDay)
    }
}
