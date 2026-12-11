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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.IeltsBand
import uz.tilqulf.app.core.ListeningSection
import uz.tilqulf.app.core.ListeningSession
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.ListeningRepository
import uz.tilqulf.app.speech.ListeningPlayer

/** Listening boʻlimlari roʻyxati. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningListScreen(modifier: Modifier = Modifier, onBack: () -> Unit, onOpen: (ListeningSection) -> Unit) {
    val context = LocalContext.current
    val repo = remember { ListeningRepository(context) }
    val history = remember { repo.history() }
    val suggested = remember { repo.next()?.id }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = onBack) { Text("← Chiqish") }
            Text("🎧 IELTS Listening", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Imtihonda audio faqat BIR MARTA eshittiriladi. Avval savollarni oʻqib chiqing, " +
                    "keyin tinglash davomida javob yozing. Imloga eʼtibor bering — xato yozilgan javob notoʻgʻri hisoblanadi.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Part 1 — kundalik suhbat · Part 2 — monolog · Part 3 — akademik muhokama · Part 4 — maʼruza",
                style = MaterialTheme.typography.bodySmall,
            )
            for (s in repo.sections) {
                val rec = history[s.id]
                Card(onClick = { onOpen(s) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Part ${s.part}: ${s.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${s.level} · ${s.questions.size} savol", style = MaterialTheme.typography.bodySmall)
                        if (rec != null) {
                            Text(
                                "Eng yaxshi: ${rec.correct}/${rec.total} · Band ≈ ${IeltsBand.format(IeltsBand.listening(rec.correct, rec.total))}",
                                color = if (rec.ratio >= 0.75) Good else MaterialTheme.colorScheme.onSurface,
                            )
                        } else {
                            Text("Hali tinglanmagan", style = MaterialTheme.typography.bodySmall)
                        }
                        if (s.id == suggested) Text("⭐ Tavsiya etiladi", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

/**
 * Bitta Listening boʻlimi: audio (TTS, bir nechta ovoz), savollar, tekshirish va transkript.
 * Imtihon rejimida audio bir marta eshittiriladi; mashq rejimida qayta tinglash va tezlikni oʻzgartirish mumkin.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningScreen(section: ListeningSection, finishLabel: String, modifier: Modifier = Modifier, onFinished: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { ListeningRepository(context) }
    val session = remember(section.id) { ListeningSession(section) }
    val answers = remember(section.id) { mutableStateMapOf<Int, String>() }
    val player = remember { ListeningPlayer(context) }
    var ready by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var finishedOnce by remember { mutableStateOf(false) }
    var current by remember { mutableIntStateOf(0) }
    var examMode by remember { mutableStateOf(true) }
    var rate by remember { mutableFloatStateOf(1.0f) }
    var checked by remember { mutableStateOf(false) }
    var reward by remember { mutableStateOf<Reward?>(null) }
    val scroll = rememberScrollState()

    DisposableEffect(Unit) {
        player.setVoices(section.voices)
        player.onReady = { ready = true }
        player.onLine = { current = it }
        player.onFinished = {
            playing = false
            finishedOnce = true
            current = 0
        }
        if (player.ready) ready = true
        onDispose { player.shutdown() }
    }
    LaunchedEffect(checked) { if (checked) scroll.scrollTo(0) }

    val canPlay = ready && (!examMode || !finishedOnce || checked)
    val n = section.lines.size

    Column(modifier) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Part ${section.part}: ${section.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(section.context, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = examMode,
                        onClick = { if (!started) examMode = true },
                        enabled = !started || examMode,
                        label = { Text("Imtihon (1 marta)") },
                    )
                    FilterChip(
                        selected = !examMode,
                        onClick = { if (!started) { examMode = false } },
                        enabled = !started || !examMode,
                        label = { Text("Mashq") },
                    )
                }
                if (!examMode || checked) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (r in listOf(0.8f, 1.0f, 1.15f)) {
                            FilterChip(selected = rate == r, onClick = { rate = r }, label = { Text("${r}x") })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (playing) {
                                player.stop()
                                playing = false
                            } else {
                                started = true
                                playing = true
                                player.play(section.lines, current, if (examMode && !checked) 1.0f else rate)
                            }
                        },
                        enabled = playing || canPlay,
                    ) {
                        Text(
                            when {
                                !ready -> "Ovoz yuklanmoqda…"
                                playing -> "⏸ Pauza"
                                !started -> "▶ Tinglashni boshlash"
                                current > 0 -> "▶ Davom ettirish"
                                finishedOnce && !canPlay -> "Audio tugadi"
                                else -> "🔁 Qayta tinglash"
                            },
                        )
                    }
                    Text("${if (started) current + 1 else 0}/$n", style = MaterialTheme.typography.labelLarge)
                }
                LinearProgressIndicator(
                    progress = { if (finishedOnce && !playing) 1f else if (started) (current + 1f) / n else 0f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(scroll).padding(16.dp),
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
                            "Taxminiy IELTS Listening band: ${IeltsBand.format(IeltsBand.listening(correct, session.total))}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            if (examMode) "Imtihon rejimi (1 marta tinglash)" else "Mashq rejimi — imtihonda natija pastroq boʻlishi mumkin",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                RewardCard(reward)
                Button(onClick = onFinished, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(finishLabel) }
            } else {
                Text(section.instruction, fontWeight = FontWeight.Bold)
                Text(
                    if (section.limit == 1) "Har javobga BITTA soʻz va/yoki raqam yozing."
                    else "Har javobga koʻpi bilan ${section.limit} soʻz va/yoki raqam yozing.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            section.questions.forEachIndexed { i, q ->
                QuestionCard(
                    number = i + 1,
                    question = q,
                    headingOptions = emptyList(),
                    answer = answers[i],
                    checked = checked,
                    correct = checked && session.isCorrect(i),
                    onAnswer = { v ->
                        if (!checked) {
                            session.answer(i, v)
                            if (v.isBlank()) answers.remove(i) else answers[i] = v
                        }
                    },
                )
            }
            if (!checked) {
                val canCheck = finishedOnce || answers.size == session.total
                Button(
                    onClick = {
                        player.stop()
                        playing = false
                        checked = true
                        val c = session.correctCount
                        repo.record(section.id, c, session.total)
                        reward = GameStore(context).award(
                            Xp.quiz(c, session.total),
                            mapOf("listenings" to 1, "perfect_quiz" to if (c == session.total) 1 else 0),
                        )
                    },
                    enabled = canCheck,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Text(if (canCheck) "✅ Tekshirish" else "Audioni oxirigacha tinglang yoki barcha savollarga javob bering")
                }
            } else {
                Text("📝 Transkript", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Har bir gapni alohida tinglashingiz mumkin.", style = MaterialTheme.typography.bodySmall)
                section.lines.forEach { line ->
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(line.speaker, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(line.text, style = MaterialTheme.typography.bodyLarge)
                        }
                        TextButton(onClick = { player.speakLine(line, rate) }) { Text("🔊") }
                    }
                }
                Button(onClick = onFinished, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(finishLabel) }
            }
        }
    }
}
