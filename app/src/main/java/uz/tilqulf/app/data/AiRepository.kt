package uz.tilqulf.app.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import uz.tilqulf.app.ai.AttemptJson
import uz.tilqulf.app.ai.SpeakingAttempt
import uz.tilqulf.app.ai.WritingAttempt
import uz.tilqulf.app.core.Exam
import uz.tilqulf.app.core.SpeakingSet
import uz.tilqulf.app.core.WritingTask

/** AI baholash soʻrovlari ekran yopilsa ham tugaydi va natija tarixga yoziladi. */
object AiJobs {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}

/** Writing topshiriqlari, Speaking toʻplamlari, qoralamalar va urinishlar tarixi. */
class AiRepository(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("ai", Context.MODE_PRIVATE)

    val writingTasks: List<WritingTask> by lazy {
        Exam.parseWriting(app.assets.open("writing.txt").bufferedReader().use { it.readText() })
    }
    val speakingSets: List<SpeakingSet> by lazy {
        Exam.parseSpeaking(app.assets.open("speaking.txt").bufferedReader().use { it.readText() })
    }

    fun writingHistory(): List<WritingAttempt> = AttemptJson.writingList(sp.getString("writing", null))
    fun speakingHistory(): List<SpeakingAttempt> = AttemptJson.speakingList(sp.getString("speaking", null))

    @Synchronized
    fun saveWriting(a: WritingAttempt) {
        sp.edit().putString("writing", AttemptJson.addWriting(sp.getString("writing", null), a)).apply()
    }

    @Synchronized
    fun saveSpeaking(a: SpeakingAttempt) {
        sp.edit().putString("speaking", AttemptJson.addSpeaking(sp.getString("speaking", null), a)).apply()
    }

    fun draft(taskId: String): String = sp.getString("draft_$taskId", "") ?: ""
    fun saveDraft(taskId: String, text: String) {
        sp.edit().putString("draft_$taskId", text).apply()
    }
}
