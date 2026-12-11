package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StoryTest {
    private fun asset(name: String) =
        listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }.readText()

    private val book by lazy { StoryParser.parse(asset("stories.txt")) }
    private val words by lazy { WordParser.parse(asset("words.tsv")) }
    private val dict by lazy { StoryDictionary(words, book.globalGloss) }

    @Test
    fun storiesAreWellFormed() {
        val s = book.stories
        assertTrue(s.size >= 10)
        assertEquals(s.size, s.map { it.id }.toSet().size)
        assertEquals(listOf("A1", "A2", "B1", "B2"), s.map { it.level }.distinct())
        for (st in s) {
            assertTrue(st.id, st.paragraphs.size >= 4 && st.titleUz.isNotEmpty())
            assertTrue(st.id, st.questions.size >= 4)
            assertTrue(st.id, st.questions.all { it.answer in it.options && it.options.size >= 3 })
            val limit = when (st.level) { "A1" -> 70..200; "A2" -> 120..260; "B1" -> 150..340; else -> 250..480 }
            assertTrue("${st.id}: ${st.wordCount}", st.wordCount in limit)
        }
    }

    /** Har bir soʻzni bosganda tarjima chiqishi kerak: lugʻat, hikoya izohi yoki umumiy izoh. */
    @Test
    fun everyTokenHasTranslation() {
        val missing = book.stories.flatMap { st ->
            st.paragraphs.flatMap { p -> p.split(Regex("\\s+")) }
                .filter { Lemma.clean(it).isNotEmpty() && dict.lookup(it, st) == null }
                .map { "${st.id}: ${Lemma.clean(it)}" }
        }.distinct()
        assertTrue("Tarjimasiz: $missing", missing.isEmpty())
    }

    /** Darajalanganlik: lugʻatdagi soʻzlarning darajasi hikoya darajasidan 1 pogʻonadan oshmasin (izohlanmagan boʻlsa). */
    @Test
    fun vocabularyIsGraded() {
        val tooHard = book.stories.flatMap { st ->
            st.paragraphs.flatMap { p -> p.split(Regex("\\s+")) }.mapNotNull { tok ->
                val l = dict.lookup(tok, st) ?: return@mapNotNull null
                val w = l.word ?: return@mapNotNull null
                if (l.gloss == null && Topics.levelRank(w.level) > Topics.levelRank(st.level) + 1) "${st.id}: ${w.en} (${w.level})" else null
            }
        }.distinct()
        assertTrue("Juda qiyin: $tooHard", tooHard.isEmpty())
    }

    @Test
    fun lemmas() {
        assertEquals("go", Lemma.candidates("went")[1])
        assertTrue("stop" in Lemma.candidates("stopped,"))
        assertTrue("city" in Lemma.candidates("Cities"))
        assertTrue("bobur" in Lemma.candidates("Bobur's"))
        assertTrue("make" in Lemma.candidates("making"))
        assertTrue("run" in Lemma.candidates("running"))
        assertEquals("o'clock", Lemma.clean("o’clock."))
        assertEquals("", Lemma.clean("—"))
        assertEquals("go", dict.lookup("went", null)?.word?.en?.lowercase())
        assertEquals("apple", dict.lookup("apples.", null)?.word?.en)
        assertNull(dict.lookup("—", null))
    }
}
