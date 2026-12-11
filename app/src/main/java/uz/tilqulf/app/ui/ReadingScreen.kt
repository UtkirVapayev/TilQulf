package uz.tilqulf.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import uz.tilqulf.app.core.ChoiceQuestion
import uz.tilqulf.app.core.GapQuestion
import uz.tilqulf.app.core.HeadingQuestion
import uz.tilqulf.app.core.IeltsBand
import uz.tilqulf.app.core.Passage
import uz.tilqulf.app.core.ReadingQuestion
import uz.tilqulf.app.core.ReadingSession
import uz.tilqulf.app.core.Tfng
import uz.tilqulf.app.core.TfngQuestion
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.ReadingRepository
import uz.tilqulf.app.speech.Speaker

internal val Good = Color(0xFF2E7D32)
internal val Bad = Color(0xFFC62828)

/** Reading matnlari roʻyxati. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingListScreen(modifier: Modifier = Modifier, onBack: () -> Unit, onOpen: (Passage) -> Unit) {
    val context = LocalContext.current
    val repo = remember { ReadingRepository(context) }
    val history = remember { repo.history() }
    val suggested = remember { repo.next()?.id }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = onBack) { Text("← Chiqish") }
            Text("📖 IELTS Reading", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Haqiqiy imtihondagi kabi: matnni oʻqing, keyin savollarga javob bering. " +
                    "Har bir matn uchun ~${repo.passages.firstOrNull()?.minutes ?: 13} daqiqa — imtihonda 3 ta matnga 60 daqiqa beriladi.",
                style = MaterialTheme.typography.bodyMedium,
            )
            for (p in repo.passages) {
                val rec = history[p.id]
                Card(onClick = { onOpen(p) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${p.level} · ${p.topic} · ${p.minutes} daq · ${p.questions.size} savol", style = MaterialTheme.typography.bodySmall)
                        if (rec != null) {
                            Text(
                                "Eng yaxshi: ${rec.correct}/${rec.total} · Band ≈ ${IeltsBand.format(IeltsBand.reading(rec.correct, rec.total))}",
                                color = if (rec.ratio >= 0.75) Good else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            Text("Hali oʻqilmagan", style = MaterialTheme.typography.bodySmall)
                        }
                        if (p.id == suggested) Text("⭐ Tavsiya etiladi", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

/**
 * Bitta matn: matn va savollar oʻrtasida almashish, taymer, tekshirish, natija va izohlar.
 * [onFinished] tekshirilgandan keyin [finishLabel] tugmasi bosilganda chaqiriladi.
 */
