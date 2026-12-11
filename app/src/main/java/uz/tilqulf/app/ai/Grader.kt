package uz.tilqulf.app.ai

import uz.tilqulf.app.core.SpeakingSet
import uz.tilqulf.app.core.SpokenAnswer
import uz.tilqulf.app.core.WritingTask

/** AI baholovchi: Claude yoki Gemini. */
interface Grader {
    fun gradeWriting(task: WritingTask, essay: String, minutesUsed: Int): WritingFeedback
    fun gradeSpeaking(set: SpeakingSet, answers: List<SpokenAnswer>): SpeakingFeedback
    fun close()
}

enum class AiProvider(val id: String, val title: String) {
    GEMINI("gemini", "Gemini (Google AI Studio)"),
    CLAUDE("claude", "Claude (Anthropic)"),
    ;

    companion object {
        fun byId(id: String?): AiProvider = entries.firstOrNull { it.id == id } ?: GEMINI
    }
}
