package uz.tilqulf.app.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import uz.tilqulf.app.core.ScriptLine
import uz.tilqulf.app.core.VoiceSpec
import java.util.Locale

/**
 * Listening skriptini bir nechta ovoz bilan oʻqiydi: har soʻzlovchiga iloji boricha
 * alohida TTS ovozi (kerakli aksent: GB / US / AU) va balandlik (pitch) beriladi.
 * Qayta chaqiruvlar (callback) asosiy oqimda keladi.
 */
class ListeningPlayer(context: Context) : TextToSpeech.OnInitListener {
    private val main = Handler(Looper.getMainLooper())
    private val tts = TextToSpeech(context.applicationContext, this)
    private var assigned: Map<String, Pair<Voice?, Float>> = emptyMap()
    private var specs: List<VoiceSpec> = emptyList()
    private var lastIndex = -1

    var ready = false
        private set
    var onReady: (() -> Unit)? = null
    var onLine: ((Int) -> Unit)? = null
    var onFinished: (() -> Unit)? = null

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        tts.language = Locale.UK
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val id = utteranceId ?: return
                if (!id.startsWith("L")) return
                val i = id.removePrefix("L").toIntOrNull() ?: return
                main.post { onLine?.invoke(i) }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == "E$lastIndex") main.post { onFinished?.invoke() }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onDone(utteranceId)
            }
        })
        ready = true
        assignVoices()
        main.post { onReady?.invoke() }
    }

    fun setVoices(voices: List<VoiceSpec>) {
        specs = voices
        if (ready) assignVoices()
    }

    private fun genderOf(name: String): Boolean? {
        val n = name.lowercase()
        return when {
            "female" in n -> true
            "male" in n -> false
            else -> null
        }
    }

    private fun assignVoices() {
        val all = try {
            tts.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }.filter {
            it.locale.language == "en" && !it.isNetworkConnectionRequired &&
                !it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }.sortedBy { it.name }
        val used = mutableSetOf<String>()
        assigned = specs.associate { spec ->
            val byAccent = all.filter { it.locale.country.equals(spec.accent, ignoreCase = true) }.ifEmpty { all }
            val sameGender = byAccent.filter { genderOf(it.name) == spec.female }
            val pick = (sameGender + byAccent).firstOrNull { it.name !in used } ?: byAccent.firstOrNull()
            pick?.let { used += it.name }
            spec.speaker to (pick to if (spec.female) 1.12f else 0.85f)
        }
    }

    /** [from] qatoridan oxirigacha navbat bilan oʻqiydi. */
    fun play(lines: List<ScriptLine>, from: Int, rate: Float) {
        if (!ready || lines.isEmpty()) return
        tts.stop()
        lastIndex = lines.lastIndex
        tts.setSpeechRate(rate)
        for (i in from.coerceIn(0, lines.lastIndex)..lines.lastIndex) {
            applyVoice(lines[i].speaker)
            tts.speak(lines[i].text, TextToSpeech.QUEUE_ADD, null, "L$i")
            tts.playSilentUtterance(if (i == lines.lastIndex) 200L else 550L, TextToSpeech.QUEUE_ADD, "E$i")
        }
    }

    /** Bitta qatorni alohida tinglash (transkriptda). */
    fun speakLine(line: ScriptLine, rate: Float) {
        if (!ready) return
        lastIndex = -2
        tts.setSpeechRate(rate)
        applyVoice(line.speaker)
        tts.speak(line.text, TextToSpeech.QUEUE_FLUSH, null, "X")
    }

    private fun applyVoice(speaker: String) {
        val (voice, pitch) = assigned[speaker] ?: (null to 1f)
        if (voice != null) {
            try {
                tts.setVoice(voice)
            } catch (_: Exception) {
            }
        }
        tts.setPitch(pitch)
    }

    fun stop() {
        tts.stop()
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}
