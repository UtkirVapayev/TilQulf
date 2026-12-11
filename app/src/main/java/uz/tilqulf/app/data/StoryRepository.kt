package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.Fsrs
import uz.tilqulf.app.core.Story
import uz.tilqulf.app.core.StoryBook
import uz.tilqulf.app.core.StoryDictionary
import uz.tilqulf.app.core.StoryParser
import uz.tilqulf.app.core.Word

/** Darajalangan hikoyalar, ularning natijalari va soʻzni takrorlashga qoʻshish. */
class StoryRepository(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("stories", Context.MODE_PRIVATE)
    private val words = WordRepository(app)

    val book: StoryBook by lazy { cached ?: load().also { cached = it } }
    val dictionary: StoryDictionary by lazy { StoryDictionary(words.words, book.globalGloss) }

    private fun load() = StoryParser.parse(app.assets.open("stories.txt").bufferedReader().use { it.readText() })

    fun story(id: String): Story? = book.stories.firstOrNull { it.id == id }

    /** Eng yaxshi natija (toʻgʻri javoblar soni) yoki null — hali oʻqilmagan. */
    fun best(id: String): Int? = if (sp.contains("best:$id")) sp.getInt("best:$id", 0) else null

    /** Qulf uchun navbatdagi hikoya: avval oʻqilmaganlar (oson darajadan), keyin eng past natijali. */
    fun next(): Story? = book.stories.firstOrNull { best(it.id) == null }
        ?: book.stories.minByOrNull { (best(it.id) ?: 0).toFloat() / it.questions.size.coerceAtLeast(1) }

    fun record(id: String, correct: Int) {
        if (correct > (best(id) ?: -1)) sp.edit().putInt("best:$id", correct).apply()
    }

    fun isInReview(w: Word): Boolean = w.id in words.states()

    /** Soʻzni oraliqli takrorlashga qoʻshadi: tez orada takrorlash darslarida chiqadi. */
    fun addToReview(w: Word) {
        if (!isInReview(w)) words.saveResults(listOf(w to Fsrs.AGAIN))
    }

    companion object {
        @Volatile private var cached: StoryBook? = null
    }
}
