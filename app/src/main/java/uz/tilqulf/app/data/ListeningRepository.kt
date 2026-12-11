package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.ListeningParser
import uz.tilqulf.app.core.ListeningPlanner
import uz.tilqulf.app.core.ListeningSection
import uz.tilqulf.app.core.ReadingRecord

/** Listening boʻlimlari (assets/listening.txt) va natijalar tarixi. */
class ListeningRepository(context: Context) {
    private val app = context.applicationContext
    private val store = ResultStore(app, "listening")

    val sections: List<ListeningSection> by lazy {
        ListeningParser.parse(app.assets.open("listening.txt").bufferedReader().use { it.readText() })
    }

    fun history(): Map<String, ReadingRecord> = store.history()
    fun record(id: String, correct: Int, total: Int) = store.record(id, correct, total)
    fun next(): ListeningSection? = ListeningPlanner.next(sections, history())
}
