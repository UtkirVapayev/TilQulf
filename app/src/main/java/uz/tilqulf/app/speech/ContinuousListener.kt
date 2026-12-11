package uz.tilqulf.app.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Uzoq javoblar uchun uzluksiz nutqni tanish (Speaking).
 * Android tanish xizmati jimlikdan keyin toʻxtaydi — shuning uchun [stop] chaqirilmaguncha
 * qayta-qayta ishga tushiriladi va boʻlaklar bitta matnga yigʻiladi.
 * Barcha qayta chaqiruvlar asosiy oqimda keladi.
 */
class ContinuousListener(context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val recognizer: SpeechRecognizer? =
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    private val parts = mutableListOf<String>()
    private var active = false

    val available: Boolean get() = recognizer != null

    /** (yakuniy matn, hozir eshitilayotgan qism) */
    var onUpdate: ((String, String) -> Unit)? = null
    var onFail: ((String) -> Unit)? = null

    val text: String get() = parts.joinToString(" ")

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            onUpdate?.invoke(text, p)
        }

        override fun onResults(results: Bundle?) {
            val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
            if (best.isNotEmpty()) parts += best
            onUpdate?.invoke(text, "")
            if (active) restart()
        }

        override fun onError(error: Int) {
            if (!active) return
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                SpeechRecognizer.ERROR_CLIENT,
                -> restart()
                else -> {
                    active = false
                    onFail?.invoke(
                        when (error) {
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Internet bilan muammo — nutqni tanish ishlamadi"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon ruxsati yoʻq"
                            else -> "Nutqni tanishda xatolik ($error)"
                        },
                    )
                }
            }
        }
    }

    private fun restart() {
        main.postDelayed({ if (active) listenOnce() }, 200)
    }

    private fun listenOnce() {
        val r = recognizer ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
        }
        try {
            r.setRecognitionListener(listener)
            r.startListening(intent)
        } catch (_: Exception) {
            restart()
        }
    }

    fun start() {
        if (recognizer == null) {
            onFail?.invoke("Bu telefonda nutqni tanish mavjud emas — javobni yozib kiriting")
            return
        }
        parts.clear()
        active = true
        onUpdate?.invoke("", "")
        listenOnce()
    }

    /** Toʻxtatadi; oxirgi boʻlak [onUpdate] orqali biroz keyin kelishi mumkin. */
    fun stop() {
        active = false
        main.removeCallbacksAndMessages(null)
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    fun destroy() {
        active = false
        main.removeCallbacksAndMessages(null)
        recognizer?.destroy()
    }
}
