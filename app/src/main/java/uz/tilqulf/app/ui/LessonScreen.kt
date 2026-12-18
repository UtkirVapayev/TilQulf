package uz.tilqulf.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import uz.tilqulf.app.core.Exercise
import uz.tilqulf.app.core.ExerciseType
import uz.tilqulf.app.core.Gap
import uz.tilqulf.app.core.LessonSession
import uz.tilqulf.app.core.PronScore
import uz.tilqulf.app.data.PronRepository
import uz.tilqulf.app.core.TextMatch
import uz.tilqulf.app.core.Word
import uz.tilqulf.app.core.Course
import uz.tilqulf.app.core.CourseLesson
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.data.CourseRepository
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.Stats
import uz.tilqulf.app.data.WordRepository
import uz.tilqulf.app.speech.SpeechListener
import uz.tilqulf.app.speech.Speaker

/**
 * Darsni yaratadi, oʻtkazadi va tugagach natijalarni (SRS + statistika) saqlaydi.
 * [onComplete] faqat bir marta chaqiriladi.
 */
@Composable
fun LessonHost(
    modifier: Modifier = Modifier,
    courseLesson: CourseLesson? = null,
    onComplete: (LessonSession) -> Unit,
) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    val listener = remember { SpeechListener(context) }
    DisposableEffect(Unit) {
        onDispose {
            speaker.shutdown()
            listener.destroy()
        }
    }
    val repo = remember { WordRepository(context) }
    val session = remember {
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        LessonSession(
            plan = if (courseLesson != null) {
                Course.plan(courseLesson, repo.words, repo.states(), System.currentTimeMillis())
            } else {
                AppSettings(context).let { repo.plan(it.newWordsPerSession, it.topics) }
            },
            allWords = repo.words,
            speakingEnabled = micGranted && listener.available,
        )
    }
    val startedAt = remember { System.currentTimeMillis() }
    var saved by remember { mutableStateOf(false) }

    LessonScreen(session, speaker, listener, modifier) {
        if (!saved) {
            saved = true
            repo.saveResults(session.results())
            Stats(context).recordSession(System.currentTimeMillis() - startedAt)
            val perfect = session.tasksDone > 0 && session.correctFirstTry >= session.tasksDone
            if (courseLesson != null) {
                val st = Course.stars(session.accuracy)
                session.courseStars = st
                CourseRepository(context).complete(courseLesson.id, st)
            }
            session.reward = GameStore(context).award(
                Xp.lesson(session.correctFirstTry, session.tasksDone),
                mapOf("lessons" to 1, "perfect" to if (perfect) 1 else 0),
            )
            onComplete(session)
        }
    }
}

@Composable
fun LessonScreen(
    session: LessonSession,
    speaker: Speaker,
    listener: SpeechListener?,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit,
) {
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(version) { if (session.isFinished) onFinished() }
    val ex = session.current
    val progress = session.progress
    Column(modifier.fillMaxSize()) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Text(
            "Qolgan mashqlar: ${session.remaining}",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (ex != null) {
            key(ex.uid) {
                ExerciseView(ex, speaker, listener) { correct ->
                    session.submit(correct)
                    version++
                }
            }
        }
    }
}

private fun titleFor(ex: Exercise): String {
    val base = when (ex.type) {
        ExerciseType.INTRO -> "🆕 Yangi soʻz"
        ExerciseType.CHOOSE_TRANSLATION -> "Tarjimasini tanlang"
        ExerciseType.LISTEN_CHOOSE -> "🎧 Tinglang va tanlang"
        ExerciseType.TYPE_WORD -> "✍️ Inglizcha yozing"
        ExerciseType.SPEAK -> "🗣 Ovoz chiqarib ayting"
        ExerciseType.BUILD_SENTENCE -> "🧩 Gap tuzing"
        ExerciseType.GAP_FILL -> "📝 Boʻsh joyni toʻldiring"
    }
    return if (ex.isReview) "$base · takrorlash" else base
}

private fun answerFor(ex: Exercise): String = when (ex.type) {
    ExerciseType.CHOOSE_TRANSLATION -> "${ex.word.en} — ${ex.word.uz}"
    ExerciseType.LISTEN_CHOOSE, ExerciseType.TYPE_WORD -> "${ex.word.en} — ${ex.word.uz}"
    else -> ex.word.exampleEn
}

