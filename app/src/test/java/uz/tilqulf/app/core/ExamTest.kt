package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExamTest {
    private fun asset(name: String) = listOf("src/main/assets/$name", "app/src/main/assets/$name")
        .map(::File).first { it.exists() }.readText()

    @Test
    fun writingTasksParse() {
        val tasks = Exam.parseWriting(asset("writing.txt"))
        assertTrue(tasks.size >= 10)
        assertEquals(tasks.size, tasks.map { it.id }.toSet().size)
        for (t in tasks) {
            assertTrue(t.id, t.task in 1..2 && t.prompt.length > 80 && t.title.isNotBlank())
            assertTrue(t.id, t.prompt.contains("${t.minWords} words"))
            assertEquals(4, t.criteriaNames.size)
            if (t.task == 1) {
                assertTrue(t.id, t.table.size >= 3)
                assertEquals(t.id, 1, t.table.map { it.size }.toSet().size)
                assertEquals("Task Achievement", t.criteriaNames[0])
            } else {
                assertTrue(t.table.isEmpty())
                assertEquals("Task Response", t.criteriaNames[0])
            }
        }
        assertTrue(tasks.any { it.task == 1 } && tasks.count { it.task == 2 } >= 6)
    }

    @Test
    fun speakingSetsParse() {
        val sets = Exam.parseSpeaking(asset("speaking.txt"))
        assertTrue(sets.size >= 6)
        for (s in sets) {
            assertTrue(s.id, s.part1.size >= 3 && s.part3.size >= 3)
            assertTrue(s.id, s.cue.startsWith("Describe"))
            assertEquals(s.id, 4, s.cuePoints.size)
            assertTrue(s.cueCard().contains("You should say:"))
            (s.part1 + s.part3).forEach { q -> assertTrue("${s.id}: $q", q.endsWith("?") || q.endsWith(".")) }
        }
    }

    @Test
    fun countsAndBands() {
        assertEquals(6, Exam.wordCount("  In 2025, internet use rose sharply. "))
        assertEquals(0, Exam.wordCount(" ,  . "))
        val a = SpokenAnswer(1, "q", "one two three four five six", 3)
        assertEquals(120, a.wpm)
        assertEquals(0, SpokenAnswer(1, "q", "x", 0).wpm)
        assertEquals(6.5, Exam.overall(listOf(6.5, 6.5, 6.0, 7.0)), 0.0) // 6.5
        assertEquals(6.5, Exam.overall(listOf(6.0, 6.5, 6.5, 6.0)), 0.0) // 6.25 → 6.5
        assertEquals(6.0, Exam.overall(listOf(6.0, 6.0, 6.0, 6.5)), 0.0) // 6.125 → 6.0
        assertEquals(7.0, Exam.overall(listOf(7.0, 7.0, 6.5, 7.0)), 0.0) // 6.875 → 7.0
    }
}
