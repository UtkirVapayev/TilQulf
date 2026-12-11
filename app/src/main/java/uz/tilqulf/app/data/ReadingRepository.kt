package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.Passage
import uz.tilqulf.app.core.ReadingParser
import uz.tilqulf.app.core.ReadingPlanner
import uz.tilqulf.app.core.ReadingRecord

/** Reading matnlari (assets/reading.txt) va natijalar tarixi. */
class ReadingRepository(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("reading", Context.MODE_PRIVATE)

    val passages: List<Passage> by lazy {
        ReadingParser.parse(app.assets.open("reading.txt").bufferedReader().use { it.readText() })
    }

    fun history(): Map<String, ReadingRecord> = sp.all.mapNotNull { (k, v) ->
        ReadingRecord.decode(v as? String)?.let { k to it }
    }.toMap()

    /** Eng yaxshi natija saqlanadi; urinish vaqti doim yangilanadi. */
    fun record(passageId: String, correct: Int, total: Int, now: Long = System.currentTimeMillis()) {
        val old = ReadingRecord.decode(sp.getString(passageId, null))
        val best = if (old != null && old.correct >= correct) old.copy(at = now) else ReadingRecord(correct, total, now)
        sp.edit().putString(passageId, best.encode()).apply()
    }

    fun next(): Passage? = ReadingPlanner.next(passages, history())
}
