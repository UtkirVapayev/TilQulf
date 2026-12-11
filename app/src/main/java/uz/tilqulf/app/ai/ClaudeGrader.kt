package uz.tilqulf.app.ai

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.OverloadedException
import com.anthropic.errors.PaymentRequiredException
import com.anthropic.errors.PermissionDeniedException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.beta.AnthropicBeta
import com.anthropic.models.beta.messages.BetaOutputConfig
import com.anthropic.models.beta.messages.MessageCreateParams
import uz.tilqulf.app.core.SpeakingSet
import uz.tilqulf.app.core.SpokenAnswer
import uz.tilqulf.app.core.WritingTask
import java.time.Duration

/**
 * IELTS Writing va Speaking javoblarini Claude yordamida baholaydi.
 * Kalitni foydalanuvchi kiritadi; soʻrovlar toʻgʻridan-toʻgʻri Anthropic API'ga yuboriladi.
 */
class ClaudeGrader(apiKey: String, baseUrl: String? = null) : Grader {
    private val client: AnthropicClient = AnthropicOkHttpClient.builder()
        .apiKey(apiKey.trim())
        .apply { if (baseUrl != null) baseUrl(baseUrl) }
        .timeout(Duration.ofMinutes(5))
        .build()

    override fun gradeWriting(task: WritingTask, essay: String, minutesUsed: Int): WritingFeedback {
        val params = MessageCreateParams.builder()
            .model(MODEL)
            .maxTokens(16000L)
            .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
            .fallbacksDefault()
            .system(Prompts.WRITING_SYSTEM)
            .outputConfig(WritingFeedback::class.java, BetaOutputConfig.Effort.HIGH)
            .addUserMessage(Prompts.writingUser(task, essay, minutesUsed))
            .build()
        return call { client.beta().messages().create(params) }
            .let { msg ->
                if (msg.stopReason().map { it.asString() }.orElse("") == "refusal") {
                    throw GradingException("Javob baholanmadi (model rad etdi). Matnni tekshirib, qayta urinib koʻring.")
                }
                msg.content().firstNotNullOfOrNull { b -> b.text().map { it.text() }.orElse(null) }
                    ?: throw GradingException("Natija olinmadi (javob toʻliq emas). Qayta urinib koʻring.")
            }
    }

    override fun gradeSpeaking(set: SpeakingSet, answers: List<SpokenAnswer>): SpeakingFeedback {
        val params = MessageCreateParams.builder()
            .model(MODEL)
            .maxTokens(16000L)
            .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
            .fallbacksDefault()
            .system(Prompts.SPEAKING_SYSTEM)
            .outputConfig(SpeakingFeedback::class.java, BetaOutputConfig.Effort.HIGH)
            .addUserMessage(Prompts.speakingUser(set, answers))
            .build()
        return call { client.beta().messages().create(params) }
            .let { msg ->
                if (msg.stopReason().map { it.asString() }.orElse("") == "refusal") {
                    throw GradingException("Javob baholanmadi (model rad etdi). Qayta urinib koʻring.")
                }
                msg.content().firstNotNullOfOrNull { b -> b.text().map { it.text() }.orElse(null) }
                    ?: throw GradingException("Natija olinmadi (javob toʻliq emas). Qayta urinib koʻring.")
            }
    }

    private fun <T> call(block: () -> T): T = try {
        block()
    } catch (e: UnauthorizedException) {
        throw GradingException("API kaliti notoʻgʻri yoki bekor qilingan. Jadval boʻlimida kalitni tekshiring.", e)
    } catch (e: PermissionDeniedException) {
        throw GradingException("Bu kalit bilan modeldan foydalanishga ruxsat yoʻq.", e)
    } catch (e: PaymentRequiredException) {
        throw GradingException("Anthropic hisobingizda mablagʻ yetarli emas (Console → Billing).", e)
    } catch (e: RateLimitException) {
        throw GradingException("Soʻrovlar limiti tugadi. Bir daqiqadan keyin qayta urinib koʻring.", e)
    } catch (e: OverloadedException) {
        throw GradingException("Server hozir band. Birozdan keyin qayta urinib koʻring.", e)
    } catch (e: AnthropicServiceException) {
        throw GradingException("Server xatosi (${e.statusCode()}). Birozdan keyin qayta urinib koʻring.", e)
    } catch (e: AnthropicIoException) {
        throw GradingException("Internetga ulanib boʻlmadi. Aloqani tekshiring.", e)
    }

    override fun close() = client.close()

    companion object {
        const val MODEL = "claude-opus-5-5"
    }
}
