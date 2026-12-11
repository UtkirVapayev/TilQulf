package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class StarterTest {
    private fun asset(name: String) =
        listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }.readText()

    private val units by lazy { StarterParser.parse(asset("starter.txt")) }
    private val words by lazy { WordParser.parse(asset("words.tsv")) }

    @Test
    fun parsesStarterFile() {
        val keys = units.map { it.key }
        assertEquals(listOf("alphabet", "sounds", "greetings", "numbers", "tobe", "firstgrammar", "starter"), keys)
        val abc = units.first { it.key == "alphabet" }
        assertEquals(5, abc.lessons.size)
        // Alifbo darslari 26 harfni toʻliq qamraydi.
        assertEquals(('A'..'Z').map { it.toString() }, abc.lessons.take(4).flatMap { l -> l.letters.map { it.letter } })
        assertEquals(26, abc.lessons[4].letters.size)
        val all = units.flatMap { it.lessons }
        assertEquals(all.size, all.map { it.id }.toSet().size)
        for (l in all) {
            when (l.type) {
                StarterType.LETTERS -> assertTrue(l.id, l.letters.isNotEmpty())
                StarterType.PHONICS -> assertTrue(l.id, l.groups.size >= 2 && l.groups.all { it.words.size >= 3 })
                StarterType.NUMBERS -> assertTrue(l.id, l.numbers.size >= 5)
                StarterType.GRAMMAR -> {
                    assertTrue(l.id, l.items.size >= 6 && l.rules.isNotEmpty())
                    assertTrue(l.id, l.items.all { it.answer in it.options && it.options.size >= 2 })
                }
            }
        }
        assertEquals((20..100 step 10).toList(), all.first { it.id == "num-3" }.numbers)
        // @words boʻlimlarida PRE soʻzlari bor.
        for (u in units.filter { it.wordsTopic != null }) {
            assertTrue(u.key, words.count { it.level == "PRE" && it.topic == u.wordsTopic } >= 12)
        }
    }

    @Test
    fun questionsAreValid() {
        val r = Random(7)
        for (l in units.flatMap { it.lessons }) {
            repeat(5) {
                val qs = StarterQuiz.questions(l, r)
                assertTrue(l.id, qs.isNotEmpty() && qs.size <= StarterQuiz.REVIEW_LIMIT)
                for (q in qs) {
                    assertTrue("${l.id} ${q.kind}", q.answer in q.options)
                    assertEquals("${l.id} ${q.kind} ${q.options}", q.options.size, q.options.toSet().size)
                    assertTrue("${l.id} ${q.kind}", q.options.size >= 2)
                }
            }
        }
        // Harflar darsida har harf kamida bir marta soʻraladi.
        val abc1 = units.first().lessons.first()
        val qs = StarterQuiz.questions(abc1, Random(1))
        assertEquals(12, qs.size)
        val asked = qs.map { q -> if (q.kind == StarterKind.FIRST_LETTER) q.speak!!.first().uppercase() else q.answer }.toSet()
        assertEquals(abc1.letters.map { it.letter }.toSet(), asked)
    }

    @Test
    fun numberWords() {
        assertEquals("zero", NumberWords.of(0))
        assertEquals("thirteen", NumberWords.of(13))
        assertEquals("thirty", NumberWords.of(30))
        assertEquals("forty-five", NumberWords.of(45))
        assertEquals("one hundred", NumberWords.of(100))
    }

    @Test
    fun sessionRequeuesMistakes() {
        val l = units.first { it.key == "tobe" }.lessons.first()
        val qs = StarterQuiz.questions(l, Random(3)).take(3)
        val s = StarterSession(l, qs)
        val first = s.current!!
        assertFalse(s.answer(first.options.first { it != first.answer }))
        s.next()
        assertEquals(3, s.remaining)
        while (!s.isFinished) {
            val q = s.current!!
            assertTrue(s.answer(q.answer))
            s.next()
        }
        assertNull(s.current)
        assertEquals(2, s.correctFirstTry)
        assertEquals(2f / 3, s.accuracy, 0.001f)
        assertEquals(1f, s.progress, 0.001f)
    }

    @Test
    fun courseWithStarter() {
        val built = Course.build(words, units)
        val ls = Course.lessons(built)
        assertEquals((ls.indices).toList(), ls.map { it.index })
        assertEquals(ls.size, ls.map { it.id }.toSet().size)
        // Har soʻz aynan bir marta.
        val ids = ls.flatMap { l -> l.words.map { it.id } }
        assertEquals(words.map { it.id }.sorted(), ids.sorted())
        val pre = built.filter { it.level == "PRE" }
        assertEquals("PRE-alphabet", pre.first().id)
        assertEquals("PRE-abc-1", ls.first().id)
        assertTrue(ls.first().starter != null && ls.first().words.isEmpty())
        assertEquals(units.map { it.title }, pre.map { it.title.removeSuffix(" 2") }.distinct())
        assertEquals("A1", built[pre.size].level)
        // Soʻzsiz (maxsus) dars avtomatik "bajarilgan" hisoblanmaydi.
        val p = CourseProgress(ls, emptyMap(), emptySet())
        assertEquals(ls.first(), p.next)
        assertNull(p.starsOf(ls.first()))
        val p2 = CourseProgress(ls, mapOf(ls.first().id to 2), emptySet())
        assertEquals(ls[1], p2.next)
    }
}
