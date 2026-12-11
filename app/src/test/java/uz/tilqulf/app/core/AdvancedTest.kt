package uz.tilqulf.app.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 8-bosqich: C1–C2 kontenti (phrasal verbs, idiomalar, kollokatsiyalar). */
class AdvancedTest {
    private val words by lazy {
        val f = listOf("src/main/assets/words.tsv", "app/src/main/assets/words.tsv").map(::File).first { it.exists() }
        WordParser.parse(f.readText())
    }

    @Test
    fun volumes() {
        val phrasal = words.filter { it.topic == "phrasal" }
        val idioms = words.filter { it.topic == "idioms" }
        val colloc = words.filter { it.topic == "colloc_adv" || it.topic == "collocations" }
        assertTrue("phrasal ${phrasal.size}", phrasal.size >= 100)
        assertTrue("idioms ${idioms.size}", idioms.size >= 70)
        assertTrue("kollokatsiyalar ${colloc.size}", colloc.size >= 300)
        assertTrue(words.count { it.level == "C2" } >= 200)
        assertTrue(phrasal.all { it.level == "C1" } && idioms.all { it.level == "C2" })
    }

    /** Misol gapda ibora aynan uchrasin — “boʻsh joyni toʻldiring” mashqi ishlashi uchun. */
    @Test
    fun examplesContainPhrase() {
        val adv = words.filter { it.topic in setOf("phrasal", "idioms", "colloc_adv") }
        val gappable = adv.count { Gap.canGap(it) }
        assertTrue("gap: $gappable / ${adv.size}", gappable >= adv.size * 0.8)
        assertTrue(adv.all { it.exampleEn.endsWith(".") || it.exampleEn.endsWith("?") || it.exampleEn.endsWith("!") })
    }

    @Test
    fun courseHasC2() {
        val units = Course.build(words)
        val c2 = units.filter { it.level == "C2" }
        assertTrue(c2.isNotEmpty())
        assertTrue(c2.any { it.title.startsWith("Idiomalar") })
    }
}
