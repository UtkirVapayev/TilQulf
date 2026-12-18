package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** C1 kontenti (phrasal verbs, kollokatsiyalar). Kurs C1 da tugaydi — C2 yoʻq. */
class AdvancedTest {
    private val words by lazy {
        val f = listOf("src/main/assets/words.tsv", "app/src/main/assets/words.tsv").map(::File).first { it.exists() }
        WordParser.parse(f.readText())
    }

    @Test
    fun volumes() {
        val phrasal = words.filter { it.topic == "phrasal" }
        val colloc = words.filter { it.topic == "colloc_adv" || it.topic == "collocations" }
        assertTrue("phrasal ${phrasal.size}", phrasal.size >= 100)
        assertTrue("kollokatsiyalar ${colloc.size}", colloc.size >= 160)
        assertTrue(words.none { it.level == "C2" || it.topic == "idioms" })
        assertTrue(words.count { it.level == "C1" } >= 500)
        assertTrue(phrasal.all { it.level == "C1" })
    }

    /** Misol gapda ibora aynan uchrasin — “boʻsh joyni toʻldiring” mashqi ishlashi uchun. */
    @Test
    fun examplesContainPhrase() {
        val adv = words.filter { it.topic in setOf("phrasal", "colloc_adv") }
        val gappable = adv.count { Gap.canGap(it) }
        assertTrue("gap: $gappable / ${adv.size}", gappable >= adv.size * 0.8)
        assertTrue(adv.all { it.exampleEn.endsWith(".") || it.exampleEn.endsWith("?") || it.exampleEn.endsWith("!") })
    }

    @Test
    fun courseEndsAtC1() {
        val units = Course.build(words)
        assertEquals("C1", units.last().level)
        assertTrue(units.none { it.level == "C2" })
    }
}
