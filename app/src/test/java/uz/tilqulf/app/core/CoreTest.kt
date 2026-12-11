package uz.tilqulf.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.random.Random

class CoreTest {
    private val words = (1..30).map { Word("word$it", "soz$it", "This is sentence number $it.", "Bu $it-gap.") }

    @Test fun parserSkipsCommentsAndBadLines() {
        val w = WordParser.parse("# izoh\nhello|salom|Hello!|Salom!\nbad|line\n\nHELLO|x|y|z")
        assertEquals(1, w.size)
        assertEquals("salom", w[0].uz)
    }

    @Test fun cardStateRoundTrip() {
        val s = CardState(3, 15, 2.36, 123456789L, 1)
        assertEquals(s, CardState.decode(s.encode()))
        assertEquals(null, CardState.decode("garbage"))
    }

    @Test fun sm2Intervals() {
        var s = CardState()
        s = Sm2.review(s, 5, 0); assertEquals(1, s.intervalDays)
        s = Sm2.review(s, 5, 0); assertEquals(6, s.intervalDays)
        s = Sm2.review(s, 5, 0); assertTrue(s.intervalDays >= 15)
        val failed = Sm2.review(s, 1, 0)
        assertEquals(0, failed.reps); assertEquals(1, failed.intervalDays); assertEquals(1, failed.lapses)
        assertTrue(failed.ease >= 1.3)
    }

    @Test fun textMatching() {
        assertTrue(TextMatch.isTypedAnswerCorrect(" Thank YOU ", "thank you"))
        assertTrue(TextMatch.isTypedAnswerCorrect("beautifull", "beautiful"))
        assertFalse(TextMatch.isTypedAnswerCorrect("cat", "car"))
        assertTrue(TextMatch.isTypedAnswerCorrect("im sorry", "I'm sorry"))
        assertTrue(TextMatch.isTypedAnswerCorrect("can i", "Can I...?"))
        assertTrue(TextMatch.isSpokenMatch(listOf("foo", "i like green tea"), "I like green tea."))
        assertFalse(TextMatch.isSpokenMatch(listOf("hello world"), "I like green tea."))
    }

    @Test fun nextOccurrence() {
        val now = LocalDateTime.of(2026, 1, 1, 10, 0)
        assertEquals(LocalDateTime.of(2026, 1, 1, 11, 0), TimeUtil.nextOccurrence(LocalTime.of(11, 0), now))
        assertEquals(LocalDateTime.of(2026, 1, 2, 10, 0), TimeUtil.nextOccurrence(LocalTime.of(10, 0), now))
        assertNotNull(TimeUtil.parseHhMm("07:30")); assertEquals(null, TimeUtil.parseHhMm("25:00"))
    }

    @Test fun plannerPrefersDueThenNew() {
        val states = mapOf(words[0].id to CardState(1, 1, 2.5, 50, 0), words[1].id to CardState(1, 1, 2.5, 500, 0))
        val plan = LessonPlanner.plan(words, states, now = 100, newCount = 5, maxReviews = 10)
        assertEquals(listOf(words[0]), plan.reviewWords)
        assertEquals(words.subList(2, 7), plan.newWords)
    }

    @Test fun parserReadsLevelAndTopic() {
        val w = WordParser.parse("a|b|c|d|B1|travel\nx|y|z|w")
        assertEquals("B1", w[0].level); assertEquals("travel", w[0].topic)
        assertEquals("A1", w[1].level); assertEquals(Topics.CORE, w[1].topic)
    }

    @Test fun plannerFiltersTopicsAndSortsByLevel() {
        val list = listOf(
            Word("hard", "q", "e", "u", "B1", "travel"),
            Word("food1", "q", "e", "u", "A1", "food"),
            Word("easy", "q", "e", "u", "A1", "travel"),
            Word("mid", "q", "e", "u", "A2", "travel"),
        )
        val plan = LessonPlanner.plan(list, emptyMap(), 0, newCount = 10, maxReviews = 5, topics = setOf("travel"))
        assertEquals(listOf("easy", "mid", "hard"), plan.newWords.map { it.en })
    }

