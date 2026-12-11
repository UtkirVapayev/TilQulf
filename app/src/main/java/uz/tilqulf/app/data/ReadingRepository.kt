package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.Passage
import uz.tilqulf.app.core.ReadingParser
import uz.tilqulf.app.core.ReadingPlanner
import uz.tilqulf.app.core.ReadingRecord

/** Reading matnlari (assets/reading.txt) va natijalar tarixi. */
class ReadingRepository(context: Context) {
    private val app = context.applicationContext
    private val store = ResultStore(app, "reading")

    val passages: List<Passage> by lazy {
        ReadingParser.parse(app.assets.open("reading.txt").bufferedReader().use { it.readText() })
    }

    fun history(): Map<String, ReadingRecord> = store.history()
    fun record(passageId: String, correct: Int, total: Int) = store.record(passageId, correct, total)
    fun next(): Passage? = ReadingPlanner.next(passages, history())
}
