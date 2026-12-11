package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.DiagnosticBank
import uz.tilqulf.app.core.DiagnosticResult
import uz.tilqulf.app.core.WeeklyReport
import java.time.LocalDate
import kotlin.random.Random

/** Diagnostika natijalari tarixi va haftalik hisobot manbai. */
class DiagnosticRepository(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("diagnostic", Context.MODE_PRIVATE)

    fun bank(random: Random = Random.Default) =
        DiagnosticBank(WordRepository(app).words, GrammarRepository(app).units, random)

    /** Eng yangisi oxirida, koʻpi bilan 10 ta. */
    fun history(): List<DiagnosticResult> =
        (sp.getString("history", "") ?: "").split('|').mapNotNull { DiagnosticResult.decode(it) }

    val last: DiagnosticResult? get() = history().lastOrNull()

    fun save(r: DiagnosticResult) {
        val h = (history() + r).takeLast(10)
        sp.edit().putString("history", h.joinToString("|") { it.encode() }).apply()
    }

    fun weekly(): WeeklyReport = WeeklyReport.build(GameStore(app).dailyXp(), LocalDate.now().toEpochDay())
}
