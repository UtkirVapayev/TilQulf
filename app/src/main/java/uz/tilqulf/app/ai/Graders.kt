package uz.tilqulf.app.ai

import uz.tilqulf.app.data.AppSettings

/** Tanlangan provayder boʻyicha baholovchini yaratadi (kalit kiritilmagan boʻlsa — null). */
object Graders {
    fun ready(s: AppSettings): Boolean = when (s.aiProvider) {
        AiProvider.GEMINI -> s.geminiKey.isNotBlank()
        AiProvider.CLAUDE -> s.apiKey.isNotBlank()
    }

    fun create(s: AppSettings): Grader? = when (s.aiProvider) {
        AiProvider.GEMINI -> s.geminiKey.takeIf { it.isNotBlank() }?.let { GeminiGrader(it, s.geminiModel) }
        AiProvider.CLAUDE -> s.apiKey.takeIf { it.isNotBlank() }?.let { ClaudeGrader(it) }
    }

    /** Ekranlarda koʻrsatiladigan qisqa nom. */
    fun name(s: AppSettings): String = when (s.aiProvider) {
        AiProvider.GEMINI -> "Gemini"
        AiProvider.CLAUDE -> "Claude"
    }

    fun costNote(s: AppSettings): String = when (s.aiProvider) {
        AiProvider.GEMINI -> "Gemini bepul tarifida tekin (kunlik limit bor)."
        AiProvider.CLAUDE -> "Bitta baholash taxminan $0.10–0.25 turadi."
    }

    const val NO_KEY = "Avval “Jadval” boʻlimidagi “AI baholash” kartasida provayderni tanlab, API kalitini kiriting."
}
