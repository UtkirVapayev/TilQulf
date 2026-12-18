package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class MiniGamesTest {
    private fun asset(name: String) =
        listOf("src/main/assets/$name", "app/src/main/assets/$name").map(::File).first { it.exists() }.readText()

    private val words by lazy { WordParser.parse(asset("words.tsv")) }
    private val grammarLessons by lazy {
        (StarterParser.parse(asset("starter.txt")) + StarterParser.parse(asset("grammar.txt"))).flatMap { it.lessons }
    }

    @Test
    fun scoreAndCombo() {
        val s = ScoreKeeper()
        assertEquals(10, s.hit())
        assertEquals(12, s.hit())
        assertEquals(14, s.hit())
        s.miss()
        assertEquals(10, s.hit())
        assertEquals(46, s.score)
        assertEquals(3, s.bestCombo)
        assertEquals(4, s.correct)
        assertEquals(1, s.wrong)
        repeat(30) { s.hit() }
        assertEquals(31, s.bestCombo)
        // Bonus 20 bilan cheklangan.
        assertEquals(30, s.hit())
        assertEquals(60, Xp.game(100))
        assertEquals(30, Xp.game(10))
    }

    @Test
    fun poolPrefersLearned() {
        val r = Random(1)
        val learned = words.filter { it.level == "B2" }.take(50).map { it.id }.toSet()
        val pool = GamePool.words(words, learned, "A1", r)
        assertTrue(pool.all { it.id in learned })
        val fresh = GamePool.words(words, emptySet(), "A1", r)
        assertTrue(fresh.size >= 40)
        assertTrue(fresh.all { Topics.levelRank(it.level) <= 0 })
        val pre = GamePool.words(words, emptySet(), "PRE", r)
        assertTrue(pre.all { Topics.levelRank(it.level) <= 0 })
    }

    @Test
    fun choiceAndMatch() {
        val r = Random(2)
        val pool = GamePool.words(words, emptySet(), "A2", r)
        val stream = ChoiceStream(pool, r)
        repeat(200) {
            val q = stream.next()
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.toSet().size)
            assertTrue(q.answer in q.options)
        }
        val m = MatchRound(pool, r)
        assertEquals(6, m.pairs.size)
        assertEquals(m.left.map { it.id }.toSet(), m.right.map { it.id }.toSet())
        val a = m.left[0]
        val other = m.right.first { it.id != a.id }
        assertFalse(m.tryMatch(a.id, other.id))
        assertTrue(m.tryMatch(a.id, a.id))
        assertFalse(m.tryMatch(a.id, a.id)) // allaqachon juftlangan
        for (w in m.left) m.tryMatch(w.id, w.id)
        assertTrue(m.isComplete)
    }

    @Test
    fun buildPuzzles() {
        val r = Random(3)
        val ok = words.filter(BuildPuzzle::suitable)
        assertTrue(ok.size > 300)
        for (w in ok.take(300)) {
            val p = BuildPuzzle.of(w, r)
            assertEquals(p.target.length + 2, p.tiles.size)
            assertEquals(p.target.toList().sorted(), p.tiles.filter { it in p.target }.let { tiles ->
                // Chalgʻituvchilar soʻzda yoʻq harflardan.
                assertEquals(p.target.length, tiles.size)
                tiles.sorted()
            })
            assertTrue(p.check(w.en.uppercase()))
        }
        assertFalse(BuildPuzzle.suitable(Word("thank you", "rahmat", "-", "-")))
    }

    @Test
    fun trueFalseRounds() {
        val rounds = TrueFalseGen.rounds(grammarLessons, Random(4))
        assertTrue(rounds.size >= 150)
        val ids = grammarLessons.map { it.id }.toSet()
        assertTrue(TrueFalseGen.safeLessons.all { it in ids })
        val (t, f) = rounds.partition { it.isCorrect }
        assertEquals(t.size, f.size)
        assertTrue(rounds.none { "___" in it.sentence })
        assertTrue(f.all { it.sentence != it.correctSentence })
        assertTrue(t.all { it.sentence == it.correctSentence })
    }

    @Test
    fun lockGameThreshold() {
        // 9 ta ketma-ket toʻgʻri javob (162 ball) endi yetmaydi, 15 tasi (340 ball) — yetarli.
        val few = ScoreKeeper()
        repeat(9) { few.hit() }
        assertTrue(!LockGame.passed(few.score, few.accuracy))
        val k = ScoreKeeper()
        repeat(15) { k.hit() }
        assertTrue(k.score >= LockGame.TARGET)
        assertTrue(LockGame.passed(k.score, k.accuracy))
        // Koʻp tasodifiy bosish: ball yetarli, lekin aniqlik past.
        val spam = ScoreKeeper()
        repeat(30) { spam.hit(); spam.miss() }
        assertTrue(spam.score >= LockGame.TARGET)
        assertTrue(!LockGame.passed(spam.score, 0.5f))
        assertTrue(LockGame.verdict(100, 0.9f).contains("200"))
        assertTrue(LockGame.verdict(400, 0.4f).contains("80%"))
        assertTrue(!LockGame.passed(LockGame.TARGET - 1, 1f))
    }

    @Test
    fun lockGameStreakLimit() {
        var streak = 0
        val limit = LockGame.DEFAULT_STREAK_LIMIT
        assertTrue(LockGame.allowed(streak, limit))
        streak = LockGame.nextStreak(streak, byGame = true)
        assertTrue(LockGame.allowed(streak, limit))
        streak = LockGame.nextStreak(streak, byGame = true)
        assertTrue(!LockGame.allowed(streak, limit)) // 3-qulf — dars majburiy
        streak = LockGame.nextStreak(streak, byGame = false)
        assertTrue(streak == 0 && LockGame.allowed(streak, limit))
        assertTrue(LockGame.allowed(10, 0)) // cheklanmagan
        assertTrue(!LockGame.allowed(1, 1))
    }
}