@Composable
private fun ExerciseView(ex: Exercise, speaker: Speaker, listener: SpeechListener?, onDone: (Boolean) -> Unit) {
    var result by remember { mutableStateOf<Boolean?>(null) }
    val enabled = result == null
    val answer: (Boolean) -> Unit = { ok ->
        result = ok
        if (ok) {
            val sentence = ex.type == ExerciseType.BUILD_SENTENCE || ex.type == ExerciseType.GAP_FILL
            speaker.speak(if (sentence) ex.word.exampleEn else ex.word.en)
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(titleFor(ex), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        when (ex.type) {
            ExerciseType.INTRO -> IntroCard(ex.word, speaker)
            ExerciseType.CHOOSE_TRANSLATION -> {
                PromptCard(ex.word.en, null)
                OptionsList(ex.options, ex.correctOption, enabled, answer)
            }
            ExerciseType.LISTEN_CHOOSE -> {
                LaunchedEffect(Unit) { speaker.speak(ex.word.en) }
                ListenButtons(ex.word.en, speaker)
                OptionsList(ex.options, ex.correctOption, enabled, answer)
            }
            ExerciseType.TYPE_WORD -> TypeView(ex.word, enabled, answer)
            ExerciseType.SPEAK -> SpeakView(ex.word, speaker, listener, enabled, answer)
            ExerciseType.BUILD_SENTENCE -> BuildView(ex, enabled, answer)
            ExerciseType.GAP_FILL -> {
                PromptCard(Gap.blank(ex.word), ex.word.exampleUz)
                OptionsList(ex.options, ex.correctOption, enabled, answer)
            }
        }
        if (ex.type == ExerciseType.INTRO) {
            Button(onClick = { onDone(true) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("Tushundim — davom etish")
            }
        }
        val r = result
        if (r != null) FeedbackCard(r, answerFor(ex)) { onDone(r) }
    }
}

@Composable
private fun PromptCard(main: String, sub: String?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(24.dp)) {
            Text(
                main,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (sub != null) {
                Text(
                    sub,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ListenButtons(text: String, speaker: Speaker) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { speaker.speak(text) }) { Text("🔊 Tinglash") }
        OutlinedButton(onClick = { speaker.speak(text, slow = true) }) { Text("🐢 Sekin") }
    }
}

@Composable
private fun IntroCard(word: Word, speaker: Speaker) {
    LaunchedEffect(Unit) { speaker.speak(word.en) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(word.en, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(word.uz, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
            if (word.forms.isNotBlank()) {
                Text("Soʻz oilasi: ${word.forms}", style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(word.exampleEn, style = MaterialTheme.typography.titleMedium)
            Text(word.exampleUz, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { speaker.speak(word.en) }) { Text("🔊 Soʻz") }
        OutlinedButton(onClick = { speaker.speak(word.exampleEn) }) { Text("🔊 Misol") }
        OutlinedButton(onClick = { speaker.speak(word.exampleEn, slow = true) }) { Text("🐢") }
    }
    Text(
        "💡 Misolni 2–3 marta ovoz chiqarib takrorlang (shadowing) va uni oʻz hayotingiz bilan bogʻlang.",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun OptionsList(options: List<String>, correct: String, enabled: Boolean, onAnswer: (Boolean) -> Unit) {
    var selected by remember { mutableStateOf<String?>(null) }
    options.forEach { opt ->
        val container = when {
            selected == null -> MaterialTheme.colorScheme.surface
            opt == correct -> GoodColor.copy(alpha = 0.2f)
            opt == selected -> BadColor.copy(alpha = 0.2f)
            else -> MaterialTheme.colorScheme.surface
        }
        OutlinedButton(
            onClick = {
                if (enabled && selected == null) {
                    selected = opt
                    onAnswer(opt == correct)
                }
            },
            colors = ButtonDefaults.outlinedButtonColors(containerColor = container),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(opt, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TypeView(word: Word, enabled: Boolean, onAnswer: (Boolean) -> Unit) {
    var text by remember { mutableStateOf("") }
    var hint by remember { mutableIntStateOf(0) }
    val check: () -> Unit = { if (enabled && text.isNotBlank()) onAnswer(TextMatch.isTypedAnswerCorrect(text, word.en)) }
    PromptCard(word.uz, word.exampleUz)
    if (hint > 0) {
        Text("Maslahat: ${word.en.take(hint)}…", style = MaterialTheme.typography.bodyLarge)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { if (enabled) text = it },
        label = { Text("Inglizcha") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { check() }),
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { if (hint < word.en.length) hint++ }, enabled = enabled) { Text("💡 Maslahat") }
        Button(onClick = { check() }, enabled = enabled && text.isNotBlank()) { Text("Tekshirish") }
    }
}

@Composable
private fun SpeakView(
    word: Word,
    speaker: Speaker,
    listener: SpeechListener?,
    enabled: Boolean,
    onAnswer: (Boolean) -> Unit,
) {
    var listening by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf<String?>(null) }
    var score by remember { mutableStateOf<PronScore.Result?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var fails by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    DisposableEffect(Unit) { onDispose { listener?.cancel() } }

    PromptCard(word.exampleEn, word.exampleUz)
    ListenButtons(word.exampleEn, speaker)
    Button(
        enabled = enabled && !listening && listener?.available == true,
        onClick = {
            listening = true
            error = null
            listener?.listen(
                onText = { results ->
                    listening = false
                    heard = results.firstOrNull()
                    score = PronScore.score(word.exampleEn, results, listener?.lastConfidences)?.also {
                        PronRepository(context).addScore(it.percent)
                    }
                    if (TextMatch.isSpokenMatch(results, word.exampleEn)) {
                        onAnswer(true)
                    } else {
                        fails++
                        error = "Yaqin! Yana bir bor urinib koʻring."
                    }
                },
                onFail = {
                    listening = false
                    fails++
                    error = it
                },
            )
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Text(if (listening) "🎤 Tinglayapman…" else "🎤 Gapirish")
    }
    val sc = score
    if (sc != null) PronScoreView(sc) else heard?.let { Text("Siz: “$it”", style = MaterialTheme.typography.bodyLarge) }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (enabled && fails >= 2) {
        TextButton(onClick = { onAnswer(false) }) { Text("Keyinroq urinib koʻraman") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildView(ex: Exercise, enabled: Boolean, onAnswer: (Boolean) -> Unit) {
    var chosen by remember { mutableStateOf(listOf<Int>()) }
    PromptCard(ex.word.exampleUz, null)
    Text("Soʻzlarni toʻgʻri tartibda bosing:", style = MaterialTheme.typography.bodyMedium)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        chosen.forEach { idx ->
            FilledTonalButton(onClick = { if (enabled) chosen = chosen - idx }) { Text(ex.tokens[idx]) }
        }
    }
    HorizontalDivider()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        ex.tokens.forEachIndexed { i, t ->
            if (i !in chosen) {
                OutlinedButton(onClick = { if (enabled) chosen = chosen + i }) { Text(t) }
            }
        }
    }
    Button(
        enabled = enabled && chosen.size == ex.tokens.size,
        onClick = { onAnswer(chosen.map { ex.tokens[it] } == ex.sentenceTokens) },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Tekshirish") }
}

@Composable
private fun FeedbackCard(ok: Boolean, answer: String, onContinue: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = (if (ok) GoodColor else BadColor).copy(alpha = 0.15f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (ok) "✅ Toʻgʻri!" else "❌ Notoʻgʻri", style = MaterialTheme.typography.titleLarge)
            Text(answer, style = MaterialTheme.typography.bodyLarge)
            if (!ok) {
                Text("Bu mashq birozdan soʻng yana chiqadi.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Davom etish") }
}

/** Dars natijasi (lugʻat darsi ham, boshlangʻich dars ham) — natija ekrani uchun. */
data class LessonOutcome(
    val accuracy: Float,
    val stars: Int?,
    val reward: Reward?,
    val details: String,
    val srs: Boolean,
)

fun LessonSession.outcome() = LessonOutcome(
    accuracy, courseStars, reward, "Soʻzlar: $wordCount (yangi: $newWordCount)", srs = true,
)

@Composable
fun ResultView(outcome: LessonOutcome, buttonText: String, onButton: () -> Unit) {
    val context = LocalContext.current
    val streak = remember { Stats(context).streak }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("🎉 Dars tugadi!", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        outcome.stars?.let {
            Text("⭐".repeat(it) + "☆".repeat(3 - it), style = MaterialTheme.typography.headlineMedium)
        }
        RewardCard(outcome.reward)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Aniqlik: ${(outcome.accuracy * 100).toInt()}%", style = MaterialTheme.typography.titleLarge)
                Text(outcome.details)
                Text("🔥 Seriya: $streak kun")
            }
        }
        if (outcome.srs) {
            Text(
                "Takrorlash vaqtlari oraliqli takrorlash (SRS) algoritmi boʻyicha avtomatik rejalashtirildi.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Button(onClick = onButton, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(buttonText) }
    }
}
