package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.CardState
import uz.tilqulf.app.core.LessonPlan
import uz.tilqulf.app.core.LessonPlanner
import uz.tilqulf.app.core.Fsrs
import uz.tilqulf.app.core.Topics
import uz.tilqulf.app.core.Word
import uz.tilqulf.app.core.WordParser

class WordRepository(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("progress", Context.MODE_PRIVATE)

    val words: List<Word> by lazy {
        WordParser.parse(app.assets.open("words.tsv").bufferedReader().use { it.readText() })
    }

    fun states(): Map<String, CardState> = sp.all.mapNotNull { (k, v) ->
        CardState.decode(v as? String)?.let { k to it }
    }.toMap()

    fun plan(
        newCount: Int,
        topics: Set<String>? = null,
        maxReviews: Int = 15,
        now: Long = System.currentTimeMillis(),
    ): LessonPlan = LessonPlanner.plan(words, states(), now, newCount, maxReviews, topics = topics)

    data class TopicProgress(val key: String, val label: String, val learned: Int, val total: Int)

    fun topicProgress(): List<TopicProgress> {
        val st = states()
        val byTopic = words.groupBy { it.topic }
        return Topics.all.mapNotNull { (key, label) ->
            val list = byTopic[key] ?: return@mapNotNull null
            TopicProgress(key, label, list.count { it.id in st }, list.size)
        }
    }

    fun saveResults(results: List<Pair<Word, Int>>, now: Long = System.currentTimeMillis()) {
        val current = states()
        val e = sp.edit()
        for ((w, q) in results) {
            e.putString(w.id, Fsrs.review(current[w.id] ?: CardState(), q, now).encode())
        }
        e.apply()
    }

    data class Summary(val total: Int, val learned: Int, val mastered: Int, val due: Int)

    fun summary(now: Long = System.currentTimeMillis()): Summary {
        val st = states()
        return Summary(
            total = words.size,
            learned = st.size,
            mastered = st.values.count { it.intervalDays >= 21 },
            due = st.values.count { it.dueAt <= now },
        )
    }
}
