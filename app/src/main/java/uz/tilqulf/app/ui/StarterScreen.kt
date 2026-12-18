package uz.tilqulf.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.Course
import uz.tilqulf.app.core.CourseLesson
import uz.tilqulf.app.core.NumberWords
import uz.tilqulf.app.core.StarterKind
import uz.tilqulf.app.core.StarterLesson
import uz.tilqulf.app.core.StarterQuestion
import uz.tilqulf.app.core.StarterQuiz
import uz.tilqulf.app.core.StarterSession
import uz.tilqulf.app.core.StarterType
import uz.tilqulf.app.core.TextMatch
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.data.CourseRepository
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.GrammarRepository
import uz.tilqulf.app.data.Stats
import uz.tilqulf.app.speech.Speaker

/** Kurs darsi: boshlangʻich (maxsus) dars yoki lugʻat darsi. [onComplete] bir marta chaqiriladi. */
@Composable
fun CourseLessonHost(lesson: CourseLesson?, modifier: Modifier = Modifier, onComplete: (LessonOutcome) -> Unit) {
    val starter = lesson?.starter
    if (lesson != null && starter != null) {
        StarterHost(starter, modifier, courseLessonId = lesson.id, onComplete = onComplete)
    } else {
        LessonHost(modifier = modifier, courseLesson = lesson) { onComplete(it.outcome()) }
    }
}

/**
 * Maxsus dars (alifbo, tovushlar, raqamlar, grammatika). [courseLessonId] berilsa — kurs progressiga yoziladi;
 * grammatika darslari har doim FSRS takrorlash jadvaliga yoziladi.
 */
