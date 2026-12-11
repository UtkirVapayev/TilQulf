package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.Course
import uz.tilqulf.app.core.CourseLesson
import uz.tilqulf.app.core.CourseProgress
import uz.tilqulf.app.core.CourseUnit
import uz.tilqulf.app.core.StarterParser
import uz.tilqulf.app.core.StarterUnit

/** Kurs xaritasi va progress (dars → yulduzlar; 0 = test orqali oʻtkazilgan). */
class CourseRepository(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("course", Context.MODE_PRIVATE)
    private val words = WordRepository(app)

    val units: List<CourseUnit> by lazy { Course.build(words.words, starter(app), grammar(app)) }
    val lessons: List<CourseLesson> by lazy { Course.lessons(units) }

    init {
        migratePre()
        migrateInserted()
    }

    /**
     * Kursga yangi darslar qoʻshilganda (masalan, 0.12.0 da grammatika), foydalanuvchi allaqachon oʻtgan
     * joydan oldinga qoʻyilgan yangi darslar “oʻtkazilgan” deb belgilanadi — u orqaga tortilmaydi,
     * lekin xohlasa ularni xaritadan ochib oʻtishi mumkin. Har bir yangi dars bir marta tekshiriladi.
     */
    private fun migrateInserted() {
        val seen = sp.getStringSet("seen_lessons", null)
        val ids = lessons.map { it.id }.toSet()
        if (seen == null) {
            // Birinchi ishga tushirish (yoki 0.12.0 gacha boʻlgan versiyadan yangilanish).
            val fresh = !sp.all.keys.any { it.startsWith("s:") } && words.states().isEmpty()
            if (!fresh) skipBeforeProgress(lessons.filter { it.id.startsWith("G-") })
        } else {
            skipBeforeProgress(lessons.filter { it.id !in seen })
        }
        if (seen == null || !seen.containsAll(ids)) sp.edit().putStringSet("seen_lessons", ids).apply()
    }

    private fun skipBeforeProgress(added: List<CourseLesson>) {
        if (added.isEmpty()) return
        val p = progress()
        val lastDone = lessons.lastOrNull { p.isDone(it) && it !in added }?.index ?: return
        val e = sp.edit()
        for (l in added) if (l.index < lastDone && !sp.contains("s:${l.id}")) e.putInt("s:${l.id}", 0)
        e.apply()
    }

    /**
     * 0.11.0 dan oldin kursni boshlagan foydalanuvchilar uchun: yangi “0 · Boshlangʻich” darajasi
     * ularni orqaga qaytarmasligi uchun bir marta “oʻtkazilgan” deb belgilanadi (xaritadan istalgan payt ochsa boʻladi).
     */
    private fun migratePre() {
        if (sp.getBoolean("pre_migrated", false)) return
        val started = sp.all.keys.any { it.startsWith("s:") && !it.startsWith("s:PRE-") } ||
            words.states().keys.any { id -> words.words.any { it.id == id && it.level != "PRE" } }
        if (started) skipLevel("PRE")
        sp.edit().putBoolean("pre_migrated", true).apply()
    }

    companion object {
        @Volatile private var cachedStarter: List<StarterUnit>? = null
        @Volatile private var cachedGrammar: List<StarterUnit>? = null

        fun grammar(context: Context): List<StarterUnit> = cachedGrammar ?: StarterParser.parse(
            context.applicationContext.assets.open("grammar.txt").bufferedReader().use { it.readText() },
        ).also { cachedGrammar = it }

        fun starter(context: Context): List<StarterUnit> = cachedStarter ?: StarterParser.parse(
            context.applicationContext.assets.open("starter.txt").bufferedReader().use { it.readText() },
        ).also { cachedStarter = it }
    }

    /** Boshlash nuqtasi tanlanganmi (noldan yoki test orqali). */
    var placed: Boolean
        get() = sp.getBoolean("placed", false)
        set(v) { sp.edit().putBoolean("placed", v).apply() }

    private fun stars(): Map<String, Int> =
        sp.all.filterKeys { it.startsWith("s:") }.mapNotNull { (k, v) -> (v as? Int)?.let { k.removePrefix("s:") to it } }.toMap()

    fun progress(): CourseProgress = CourseProgress(lessons, stars(), words.states().keys)

    fun lesson(id: String): CourseLesson? = lessons.firstOrNull { it.id == id }

    /** Joriy daraja: navbatdagi dars qaysi darajada (kurs tugagan boʻlsa — eng yuqorisi). */
    fun currentLevel(): String {
        val next = progress().next ?: return units.lastOrNull()?.level ?: "C1"
        return units.firstOrNull { u -> u.lessons.any { it.id == next.id } }?.level ?: "A1"
    }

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
