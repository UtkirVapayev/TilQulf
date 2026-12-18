package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** B1 lugʻati kengaytmasi: hajm, mavzular, misollar sifati. */
class B1Test {
    private val words by lazy {
        val f = listOf("src/main/assets/words.tsv", "app/src/main/assets/words.tsv").map(::File).first { it.exists() }
        WordParser.parse(f.readText())
    }
    private val b1 by lazy { words.filter { it.level == "B1" } }

    @Test
    fun volumeAndTopics() {
        assertTrue("B1: ${b1.size}", b1.size in 900..1300)
        val topics = b1.groupBy { it.topic }
        assertTrue("mavzular: ${topics.keys}", topics.size >= 14)
        topics.forEach { (t, ws) -> assertTrue("$t: ${ws.size}", ws.size >= 20) }
    }

    @Test
    fun noConfusingDuplicates() {
        // Bitta mavzuda bir xil tarjima boʻlsa, tanlov savolida ikkita “toʻgʻri” javob chiqadi.
        b1.groupBy { it.topic }.forEach { (t, ws) ->
            val dup = ws.groupBy { it.uz }.filter { it.value.size > 1 }.keys
            assertTrue("$t: $dup", dup.isEmpty())
        }
        assertEquals(b1.size, b1.map { it.exampleEn }.toSet().size)
    }

    @Test
    fun examplesAreUsable() {
        for (w in b1) {
            assertTrue(w.en, w.exampleEn.last() in ".?!" && w.exampleUz.last() in ".?!")
            assertTrue(w.en, w.exampleEn.split(' ').size in 2..14)
            assertTrue(w.en, w.exampleUz.none { it in 'Ѐ'..'ӿ' } && w.uz.none { it in 'Ѐ'..'ӿ' })
        }
        val gappable = b1.count { Gap.canGap(it) }
        assertTrue("gap: $gappable / ${b1.size}", gappable >= b1.size * 0.6)
    }

    @Test
    fun courseHasManyB1Units() {
        val units = Course.build(words).filter { it.level == "B1" }
        assertTrue("B1 boʻlimlar: ${units.size}", units.size >= 20)
        assertTrue(units.any { it.title.startsWith("Sport va hobbi") })
    }
}