@Composable
fun StarterHost(
    starter: StarterLesson,
    modifier: Modifier = Modifier,
    courseLessonId: String? = null,
    onComplete: (LessonOutcome) -> Unit,
) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    val session = remember(starter.id) { StarterSession(starter, StarterQuiz.questions(starter)) }
    val startedAt = remember { System.currentTimeMillis() }
    var started by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    if (!started) {
        StarterIntro(starter, speaker, modifier) { started = true }
        return
    }
    StarterQuizView(session, speaker, modifier) {
        if (!saved) {
            saved = true
            Stats(context).recordSession(System.currentTimeMillis() - startedAt)
            val stars = Course.stars(session.accuracy)
            courseLessonId?.let { CourseRepository(context).complete(it, stars) }
            if (starter.type == StarterType.GRAMMAR) GrammarRepository(context).record(starter.id, session.accuracy)
            val perfect = session.correctFirstTry >= session.total
            val reward = GameStore(context).award(
                Xp.lesson(session.correctFirstTry, session.total),
                mapOf("lessons" to 1, "perfect" to if (perfect) 1 else 0, "grammar" to if (starter.type == StarterType.GRAMMAR) 1 else 0),
            )
            onComplete(
                LessonOutcome(
                    session.accuracy, stars, reward,
                    "Mashqlar: ${session.total} · birinchi urinishda toʻgʻri: ${session.correctFirstTry}",
                    srs = false,
                ),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun StarterIntro(lesson: StarterLesson, speaker: Speaker, modifier: Modifier, onStart: () -> Unit) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(lesson.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        for (line in lesson.intro) Text(line, style = MaterialTheme.typography.bodyMedium)
        when (lesson.type) {
            StarterType.LETTERS -> FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (l in lesson.letters) {
                    Card(onClick = { speaker.speak("${l.letter}. ${l.word}", slow = true) }, modifier = Modifier.widthIn(min = 96.dp)) {
                        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${l.letter.uppercase()}${l.letter.lowercase()}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text("“${l.name}” 🔊", style = MaterialTheme.typography.labelLarge)
                            Text(l.word, style = MaterialTheme.typography.bodyMedium)
                            Text(l.wordUz, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            StarterType.PHONICS -> for (g in lesson.groups) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(g.pattern, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(g.note, style = MaterialTheme.typography.bodyMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (w in g.words) OutlinedButton(onClick = { speaker.speak(w, slow = true) }) { Text("🔊 $w") }
                        }
                    }
                }
            }
            StarterType.NUMBERS -> {
                val shown = if (lesson.numbers.size <= 12) lesson.numbers else listOf(21, 34, 45, 58, 67, 72, 89, 99)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (n in shown) {
                        val w = NumberWords.of(n)
                        Card(onClick = { speaker.speak(w, slow = true) }, modifier = Modifier.widthIn(min = 96.dp)) {
                            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$n", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("$w 🔊", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
            StarterType.GRAMMAR -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("📌 Qoida", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        for (r in lesson.rules) Text("• $r")
                    }
                }
                for (e in lesson.examples) {
                    Card(onClick = { speaker.speak(e.en) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("🔊 ${e.en}", style = MaterialTheme.typography.titleMedium)
                            Text(e.uz, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        Text("Kartalarni bosib tinglang va baland ovozda takrorlang.", style = MaterialTheme.typography.bodySmall)
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("▶ Mashqni boshlash") }
    }
}

@Composable
private fun StarterQuizView(session: StarterSession, speaker: Speaker, modifier: Modifier, onFinished: () -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(version) { if (session.isFinished) onFinished() }
    val q = session.current ?: return
    var picked by remember(version) { mutableStateOf<String?>(null) }
    val listening = q.kind in setOf(StarterKind.LISTEN_LETTER, StarterKind.LISTEN_WORD, StarterKind.LISTEN_NUMBER)
    LaunchedEffect(version) { if (listening) q.speak?.let { speaker.speak(it, slow = true) } }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LinearProgressIndicator(progress = { session.progress }, modifier = Modifier.fillMaxWidth())
        Text("Qolgan mashqlar: ${session.remaining}", style = MaterialTheme.typography.labelMedium)
        Text(q.prompt, style = MaterialTheme.typography.titleMedium)
        QuestionHeader(q, speaker, listening)
        val onPick: (String) -> Unit = { o ->
            if (picked == null) {
                picked = o
                session.answer(o)
                when (q.kind) {
                    StarterKind.CHOICE, StarterKind.TYPE -> speaker.speak(q.display.replace("___", q.answer))
                    StarterKind.ORDER, StarterKind.READ_NUMBER -> speaker.speak(q.answer)
                    else -> Unit
                }
            }
        }
        when (q.kind) {
            StarterKind.ORDER -> OrderInput(q, picked, version, onPick)
            StarterKind.TYPE -> TypeInput(picked, version, onPick)
            else -> for (o in q.options) {
                val result = picked
                val colors = when {
                    result == null -> ButtonDefaults.outlinedButtonColors()
                    o == q.answer -> ButtonDefaults.outlinedButtonColors(containerColor = GoodColor.copy(alpha = 0.18f))
                    o == result -> ButtonDefaults.outlinedButtonColors(containerColor = BadColor.copy(alpha = 0.18f))
                    else -> ButtonDefaults.outlinedButtonColors()
                }
                OutlinedButton(
                    onClick = { onPick(o) },
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(o, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
            }
        }
        val result = picked
        if (result != null) {
            val ok = StarterQuiz.isCorrect(q, result)
            Card(
                colors = CardDefaults.cardColors(containerColor = (if (ok) GoodColor else BadColor).copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (ok) "✅ Toʻgʻri!" else "❌ Toʻgʻri javob: ${q.answer}", fontWeight = FontWeight.Bold, color = if (ok) GoodColor else BadColor)
                    if (ok && q.kind == StarterKind.TYPE && q.accepted.none { TextMatch.normalize(it) == TextMatch.normalize(result) }) {
                        Text("Kichik imlo xatosi bor: ${q.answer}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (q.explain.isNotEmpty()) Text(q.explain, style = MaterialTheme.typography.bodyMedium)
                    if (!ok) Text("Bu savol dars oxirida yana beriladi.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(
                onClick = {
                    session.next()
                    version++
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text("Davom etish →") }
        }
    }
}

@Composable
private fun QuestionHeader(q: StarterQuestion, speaker: Speaker, listening: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (q.display.isNotEmpty()) {
                Text(
                    q.display,
                    style = if (q.display.length <= 12) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
            q.speak?.let { s ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { speaker.speak(s) }) { Text(if (listening) "🔊 Yana tinglash" else "🔊 Tinglash") }
                    TextButton(onClick = { speaker.speak(s, slow = true) }) { Text("🐢 Sekin") }
                }
            }
        }
    }
}

/** Soʻzlardan gap tuzish: soʻzlarni bosib tartib bilan joylash, bosilgan soʻzni qayta bosib qaytarish. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderInput(q: StarterQuestion, picked: String?, version: Int, onSubmit: (String) -> Unit) {
    var chosen by remember(version) { mutableStateOf(listOf<Int>()) }
    Card(Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
        FlowRow(
            Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (chosen.isEmpty()) Text("Soʻzlarni tartib bilan bosing…", style = MaterialTheme.typography.bodyMedium)
            for (i in chosen) {
                Button(onClick = { if (picked == null) chosen = chosen - i }) { Text(q.options[i]) }
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        q.options.forEachIndexed { i, w ->
            if (i !in chosen) OutlinedButton(onClick = { if (picked == null) chosen = chosen + i }) { Text(w) }
        }
    }
    if (picked == null) {
        Button(
            onClick = { onSubmit(chosen.joinToString(" ") { q.options[it] }) },
            enabled = chosen.size == q.options.size,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("Tekshirish") }
    }
}

@Composable
private fun TypeInput(picked: String?, version: Int, onSubmit: (String) -> Unit) {
    var text by remember(version) { mutableStateOf("") }
    OutlinedTextField(
        value = text,
        onValueChange = { if (picked == null) text = it },
        label = { Text("Javobingiz") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (picked == null && text.isNotBlank()) onSubmit(text.trim()) }),
        modifier = Modifier.fillMaxWidth(),
    )
    if (picked == null) {
        Button(
            onClick = { onSubmit(text.trim()) },
            enabled = text.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("Tekshirish") }
    }
}
