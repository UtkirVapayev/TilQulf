package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VocabularyTest {
    private fun load(): Pair<String, List<Word>> {
        val file = listOf("src/main/assets/words.tsv", "app/src/main/assets/words.tsv")
            .map(::File).first { it.exists() }
        val text = file.readText()
        return text to WordParser.parse(text)
    }

    @Test fun everyLineParsesAndIsUnique() {
        val (text, words) = load()
        val dataLines = text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        assertEquals("har qator toʻgʻri va takrorlanmas boʻlishi kerak", dataLines.size, words.size)
        assertTrue(words.size >= 1000)
    }

    @Test fun topicsAndLevelsAreKnown() {
        val (_, words) = load()
        words.forEach {
            assertTrue("nomaʼlum mavzu: ${it.topic} (${it.en})", it.topic in Topics.keys)
            assertTrue("nomaʼlum daraja: ${it.level} (${it.en})", Topics.levelRank(it.level) < 6)
        }
        Topics.keys.forEach { key -> assertTrue("boʻsh mavzu: $key", words.any { it.topic == key }) }
    }

    @Test fun academicWordsSupportGapFill() {
        val (_, words) = load()
        val ielts = words.filter { it.topic.startsWith("ielts") || it.topic == "collocations" }
        assertTrue(ielts.size >= 550)
        ielts.forEach { assertTrue("boʻsh joy yasab boʻlmaydi: ${it.en}", Gap.canGap(it)) }
    }

    @Test fun wordFamiliesAreParsed() {
        val (_, words) = load()
        val analyse = words.first { it.en == "analyse" }
        assertTrue(analyse.forms.contains("analysis (n)"))
        assertTrue(words.count { it.forms.isNotBlank() } >= 80)
    }

    @Test fun academicWordListIsComplete() {
        val (_, words) = load()
        val awl = words.count { it.topic.startsWith("ielts") }
        assertTrue("AWL soʻzlari: $awl", awl >= 550)
        assertTrue(words.filter { it.topic == "ielts_c1" }.all { it.level == "C1" })
    }

    @Test fun everyWordCanBuildExercises() {
        val (_, words) = load()
        val plan = LessonPlan(words.take(10), words.drop(10).take(10))
        val s = LessonSession(plan, words, speakingEnabled = true)
        var steps = 0
        while (!s.isFinished && steps++ < 1000) {
            val ex = s.current!!
            if (ex.options.isNotEmpty()) assertEquals(4, ex.options.toSet().size)
            s.submit(true)
        }
        assertTrue(s.isFinished)
    }
}
