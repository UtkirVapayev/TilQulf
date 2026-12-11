package uz.tilqulf.app.ai

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import kotlin.math.roundToInt

/**
 * Gemini API (Google AI Studio) bilan ishlash: soʻrov tanasini tuzish va javobni tahlil qilish.
 * Tarmoqsiz, sof funksiyalar — unit testlar bilan tekshiriladi.
 */
object GeminiProtocol {
    const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    const val DEFAULT_MODEL = "gemini-flash-latest"

    private val mapper = ObjectMapper()

    /** JSON javob shakli — model aynan shu maydonlar bilan javob qaytarishi uchun promptga qoʻshiladi. */
    val WRITING_SHAPE = """
{
  "criteria": [{"name": "criterion name exactly as given", "band": 6.5, "comment": "2-4 sentences in Uzbek (Latin)"}],
  "overallBand": 6.5,
  "summary": "2-3 sentences in Uzbek",
  "strengths": ["2-4 items in Uzbek"],
  "improvements": ["3-6 prioritised actions in Uzbek"],
  "corrections": [{"original": "exact fragment from the text", "corrected": "corrected English", "explanation": "short reason in Uzbek"}],
  "vocabularyUpgrades": [{"original": "plain phrase from the text", "corrected": "band 8-9 alternative", "explanation": "in Uzbek"}],
  "improvedVersion": "the whole response rewritten at band 9, keeping the candidate's ideas"
}
""".trim()

    val SPEAKING_SHAPE = """
{
  "criteria": [{"name": "Fluency and Coherence | Lexical Resource | Grammatical Range and Accuracy", "band": 6.0, "comment": "2-4 sentences in Uzbek (Latin)"}],
  "overallBand": 6.0,
  "summary": "2-3 sentences in Uzbek",
  "strengths": ["items in Uzbek"],
  "improvements": ["3-6 prioritised actions in Uzbek"],
  "corrections": [{"original": "exact words from the transcript", "corrected": "corrected English", "explanation": "short reason in Uzbek"}],
  "betterAnswers": [{"question": "examiner question", "improvedAnswer": "band 8-9 version of the candidate's answer"}]
}
""".trim()

    /** generateContent soʻrovi: tizim koʻrsatmasi + foydalanuvchi matni, javob — faqat JSON. */
    fun requestBody(system: String, user: String, shape: String): String {
        val root = mapper.createObjectNode()
        root.putObject("systemInstruction").putArray("parts").addObject()
            .put("text", "$system\n\nReturn ONLY a JSON object with exactly this structure (no markdown, no extra text):\n$shape")
        val content = root.putArray("contents").addObject()
        content.put("role", "user")
        content.putArray("parts").addObject().put("text", user)
        val cfg: ObjectNode = root.putObject("generationConfig")
        cfg.put("responseMimeType", "application/json")
        cfg.put("temperature", 0.3)
        cfg.put("maxOutputTokens", 16000)
        return mapper.writeValueAsString(root)
    }

    /** Javobdagi matn (barcha qismlar birlashtiriladi) yoki tushunarli xato. */
    fun extractText(responseJson: String): String {
        val root = try {
            mapper.readTree(responseJson)
        } catch (e: Exception) {
            throw GradingException("Server javobini oʻqib boʻlmadi. Qayta urinib koʻring.", e)
        }
        root.path("error").takeIf { !it.isMissingNode }?.let { throw errorFor(it.path("code").asInt(), it.path("status").asText(), it.path("message").asText()) }
        val block = root.path("promptFeedback").path("blockReason").asText("")
        if (block.isNotEmpty()) throw GradingException("Matn xavfsizlik filtri tomonidan rad etildi ($block). Matnni tekshirib, qayta urinib koʻring.")
        val cand = root.path("candidates").path(0)
        val reason = cand.path("finishReason").asText("")
        val text = cand.path("content").path("parts").joinToString("") { it.path("text").asText("") }
        if (text.isBlank()) {
            throw GradingException(
                when (reason) {
                    "SAFETY", "PROHIBITED_CONTENT", "BLOCKLIST" -> "Javob xavfsizlik filtri tomonidan toʻxtatildi. Qayta urinib koʻring."
                    "MAX_TOKENS" -> "Javob juda uzun boʻlib, kesilib qoldi. Qayta urinib koʻring."
                    else -> "Natija olinmadi. Qayta urinib koʻring."
                },
            )
        }
        if (reason == "MAX_TOKENS") throw GradingException("Javob juda uzun boʻlib, kesilib qoldi. Qayta urinib koʻring.")
        return text
    }