@Composable
fun ReadingScreen(passage: Passage, finishLabel: String, modifier: Modifier = Modifier, onFinished: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { ReadingRepository(context) }
    val session = remember(passage.id) { ReadingSession(passage) }
    val answers = remember(passage.id) { mutableStateMapOf<Int, String>() }
    var showQuestions by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var elapsed by remember { mutableIntStateOf(0) }
    var reward by remember { mutableStateOf<Reward?>(null) }
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    LaunchedEffect(checked) {
        while (!checked) {
            delay(1000)
            elapsed++
        }
    }
    val textScroll = rememberScrollState()
    val questionScroll = rememberScrollState()
    LaunchedEffect(checked) { if (checked) questionScroll.scrollTo(0) }

    fun setAnswer(i: Int, v: String) {
        if (checked) return
        session.answer(i, v)
        if (v.isBlank()) answers.remove(i) else answers[i] = v
    }

    Column(modifier) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        passage.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    val over = elapsed > passage.minutes * 60
                    Text(
                        "⏱ ${mmss(elapsed)} / ${passage.minutes}:00",
                        color = if (over && !checked) Bad else MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    ToggleButton("📄 Matn", !showQuestions, Modifier.weight(1f)) { showQuestions = false }
                    ToggleButton("❓ Savollar (${answers.size}/${session.total})", showQuestions, Modifier.weight(1f)) {
                        showQuestions = true
                    }
                }
            }
        }
        if (!showQuestions) {
            Column(
                Modifier.weight(1f).verticalScroll(textScroll).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("${passage.level} · ${passage.topic}", style = MaterialTheme.typography.labelMedium)
                for (p in passage.paragraphs) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text("${p.label} ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Column(Modifier.weight(1f)) {
                            Text(p.text, style = MaterialTheme.typography.bodyLarge)
                            TextButton(onClick = { speaker.speak(p.text) }) { Text("🔊 Tinglash") }
                        }
                    }
                }
                Button(onClick = { showQuestions = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("Savollarga oʻtish →")
                }
            }
        } else {
            Column(
                Modifier.weight(1f).verticalScroll(questionScroll).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (checked) {
                    val correct = session.correctCount
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Natija: $correct / ${session.total}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Taxminiy IELTS Reading band: ${IeltsBand.format(IeltsBand.reading(correct, session.total))}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text("Vaqt: ${mmss(elapsed)}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Band taxminiy: bitta qisqa matn asosida, 40 ballik shkalaga keltirilgan.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    RewardCard(reward)
                    Button(onClick = onFinished, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(finishLabel) }
                }
                passage.questions.forEachIndexed { i, q ->
                    QuestionCard(
                        number = i + 1,
                        question = q,
                        headingOptions = session.headingOptions,
                        answer = answers[i],
                        checked = checked,
                        correct = checked && session.isCorrect(i),
                        onAnswer = { setAnswer(i, it) },
                    )
                }
                if (!checked) {
                    Button(
                        onClick = {
                            checked = true
                            val c = session.correctCount
                            repo.record(passage.id, c, session.total)
                            reward = GameStore(context).award(
                                Xp.quiz(c, session.total),
                                mapOf("readings" to 1, "perfect_quiz" to if (c == session.total) 1 else 0),
                            )
                        },
                        enabled = answers.size == session.total,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(
                            if (answers.size == session.total) "✅ Tekshirish"
                            else "Yana ${session.total - answers.size} ta savolga javob bering",
                        )
                    }
                } else {
                    Button(onClick = onFinished, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(finishLabel) }
                }
            }
        }
    }
}

internal fun mmss(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

@Composable
internal fun ToggleButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (selected) {
        FilledTonalButton(onClick = onClick, modifier = modifier) { Text(text, maxLines = 1) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) { Text(text, maxLines = 1) }
    }
}

@Composable
internal fun AnswerButton(text: String, selected: Boolean, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, enabled = enabled, modifier = modifier) { Text(text) }
    } else {
        OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier) { Text(text) }
    }
}

@Composable
internal fun QuestionCard(
    number: Int,
    question: ReadingQuestion,
    headingOptions: List<String>,
    answer: String?,
    checked: Boolean,
    correct: Boolean,
    onAnswer: (String) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val (kind, prompt) = when (question) {
                is TfngQuestion -> "TRUE / FALSE / NOT GIVEN" to question.statement
                is ChoiceQuestion -> "Toʻgʻri variantni tanlang" to question.question
                is HeadingQuestion -> "Matching headings" to "${question.paragraph} xatboshisi uchun sarlavhani tanlang"
                is GapQuestion -> {
                    val words = if (question.maxWords == 1) "BITTA soʻz" else "koʻpi bilan ${question.maxWords} soʻz"
                    "Toʻldiring — $words (raqam ham boʻlishi mumkin)" + (if (question.strict) " · imlo muhim!" else "") to
                        question.sentence
                }
            }
            Text("$number. $kind", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(prompt, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            val enabled = !checked
            when (question) {
                is TfngQuestion -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (t in Tfng.entries) {
                        AnswerButton(t.label, answer == t.label, enabled, Modifier.weight(1f)) { onAnswer(t.label) }
                    }
                }
                is ChoiceQuestion -> for (o in question.options) {
                    AnswerButton(o, answer == o, enabled, Modifier.fillMaxWidth()) { onAnswer(o) }
                }
                is HeadingQuestion -> for (h in headingOptions) {
                    AnswerButton(h, answer == h, enabled, Modifier.fillMaxWidth()) { onAnswer(h) }
                }
                is GapQuestion -> OutlinedTextField(
                    value = answer ?: "",
                    onValueChange = onAnswer,
                    enabled = enabled,
                    singleLine = true,
                    label = { Text("Javob") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (checked) {
                Text(
                    if (correct) "✓ Toʻgʻri" else "✗ Notoʻgʻri — toʻgʻri javob: ${question.correctAnswer()}",
                    color = if (correct) Good else Bad,
                    fontWeight = FontWeight.Bold,
                )
                Text("💡 ${question.explanation}", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
