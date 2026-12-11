package uz.tilqulf.app.ai

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class GeminiProtocolTest {
    private val mapper = ObjectMapper()

    private fun response(text: String, finish: String = "STOP"): String {
        val root = mapper.createObjectNode()
        val c = root.putArray("candidates").addObject()
        c.putObject("content").putArray("parts").addObject().put("text", text)
        c.put("finishReason", finish)
        return mapper.writeValueAsString(root)
    }

    private fun expectError(contains: String, block: () -> Unit) {
        try {
            block()
            fail("xato kutilgan edi")
        } catch (e: GradingException) {
            assertTrue(e.message, e.message!!.contains(contains))
        }
    }

    @Test
    fun requestBodyHasSystemUserAndJsonMode() {
        val body = mapper.readTree(GeminiProtocol.requestBody("SYS", "USER <response>x</response>", GeminiProtocol.WRITING_SHAPE))
        assertTrue(body.path("systemInstruction").path("parts").path(0).path("text").asText().startsWith("SYS"))
        assertTrue(body.path("systemInstruction").path("parts").path(0).path("text").asText().contains("\"vocabularyUpgrades\""))
        assertEquals("user", body.path("contents").path(0).path("role").asText())
        assertEquals("USER <response>x</response>", body.path("contents").path(0).path("parts").path(0).path("text").asText())
        assertEquals("application/json", body.path("generationConfig").path("responseMimeType").asText())
    }

    private val writingJson = """
        {"criteria":[{"name":"Task Response","band":6.5,"comment":"Yaxshi."},{"name":"Coherence and Cohesion","band":6.0,"comment":"a"},
        {"name":"Lexical Resource","band":6.24,"comment":"b"},{"name":"Grammatical Range and Accuracy","band":5.5,"comment":"c"}],
        "summary":"Umumiy.","strengths":["Aniq fikr"],"improvements":["Koʻproq misol"],
        "corrections":[{"original":"peoples","corrected":"people","explanation":"koʻplik"}],
        "vocabularyUpgrades":[],"improvedVersion":"Better essay."}
    """.trimIndent()

    @Test
    fun parsesWritingAndComputesMissingOverall() {
        val text = GeminiProtocol.extractText(response(writingJson))
        val fb = GeminiProtocol.parseWriting(text, 4)
        assertEquals(4, fb.criteria.size)
        assertEquals(6.0, fb.criteria[2].band, 0.0) // 6.24 → 6.0
        assertEquals(6.0, fb.overallBand, 0.0) // (6.5+6+6+5.5)/4 = 6.0
        assertEquals("people", fb.corrections.single().corrected)
        assertEquals("Better essay.", fb.improvedVersion)
        // Markdown bloki ichida kelsa ham oʻqiladi.
        assertEquals(4, GeminiProtocol.parseWriting("```json\n$writingJson\n```", 4).criteria.size)
    }

    @Test
    fun parsesSpeaking() {
        val json = """{"criteria":[{"name":"Fluency and Coherence","band":"6.5","comment":"x"},{"name":"Lexical Resource","band":7,"comment":"y"},
            {"name":"Grammatical Range and Accuracy","band":6,"comment":"z"}],"overallBand":6.5,"summary":"s","strengths":[],
            "improvements":["a"],"corrections":[],"betterAnswers":[{"question":"Q?","improvedAnswer":"A."},{"question":"Q2","improvedAnswer":""}]}"""
        val fb = GeminiProtocol.parseSpeaking(json)
        assertEquals(3, fb.criteria.size)
        assertEquals(6.5, fb.criteria[0].band, 0.0)
        assertEquals(6.5, fb.overallBand, 0.0)
        assertEquals(1, fb.betterAnswers.size)
    }

    @Test
    fun errorsAreTranslated() {
        expectError("limit") { GeminiProtocol.extractText("""{"error":{"code":429,"status":"RESOURCE_EXHAUSTED","message":"Quota exceeded"}}""") }
        expectError("kaliti") { GeminiProtocol.extractText("""{"error":{"code":400,"status":"INVALID_ARGUMENT","message":"API key not valid."}}""") }
        expectError("Tekshirish") { GeminiProtocol.extractText("""{"error":{"code":403,"status":"PERMISSION_DENIED","message":"Permission denied on the service."}}""") }
        expectError("model") { GeminiProtocol.extractText("""{"error":{"code":404,"status":"NOT_FOUND","message":"models/x is not found"}}""") }
        expectError("filtri") { GeminiProtocol.extractText("""{"promptFeedback":{"blockReason":"SAFETY"}}""") }
        expectError("kesilib") { GeminiProtocol.extractText(response("{\"criteria\":[", "MAX_TOKENS")) }
        expectError("formatda") { GeminiProtocol.parseWriting("not json", 4) }
        expectError("toʻliq") { GeminiProtocol.parseWriting("""{"criteria":[]}""", 4) }
    }

    @Test
    fun picksModel() {
        fun list(vararg names: String) = mapper.writeValueAsString(
            mapper.createObjectNode().also { r ->
                val a = r.putArray("models")
                for (n in names) a.addObject().put("name", "models/$n").putArray("supportedGenerationMethods").add("generateContent")
                a.addObject().put("name", "models/text-embedding-004").putArray("supportedGenerationMethods").add("embedContent")
            },
        )
        assertEquals("gemini-flash-latest", GeminiProtocol.pickModel(list("gemini-2.5-pro", "gemini-flash-latest"), "gemini-flash-latest"))
        assertEquals("gemini-3.8-flash", GeminiProtocol.pickModel(list("gemini-2.5-flash", "gemini-3.8-flash", "gemini-3.8-flash-lite", "gemini-3.8-flash-image"), "gone-model"))
        assertEquals("gemini-2.0-flash-lite", GeminiProtocol.pickModel(list("gemini-2.0-flash-lite"), "x"))
        assertEquals(null, GeminiProtocol.pickModel(list(), "x"))
        expectError("Tekshirish") { GeminiProtocol.pickModel("""{"error":{"code":403,"status":"PERMISSION_DENIED","message":"denied"}}""", "x") }
    }
}
