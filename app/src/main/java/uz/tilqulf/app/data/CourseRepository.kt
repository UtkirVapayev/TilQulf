package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.Course
import uz.tilqulf.app.core.CourseLesson
import uz.tilqulf.app.core.CourseProgress
import uz.tilqulf.app.core.CourseUnit

/** Kurs xaritasi va progress (dars → yulduzlar; 0 = test orqali oʻtkazilgan). */
class CourseRepository(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("course", Context.MODE_PRIVATE)
    private val words = WordRepository(app)

    val units: List<CourseUnit> by lazy { Course.build(words.words) }
    val lessons: List<CourseLesson> by lazy { Course.lessons(units) }

    /** Boshlash nuqtasi tanlanganmi (noldan yoki test orqali). */
    var placed: Boolean
        get() = sp.getBoolean("placed", false)
        set(v) { sp.edit().putBoolean("placed", v).apply() }

    private fun stars(): Map<String, Int> =
        sp.all.filterKeys { it.startsWith("s:") }.mapNotNull { (k, v) -> (v as? Int)?.let { k.removePrefix("s:") to it } }.toMap()

    fun progress(): CourseProgress = CourseProgress(lessons, stars(), words.states().keys)

    fun lesson(id: String): CourseLesson? = lessons.firstOrNull { it.id == id }

    /** Dars natijasini saqlaydi (eng yaxshi yulduz qoladi). */
    fun complete(lessonId: String, stars: Int) {
        val old = sp.getInt("s:$lessonId", -1)
        if (stars > old) sp.edit().putInt("s:$lessonId", stars).apply()
    }

    /** Darajadagi hali bajarilmagan darslarni “oʻtkazilgan” deb belgilaydi. */
    fun skipLevel(level: String) {
        val e = sp.edit()
        for (l in units.filter { it.level == level }.flatMap { it.lessons }) {
            if (!sp.contains("s:${l.id}")) e.putInt("s:${l.id}", 0)
        }
        e.apply()
    }

    /** Darajani aniqlash natijasi: [startLevel] dan oldingi barcha darajalar oʻtkaziladi. */
    fun placeAt(startLevel: String) {
        val codes = Course.levels.map { it.code }
        val idx = codes.indexOf(startLevel)
        for (c in codes.take(maxOf(idx, 0))) skipLevel(c)
        placed = true
    }
}