    @Test fun gapFill() {
        val w = Word("consist of", "iborat", "The course will consist of ten lessons.", "u")
        assertTrue(Gap.canGap(w))
        assertEquals("The course will _____ ten lessons.", Gap.blank(w))
        assertFalse(Gap.canGap(Word("export", "e", "Uzbekistan exports cotton.", "u")))
    }

    @Test fun gapFillAppearsForNewWordsWhenPossible() {
        val list = (1..6).map { Word("w$it", "u$it", "I like w$it a lot.", "x") }
        val s = LessonSession(LessonPlan(list.take(2), emptyList()), list, speakingEnabled = false, random = Random(1))
        val types = mutableListOf<ExerciseType>()
        while (!s.isFinished) { types += s.current!!.type; s.submit(true) }
        assertEquals(2, types.count { it == ExerciseType.GAP_FILL })
        assertEquals(12, types.size) // 2 soʻz × 6 bosqich (gapirishsiz)
    }

    @Test fun plannerFallbackWhenNothingDue() {
        val states = words.associate { it.id to CardState(3, 20, 2.5, Long.MAX_VALUE, 0) }
        val plan = LessonPlanner.plan(words, states, now = 100, newCount = 5, maxReviews = 10, random = Random(1))
        assertTrue(plan.newWords.isEmpty()); assertEquals(5, plan.reviewWords.size)
    }

    private fun solveAll(session: LessonSession, wrongFirst: Boolean): Int {
        var steps = 0
        val failedOnce = mutableSetOf<Pair<String, ExerciseType>>()
        while (!session.isFinished && steps < 1000) {
            val ex = session.current!!
            if (ex.type == ExerciseType.CHOOSE_TRANSLATION || ex.type == ExerciseType.LISTEN_CHOOSE) {
                assertEquals(4, ex.options.size); assertTrue(ex.correctOption in ex.options)
            }
            if (ex.type == ExerciseType.BUILD_SENTENCE) {
                assertEquals(ex.sentenceTokens.sorted(), ex.tokens.sorted())
            }
            val key = ex.word.id to ex.type
            val correct = !(wrongFirst && ex.type != ExerciseType.INTRO && failedOnce.add(key))
            session.submit(correct)
            steps++
        }
        assertTrue(session.isFinished)
        return steps
    }

    @Test fun sessionAllCorrect() {
        val plan = LessonPlan(words.take(5), words.subList(5, 9))
        val s = LessonSession(plan, words, speakingEnabled = true, random = Random(42))
        // 5 yangi soʻz × 6 bosqich + 4 takrorlash
        assertEquals(34, s.remaining)
        assertEquals(ExerciseType.INTRO, s.current!!.type)
        assertEquals(34, solveAll(s, wrongFirst = false))
        assertEquals(1f, s.accuracy)
        assertTrue(s.results().all { it.second == 5 })
    }

    @Test fun wrongAnswersAreRequeued() {
        val plan = LessonPlan(words.take(3), words.subList(3, 5))
        val s = LessonSession(plan, words, speakingEnabled = false, random = Random(7))
        val initial = s.remaining
        val steps = solveAll(s, wrongFirst = true)
        assertTrue(steps > initial)
        assertTrue(s.accuracy < 1f)
        assertTrue(s.results().all { it.second < 5 })
        assertEquals(1f, s.progress)
    }

    @Test fun speakFailureDoesNotLoopForever() {
        val plan = LessonPlan(emptyList(), words.take(10))
        val s = LessonSession(plan, words, speakingEnabled = true, random = Random(3))
        var steps = 0
        while (!s.isFinished && steps < 500) {
            val ex = s.current!!
            s.submit(ex.type != ExerciseType.SPEAK) // gapirish har doim muvaffaqiyatsiz
            steps++
        }
        assertTrue(s.isFinished)
    }
}
