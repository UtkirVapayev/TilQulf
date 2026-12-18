package uz.tilqulf.app.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Inglizcha talaffuz (Text-to-Speech). */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    private val settings = uz.tilqulf.app.data.AppSettings(context)
    private var ready = false
    private var pending: Pair<String, Boolean>? = null
    private val tts = TextToSpeech(context.applicationContext, this)

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        tts.language = if (settings.accent == "GB") Locale.UK else Locale.US
        ready = true
        pending?.let { (t, slow) -> speak(t, slow) }
        pending = null
    }

    fun speak(text: String, slow: Boolean = false) {
        if (!ready) {
            pending = text to slow
            return
        }
        val rate = settings.speechRate
        tts.setSpeechRate(if (slow) rate * 0.65f else rate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "u${System.nanoTime()}")
    }

    fun stop() {
        pending = null
        if (ready) tts.stop()
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}
