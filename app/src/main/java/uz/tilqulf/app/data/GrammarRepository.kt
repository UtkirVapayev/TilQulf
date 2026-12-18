package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.CardState
import uz.tilqulf.app.core.GrammarReview
import uz.tilqulf.app.core.StarterLesson
import uz.tilqulf.app.core.StarterType
import uz.tilqulf.app.core.StarterUnit

/** Grammatika mavzulari va ularni FSRS boʻyicha takrorlash (mavzu = bitta karta). */
class GrammarRepository(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("grammar", Context.MODE_PRIVATE)

    /** Barcha grammatika boʻlimlari: “0 · Boshlangʻich” dagilari + A1→C2. */
    val units: List<StarterUnit> by lazy {
        CourseRepository.starter(app).mapNotNull { u ->
            u.copy(lessons = u.lessons.filter { it.type == StarterType.GRAMMAR }).takeIf { it.lessons.isNotEmpty() }
        } + CourseRepository.grammar(app)
    }

    val lessons: List<StarterLesson> by lazy { units.flatMap { it.lessons } }

    fun lesson(id: String): StarterLesson? = lessons.firstOrNull { it.id == id }

    fun states(): Map<String, CardState> =
        sp.all.mapNotNull { (k, v) -> CardState.decode(v as? String)?.let { k to it } }.toMap()

    fun record(lessonId: String, accuracy: Float, now: Long = System.currentTimeMillis()) {
        val st = GrammarReview.update(states()[lessonId], accuracy, now)
        sp.edit().putString(lessonId, st.encode()).apply()
    }

    /** Qulf uchun: muddati kelgan takrorlash, boʻlmasa hali oʻtilmagan birinchi mavzu (kurs tartibida). */
    fun nextForLock(now: Long = System.currentTimeMillis()): StarterLesson? {
        val st = states()
        return due(now).firstOrNull() ?: lessons.firstOrNull { it.id !in st } ?: lessons.minByOrNull { st[it.id]?.dueAt ?: 0L }
    }

    fun due(now: Long = System.currentTimeMillis()): List<StarterLesson> =
        GrammarReview.due(lessons, states(), now)
}
