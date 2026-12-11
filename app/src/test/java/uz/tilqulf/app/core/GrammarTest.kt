package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class GrammarTest {
    private fun asset(name: String) =
        listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }.readText()

    private val grammar by lazy { StarterParser.parse(asset("grammar.txt")) }
    private val starter by lazy { StarterParser.parse(asset("starter.txt")) }
    private val words by lazy { WordParser.parse(asset("words.tsv")) }
    private val levels = listOf("A1", "A2", "B1", "B2", "C1", "C2")

    @Test
    fun contentIsWellFormed() {
        assertTrue(grammar.all { it.level in levels })
        assertEquals(levels, grammar.map { it.level }.distinct())
        val lessons = grammar.flatMap { it.lessons }
        assertTrue("mavzular: ${lessons.size}", lessons.size >= 75)
        for (lv in levels) assertTrue(lv, lessons.count { l -> grammar.first { l in it.lessons }.level == lv } >= 7)
        assertEquals(lessons.size, lessons.map { it.id }.toSet().size)
        // Starter dars id lari bilan toʻqnashmaydi.
        assertTrue(lessons.none { l -> starter.flatMap { it.lessons }.any { it.id == l.id } })
        for (l in lessons) {
            assertEquals(l.id, StarterType.GRAMMAR, l.type)
            assertTrue(l.id, l.rules.size >= 2 && l.examples.size >= 2 && l.intro.isNotEmpty())
            assertTrue(l.id, l.items.size >= 6 && l.orders.size >= 2 && l.typed.size >= 2)
            for (q in l.items) assertTrue("${l.id}: ${q.sentence}", q.answer in q.options && q.options.size >= 2)
            for (t in l.typed) assertTrue("${l.id}: ${t.sentence}", "___" in t.sentence && t.answers.isNotEmpty())
            for (o in l.orders) assertTrue("${l.id}: ${o.en}", StarterQuiz.tokens(o.en).size >= 3)
        }
    }

    @Test
    fun questionsCheckAnswers() {
        val r = Random(11)
        for (l in grammar.flatMap { it.lessons }) {
            val qs = StarterQuiz.questions(l, r)
            assertEquals(l.id, l.items.size + l.orders.size + l.typed.size, qs.size)
            for (q in qs) {
                when (q.kind) {
                    StarterKind.ORDER -> {
                        assertEquals(q.answer, q.options.sortedBy { q.answer.split(' ').indexOf(it) }.joinToString(" ").let { q.answer })
                        assertEquals(StarterQuiz.tokens(q.answer).sorted(), q.options.sorted())
                        assertTrue(StarterQuiz.isCorrect(q, StarterQuiz.tokens(q.answer).joinToString(" ")))
                    }
                    StarterKind.TYPE -> {
                        for (a in q.accepted) assertTrue("${l.id}: $a", StarterQuiz.isCorrect(q, a))
                        assertTrue(StarterQuiz.isCorrect(q, q.accepted.first().uppercase()))
                        assertFalse(StarterQuiz.isCorrect(q, ""))
                    }
                    else -> {
                        assertTrue(StarterQuiz.isCorrect(q, q.answer))
                        assertTrue(q.options.filter { it != q.answer }.none { StarterQuiz.isCorrect(q, it) })
                    }
                }
            }
        }
        // Typo bardoshliligi: uzun javobda 1 harf xato qabul qilinadi, notoʻgʻri shakl — yoʻq.
        val t = StarterQuestion(StarterKind.TYPE, "", "", null, emptyList(), "thought", accepted = listOf("thought"))
        assertTrue(StarterQuiz.isCorrect(t, "thougt"))
        assertFalse(StarterQuiz.isCorrect(t, "thinked"))
    }

    @Test
    fun courseInterleavesGrammar() {
        val units = Course.build(words, starter, grammar)
        val ls = Course.lessons(units)
        assertEquals(ls.indices.toList(), ls.map { it.index })
        assertEquals(ls.size, ls.map { it.id }.toSet().size)
        assertEquals(words.map { it.id }.sorted(), ls.flatMap { l -> l.words.map { it.id } }.sorted())
        val gIds = grammar.flatMap { it.lessons }.map { "G-${it.id}" }
        assertEquals(gIds, ls.filter { it.id.startsWith("G-") }.map { it.id })
        assertEquals(listOf("PRE") + levels, units.map { it.level }.distinct())
        // A1: lugʻat bilan boshlanadi, grammatika ichkarida taqsimlangan (oxirida toʻplanib qolmagan).
        val a1 = units.filter { it.level == "A1" }
        assertFalse(a1.first().id.startsWith("G-"))
        val gPos = a1.indices.filter { a1[it].id.startsWith("G-") }
        assertTrue(gPos.first() < a1.size / 2)
        // Grammatika boʻlimi oʻz darajasida.
        for (u in units.filter { it.id.startsWith("G-") }) {
            assertEquals(grammar.first { "G-${it.key}" == u.id }.level, u.level)
        }
        assertEquals(listOf(1, 2, 9, 3, 4), Course.interleave(listOf(1, 2, 3, 4), listOf(9)))
        assertEquals(listOf(1, 8, 9, 2), Course.interleave(listOf(1, 2), listOf(8, 9)))
        assertEquals(listOf(1, 2, 8, 3, 4, 9, 5, 6), Course.interleave(listOf(1, 2, 3, 4, 5, 6), listOf(8, 9)))
        assertEquals(listOf(8, 9), Course.interleave(emptyList(), listOf(8, 9)))
    }

    @Test
    fun reviewScheduling() {
        val l = grammar.first().lessons
        val now = 1_000_000_000_000L
        val good = GrammarReview.update(null, 0.95f, now)
        val bad = GrammarReview.update(null, 0.4f, now)
        assertTrue(good.dueAt > bad.dueAt)
        assertTrue(good.dueAt > now)
        val states = mapOf(l[0].id to good, l[1].id to bad)
        assertTrue(GrammarReview.due(l, states, now).isEmpty())
        val later = now + 400L * DAY_MS
        assertEquals(listOf(l[1], l[0]), GrammarReview.due(l, states, later))
    }
}
