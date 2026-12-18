package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class CheckpointTest {
    private fun asset(name: String) =
        listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }.readText()

    private val bank by lazy {
        DiagnosticBank(WordParser.parse(asset("words.tsv")), StarterParser.parse(asset("grammar.txt")), Random(7))
    }

    @Test
    fun everyLevelHasFullExam() {
        for (lv in listOf("A1", "A2", "B1", "B2", "C1", "C2")) {
            val qs = Checkpoint.questions(bank, lv)
            assertEquals("$lv: ${qs.groupBy { it.skill }.mapValues { it.value.size }}", 20, qs.size)
            assertTrue(qs.all { it.level == lv && it.answer in it.options })
            assertEquals(qs.size, qs.map { it.prompt + it.display + it.speak + it.answer }.toSet().size)
        }
    }

    @Test
    fun passRule() {
        assertEquals(16, Checkpoint.need(20))
        assertTrue(Checkpoint.passed(16, 20))
        assertFalse(Checkpoint.passed(15, 20))
        assertFalse(Checkpoint.passed(0, 0))
        val s = CheckpointSession("A1", Checkpoint.questions(bank, "A1"))
        while (!s.isFinished) s.answer(s.current!!.answer)
        assertTrue(s.passed)
        assertEquals(20, s.breakdown.values.sumOf { it.second })
    }

    @Test
    fun certificateRoundTrip() {
        val c = Certificate("B2", "Ali | Vali", 18, 20, 20_000)
        val d = Certificate.decode(c.encode())!!
        assertEquals("Ali   Vali", d.name)
        assertEquals(90, d.percent)
        assertEquals(d.code, Certificate.decode(d.encode())!!.code)
        assertTrue(d.code.startsWith("NE-B2-"))
    }
}