    /** HTTP xato kodi → oʻzbekcha xabar. */
    fun errorFor(code: Int, status: String, message: String): GradingException = GradingException(
        when {
            code == 429 || status == "RESOURCE_EXHAUSTED" ->
                "Gemini bepul limiti tugadi (daqiqalik yoki kunlik). Birozdan keyin, kunlik limit boʻlsa — ertaga qayta urinib koʻring."
            code == 400 && message.contains("API key", ignoreCase = true) ->
                "Gemini API kaliti notoʻgʻri. Jadval boʻlimida kalitni tekshiring."
            code == 400 && message.contains("location", ignoreCase = true) ->
                "Gemini API sizning mintaqangizda ishlamaydi."
            code == 401 || code == 403 ->
                "Gemini kaliti notoʻgʻri yoki unga ruxsat yoʻq. Jadval boʻlimida “Tekshirish” tugmasini bosing."
            code == 404 ->
                "Tanlangan Gemini modeli topilmadi. Jadval boʻlimida “Tekshirish” tugmasini bosing — mos model avtomatik tanlanadi."
            code == 503 || code == 500 ->
                "Gemini serveri hozir band. Birozdan keyin qayta urinib koʻring."
            else -> "Gemini xatosi ($code). ${message.take(160)}"
        },
    )

    private fun stripFences(text: String): String {
        val t = text.trim()
        if (!t.startsWith("```")) return t
        return t.substringAfter('\n').substringBeforeLast("```").trim()
    }

    private fun parse(text: String): JsonNode = try {
        mapper.readTree(stripFences(text))
    } catch (e: Exception) {
        throw GradingException("Natija notoʻgʻri formatda keldi. Qayta urinib koʻring.", e)
    }

    private fun JsonNode.str(field: String) = path(field).asText("")
    private fun JsonNode.strings(field: String) = path(field).mapNotNull { it.asText("").takeIf(String::isNotBlank) }

    /** 0–9 oraligʻida 0.5 qadam bilan. */
    fun roundBand(x: Double): Double = ((x.coerceIn(0.0, 9.0) * 2).roundToInt()) / 2.0

    private fun criteria(n: JsonNode) = n.path("criteria").map {
        CriterionScore(it.str("name"), roundBand(it.path("band").asDouble(0.0)), it.str("comment"))
    }

    private fun corrections(n: JsonNode, field: String) = n.path(field).map {
        Correction(it.str("original"), it.str("corrected"), it.str("explanation"))
    }.filter { it.original.isNotBlank() || it.corrected.isNotBlank() }

    /** overallBand yoʻq boʻlsa — mezonlar oʻrtachasi (0.5 ga yaxlitlangan). */
    private fun overall(n: JsonNode, crit: List<CriterionScore>): Double {
        val o = n.path("overallBand")
        return if (o.isNumber || (o.isTextual && o.asText().toDoubleOrNull() != null)) roundBand(o.asDouble())
        else roundBand(crit.map { it.band }.average().takeIf { !it.isNaN() } ?: 0.0)
    }

    fun parseWriting(text: String, expectedCriteria: Int): WritingFeedback {
        val n = parse(text)
        val crit = criteria(n)
        if (crit.size < expectedCriteria) throw GradingException("Natija toʻliq kelmadi (mezonlar yetishmaydi). Qayta urinib koʻring.")
        return WritingFeedback(
            criteria = crit,
            overallBand = overall(n, crit),
            summary = n.str("summary"),
            strengths = n.strings("strengths"),
            improvements = n.strings("improvements"),
            corrections = corrections(n, "corrections"),
            vocabularyUpgrades = corrections(n, "vocabularyUpgrades"),
            improvedVersion = n.str("improvedVersion"),
        )
    }

    fun parseSpeaking(text: String): SpeakingFeedback {
        val n = parse(text)
        val crit = criteria(n)
        if (crit.size < 3) throw GradingException("Natija toʻliq kelmadi (mezonlar yetishmaydi). Qayta urinib koʻring.")
        return SpeakingFeedback(
            criteria = crit,
            overallBand = overall(n, crit),
            summary = n.str("summary"),
            strengths = n.strings("strengths"),
            improvements = n.strings("improvements"),
            corrections = corrections(n, "corrections"),
            betterAnswers = n.path("betterAnswers").map { BetterAnswer(it.str("question"), it.str("improvedAnswer")) }
                .filter { it.improvedAnswer.isNotBlank() },
        )
    }

    /**
     * models roʻyxatidan (GET /models) matn yarata oladigan modellarni ajratadi va eng mosini tanlaydi:
     * afzal model boʻlsa — u, aks holda “flash” (lite emas), keyin istalgan “flash”, keyin birinchisi.
     */
    fun pickModel(modelsJson: String, preferred: String): String? {
        val root = mapper.readTree(modelsJson)
        root.path("error").takeIf { !it.isMissingNode }?.let { throw errorFor(it.path("code").asInt(), it.path("status").asText(), it.path("message").asText()) }
        val names = root.path("models")
            .filter { m -> m.path("supportedGenerationMethods").any { it.asText() == "generateContent" } }
            .map { it.path("name").asText().removePrefix("models/") }
            .filter { n -> listOf("image", "tts", "audio", "live", "embedding", "vision").none { it in n } }
        if (names.isEmpty()) return null
        return names.firstOrNull { it == preferred }
            ?: names.firstOrNull { it == DEFAULT_MODEL }
            ?: names.filter { "flash" in it && "lite" !in it && "preview" !in it && "exp" !in it }.maxOrNull()
            ?: names.firstOrNull { "flash" in it }
            ?: names.first()
    }
}
