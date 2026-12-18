package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.MinimalSet
import uz.tilqulf.app.core.PronBook
import uz.tilqulf.app.core.PronParser

/** Talaffuz materiallari va minimal juftlar boʻyicha eng yaxshi natijalar (%). */
class PronRepository(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("pron", Context.MODE_PRIVATE)

    val book: PronBook by lazy {
        cached ?: PronParser.parse(app.assets.open("pronunciation.txt").bufferedReader().use { it.readText() })
            .also { cached = it }
    }

    fun set(id: String): MinimalSet? = book.sets.firstOrNull { it.id == id }

    fun best(id: String): Int? = if (sp.contains("best:$id")) sp.getInt("best:$id", 0) else null

    /** Qulf uchun navbatdagi juftlar toʻplami: avval bajarilmaganlar, keyin eng past natijali. */
    fun next(): MinimalSet? = book.sets.firstOrNull { best(it.id) == null } ?: book.sets.minByOrNull { best(it.id) ?: 0 }

    fun record(id: String, percent: Int) {
        if (percent > (best(id) ?: -1)) sp.edit().putInt("best:$id", percent).apply()
    }

    /** Talaffuz ballari: oʻrtacha (oxirgi 50 ta urinish boʻyicha). */
    fun addScore(percent: Int) {
        val list = (scores() + percent).takeLast(50)
        sp.edit().putString("scores", list.joinToString(",")).apply()
    }

    fun scores(): List<Int> = (sp.getString("scores", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }

    val averageScore: Int? get() = scores().takeIf { it.isNotEmpty() }?.average()?.toInt()

    companion object {
        @Volatile private var cached: PronBook? = null
    }
}
