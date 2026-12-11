package uz.tilqulf.app.ai

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.KotlinModule
import uz.tilqulf.app.core.SpokenAnswer

data class WritingAttempt(val taskId: String, val at: Long, val text: String, val minutes: Int, val feedback: WritingFeedback)

data class SpeakingAttempt(val setId: String, val at: Long, val answers: List<SpokenAnswer>, val feedback: SpeakingFeedback)

/** Urinishlar tarixini JSON koʻrinishida saqlash (eng yangilari boshida, koʻpi bilan [MAX] ta). */
object AttemptJson {
    const val MAX = 30
    private val mapper: ObjectMapper = ObjectMapper()
        .registerModule(KotlinModule.Builder().build())
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)

    fun writingList(json: String?): List<WritingAttempt> = decode(json, Array<WritingAttempt>::class.java)
    fun speakingList(json: String?): List<SpeakingAttempt> = decode(json, Array<SpeakingAttempt>::class.java)

    fun addWriting(json: String?, a: WritingAttempt): String = mapper.writeValueAsString((listOf(a) + writingList(json)).take(MAX))
    fun addSpeaking(json: String?, a: SpeakingAttempt): String = mapper.writeValueAsString((listOf(a) + speakingList(json)).take(MAX))

    private fun <T> decode(json: String?, type: Class<Array<T>>): List<T> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            mapper.readValue(json, type).toList()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
