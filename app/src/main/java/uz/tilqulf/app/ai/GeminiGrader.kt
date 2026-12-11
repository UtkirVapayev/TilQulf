package uz.tilqulf.app.ai

import uz.tilqulf.app.core.SpeakingSet
import uz.tilqulf.app.core.SpokenAnswer
import uz.tilqulf.app.core.WritingTask
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * IELTS Writing va Speaking javoblarini Gemini (Google AI Studio) yordamida baholaydi.
 * Kalit faqat telefonda saqlanadi va faqat generativelanguage.googleapis.com ga yuboriladi.
 */
class GeminiGrader(apiKey: String, private val model: String = GeminiProtocol.DEFAULT_MODEL) : Grader {
    private val key = apiKey.trim()

    override fun gradeWriting(task: WritingTask, essay: String, minutesUsed: Int): WritingFeedback {
        val body = GeminiProtocol.requestBody(Prompts.WRITING_SYSTEM, Prompts.writingUser(task, essay, minutesUsed), GeminiProtocol.WRITING_SHAPE)
        val text = GeminiProtocol.extractText(post("models/$model:generateContent", body))
        return GeminiProtocol.parseWriting(text, task.criteriaNames.size)
    }

    override fun gradeSpeaking(set: SpeakingSet, answers: List<SpokenAnswer>): SpeakingFeedback {
        val body = GeminiProtocol.requestBody(Prompts.SPEAKING_SYSTEM, Prompts.speakingUser(set, answers), GeminiProtocol.SPEAKING_SHAPE)
        val text = GeminiProtocol.extractText(post("models/$model:generateContent", body))
        return GeminiProtocol.parseSpeaking(text)
    }

    /** Kalitni tekshiradi va ishlaydigan modelni qaytaradi (afzal model boʻlmasa — eng mos flash modeli). */
    fun detectModel(preferred: String): String =
        GeminiProtocol.pickModel(request("models?pageSize=200", null), preferred)
            ?: throw GradingException("Bu kalit uchun matn yaratadigan Gemini modeli topilmadi.")

    private fun post(path: String, body: String): String = request(path, body)

    private fun request(path: String, body: String?): String {
        val conn = try {
            (URL("${GeminiProtocol.BASE_URL}/$path").openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 300_000
                setRequestProperty("x-goog-api-key", key)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                if (body != null) {
                    requestMethod = "POST"
                    doOutput = true
                    outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                } else {
                    requestMethod = "GET"
                }
            }
        } catch (e: IOException) {
            throw GradingException("Internetga ulanib boʻlmadi. Aloqani tekshiring.", e)
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299 && !text.contains("\"error\"")) throw GeminiProtocol.errorFor(code, "", text)
            text
        } catch (e: GradingException) {
            throw e
        } catch (e: IOException) {
            throw GradingException("Internetga ulanib boʻlmadi yoki javob kelmadi. Aloqani tekshiring.", e)
        } finally {
            conn.disconnect()
        }
    }

    override fun close() {}
}
