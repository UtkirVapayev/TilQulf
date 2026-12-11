package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.ReadingRecord

/** Mashq natijalari: id → eng yaxshi natija (oxirgi urinish vaqti bilan). */
class ResultStore(context: Context, name: String) {
    private val sp = context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun history(): Map<String, ReadingRecord> = sp.all.mapNotNull { (k, v) ->
        ReadingRecord.decode(v as? String)?.let { k to it }
    }.toMap()

    fun record(id: String, correct: Int, total: Int, now: Long = System.currentTimeMillis()) {
        val old = ReadingRecord.decode(sp.getString(id, null))
        val best = if (old != null && old.correct >= correct) old.copy(at = now) else ReadingRecord(correct, total, now)
        sp.edit().putString(id, best.encode()).apply()
    }
}
