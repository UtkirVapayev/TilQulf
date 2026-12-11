package uz.tilqulf.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uz.tilqulf.app.ai.ClaudeGrader
import uz.tilqulf.app.ai.GradingException
import uz.tilqulf.app.ai.SpeakingAttempt
import uz.tilqulf.app.core.IeltsBand
import uz.tilqulf.app.core.SpeakingSet
import uz.tilqulf.app.core.SpokenAnswer
import uz.tilqulf.app.data.AiJobs
import uz.tilqulf.app.data.AiRepository
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.speech.ContinuousListener
import uz.tilqulf.app.speech.Speaker

/** Speaking boʻlimi: roʻyxat → imtihon (Part 1–3) → AI natijasi; oldingi natijalar. */
@Composable
fun SpeakingHost(modifier: Modifier = Modifier, onExit: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { AiRepository(context) }
    var setId by remember { mutableStateOf<String?>(null) }
    var viewing by remember { mutableStateOf<SpeakingAttempt?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var fresh by remember { mutableStateOf<Reward?>(null) }
    fun back() {
        if (viewing != null) {
            viewing = null
            fresh = null
        } else if (setId != null) {
            setId = null
            refresh++
        } else {
            onExit()
        }
    }
    BackHandler { back() }
    val shown = viewing
    val set = repo.speakingSets.firstOrNull { it.id == (shown?.setId ?: setId) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = { back() }) { Text("← Orqaga") }
            Text("🎤 IELTS Speaking", style = MaterialTheme.typography.titleMedium)
        }
        when {
            shown != null && set != null -> SpeakingFeedbackView(set, shown, fresh, Modifier.weight(1f))
            set != null -> SpeakingExam(set, repo, Modifier.weight(1f)) { a, r -> fresh = r; viewing = a }
            else -> SpeakingList(repo, refresh, Modifier.weight(1f), onOpen = { setId = it.id }, onView = { viewing = it })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpeakingList(
    repo: AiRepository,
    refresh: Int,
    modifier: Modifier,
    onOpen: (SpeakingSet) -> Unit,
    onView: (SpeakingAttempt) -> Unit,
) {
    val context = LocalContext.current
    val history = remember(refresh) { repo.speakingHistory() }
    val hasKey = remember { AppSettings(context).apiKey.isNotBlank() }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!hasKey) NoKeyCard()
        Text(
            "Imtihondagidek: Part 1 (qisqa savollar), Part 2 (1 daqiqa tayyorgarlik, 1–2 daqiqa nutq), Part 3 (muhokama). " +
                "Savollarni “imtihonchi” ovoz bilan beradi, javobingiz matnga aylantiriladi va Claude uni baholaydi. " +
                "Talaffuz matndan baholanmaydi. Bitta baholash taxminan $0.10–0.20 turadi. Tinch joyda, telefonni yaqin tutib gapiring.",
            style = MaterialTheme.typography.bodyMedium,
        )
        for (s in repo.speakingSets) {
            val best = history.filter { it.setId == s.id }.maxOfOrNull { it.feedback.overallBand }
            Card(onClick = { onOpen(s) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    if (best != null) Text("Band ${IeltsBand.format(best)}", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (history.isNotEmpty()) {
            Text("Oldingi natijalar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            for (a in history) {
                val title = repo.speakingSets.firstOrNull { it.id == a.setId }?.title ?: a.setId
                Card(onClick = { onView(a) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(title)
                            Text(dateText(a.at), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(IeltsBand.format(a.feedback.overallBand), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

private data class Step(val part: Int, val question: String)

private enum class Phase { PREP, READY, RECORDING, REVIEW }

@Composable
private fun SpeakingExam(set: SpeakingSet, repo: AiRepository, modifier: Modifier, onResult: (SpeakingAttempt, Reward) -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    val steps = remember(set.id) {
        set.part1.map { Step(1, it) } + Step(2, set.cue) + set.part3.map { Step(3, it) }
    }
    val speaker = remember { Speaker(context) }
    val listener = remember { ContinuousListener(context) }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { micGranted = it }
    val voice = micGranted && listener.available

    val answers = remember(set.id) { mutableStateListOf<SpokenAnswer>() }
    var index by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(Phase.READY) }
    var finalText by remember { mutableStateOf("") }
    var partial by remember { mutableStateOf("") }
    var seconds by remember { mutableIntStateOf(0) }
    var prepLeft by remember { mutableIntStateOf(60) }
    var listenError by remember { mutableStateOf<String?>(null) }
    var grading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        listener.onUpdate = { f, p ->
            finalText = f
            partial = p
        }
        listener.onFail = { msg ->
            listenError = msg
            if (phase == Phase.RECORDING) phase = Phase.REVIEW
        }
        onDispose {
            listener.destroy()
            speaker.shutdown()
        }
    }

    val finished = index >= steps.size
    val step = steps.getOrNull(index)

    // Yangi savolga oʻtilganda imtihonchi savolni oʻqiydi.
    LaunchedEffect(index) {
        if (step == null) return@LaunchedEffect
        finalText = ""
        partial = ""
        seconds = 0
        listenError = null
        if (step.part == 2) {
            phase = Phase.PREP
            prepLeft = 60
            speaker.speak(
                "Now I'm going to give you a topic, and I'd like you to talk about it for one to two minutes. " +
                    "You have one minute to prepare. " + step.question,
            )
        } else {
            phase = Phase.READY
            speaker.speak(step.question)
        }
    }
    LaunchedEffect(index, phase) {
        if (phase == Phase.PREP) {
            while (prepLeft > 0 && phase == Phase.PREP) {
                delay(1000)
                prepLeft--
            }
            if (phase == Phase.PREP) phase = Phase.READY
        }
        if (phase == Phase.RECORDING) {
            while (phase == Phase.RECORDING) {
                delay(1000)
                seconds++
                if (step?.part == 2 && seconds >= 120) {
                    listener.stop()
                    phase = Phase.REVIEW
                }
            }
        }
    }

    fun startRecording() {
        speaker.stop()
        listenError = null
        seconds = 0
        finalText = ""
        partial = ""
        phase = Phase.RECORDING
        if (voice) listener.start()
    }

    fun stopRecording() {
        if (voice) listener.stop()
        phase = Phase.REVIEW
    }

    fun next() {
        val s = step ?: return
        val text = (finalText + " " + partial).trim()
        answers += SpokenAnswer(s.part, if (s.part == 2) set.cueCard() else s.question, text, seconds)
        index++
    }

    Column(modifier) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(set.title, fontWeight = FontWeight.Bold)
                Text(
                    if (finished) "Imtihon tugadi" else "Part ${step!!.part} · savol ${index + 1}/${steps.size}",
                    style = MaterialTheme.typography.bodySmall,
                )
                LinearProgressIndicator(
                    progress = { index.toFloat() / steps.size },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!micGranted) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Ovozli javob uchun mikrofon ruxsati kerak. Ruxsatsiz javoblarni yozib kiritishingiz mumkin.")
                        Button(onClick = { permLauncher.launch(Manifest.permission.RECORD_AUDIO) }) { Text("🎤 Ruxsat berish") }
                    }
                }
            } else if (!listener.available) {
                Text("Bu telefonda nutqni tanish xizmati topilmadi — javoblarni yozib kiriting.", color = Bad)
            }
            if (!finished && step != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Imtihonchi:", style = MaterialTheme.typography.labelMedium)
                        Text(
                            if (step.part == 2) set.cueCard() else step.question,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        TextButton(onClick = { speaker.speak(step.question) }) { Text("🔊 Savolni qayta eshitish") }
                    }
                }
                Text(
                    when (step.part) {
                        1 -> "Tavsiya: 2–4 gap (15–30 soniya). “Yes/No” bilan cheklanmang — sabab va misol qoʻshing."
                        2 -> "Tavsiya: 1.5–2 daqiqa. Kartadagi barcha bandlarni yoriting. 2:00 da avtomatik toʻxtaydi."
                        else -> "Tavsiya: 30–60 soniya. Fikr → sabab → misol → xulosa."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                when (phase) {
                    Phase.PREP -> {
                        Text("Tayyorgarlik: $prepLeft s", style = MaterialTheme.typography.headlineSmall)
                        Text("Qisqa reja tuzing: har bir band uchun 2–3 kalit soʻz.", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { startRecording() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text("Tayyorman — gapirishni boshlash")
                        }
                    }
                    Phase.READY -> Button(onClick = { startRecording() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(if (voice) "🎤 Javob berishni boshlash" else "✍️ Javob yozishni boshlash")
                    }
                    Phase.RECORDING -> {
                        Text("⏺ ${mmss(seconds)}", style = MaterialTheme.typography.headlineSmall, color = Bad)
                        if (voice) {
                            Text(
                                (finalText + " " + partial).trim().ifEmpty { "Gapiring…" },
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        } else {
                            OutlinedTextField(
                                value = finalText,
                                onValueChange = { finalText = it },
                                minLines = 4,
                                label = { Text("Javobingiz") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Button(onClick = { stopRecording() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text("⏹ Tugatdim")
                        }
                    }
                    Phase.REVIEW -> {
                        listenError?.let { ErrorCard(it) }
                        Text("Javobingiz (${mmss(seconds)}):", style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(
                            value = (finalText + " " + partial).trim(),
                            onValueChange = {
                                finalText = it
                                partial = ""
                            },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Faqat telefon notoʻgʻri eshitgan soʻzlarni tuzating — grammatikani oʻzgartirmang, aks holda baho haqqoniy boʻlmaydi.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { startRecording() }, modifier = Modifier.weight(1f)) { Text("🔁 Qaytadan") }
                            Button(onClick = { next() }, modifier = Modifier.weight(1f)) {
                                Text(if (index == steps.lastIndex) "Yakunlash" else "Keyingi →")
                            }
                        }
                    }
                }
            } else {
                Text("Barcha savollarga javob berdingiz 🎉", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                val total = answers.sumOf { it.seconds }
                Text("Javoblar: ${answers.size} · umumiy nutq: ${mmss(total)} · soʻzlar: ${answers.sumOf { it.words }}")
                error?.let { ErrorCard(it) }
                if (grading) {
                    GradingCard()
                } else {
                    Button(
                        onClick = {
                            val key = settings.apiKey
                            if (key.isBlank()) {
                                error = "Avval “Jadval” boʻlimida Claude API kalitini kiriting."
                            } else {
                                error = null
                                grading = true
                                val list = answers.toList()
                                AiJobs.scope.launch {
                                    val result = runCatching {
                                        val g = ClaudeGrader(key)
                                        try {
                                            g.gradeSpeaking(set, list)
                                        } finally {
                                            g.close()
                                        }
                                    }
                                    result.onSuccess { fb ->
                                        val a = SpeakingAttempt(set.id, System.currentTimeMillis(), list, fb)
                                        repo.saveSpeaking(a)
                                        val r = GameStore(context).award(Xp.SPEAKING, mapOf("speakings" to 1))
                                        withContext(Dispatchers.Main) {
                                            grading = false
                                            onResult(a, r)
                                        }
                                    }
                                    result.onFailure { e ->
                                        withContext(Dispatchers.Main) {
                                            grading = false
                                            error = (e as? GradingException)?.message ?: "Kutilmagan xatolik: ${e.message}"
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text("🤖 Claude bilan baholash") }
                }
            }
        }
    }
}

@Composable
private fun SpeakingFeedbackView(set: SpeakingSet, a: SpeakingAttempt, reward: Reward?, modifier: Modifier) {
    val fb = a.feedback
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(set.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        RewardCard(reward)
        BandHeader(
            fb.overallBand,
            "${dateText(a.at)} · 3 mezon boʻyicha (talaffuz matndan baholanmaydi). AI bahosi — taxminiy, rasmiy natija emas.",
        )
        Text(fb.summary, style = MaterialTheme.typography.bodyLarge)
        CriteriaCards(fb.criteria)
        BulletSection("👍 Kuchli tomonlar", fb.strengths)
        BulletSection("🎯 Bandni oshirish uchun", fb.improvements)
        CorrectionsSection("✏️ Tuzatishlar", fb.corrections)
        if (fb.betterAnswers.isNotEmpty()) {
            Text("⭐ Band 8–9 darajadagi javoblar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            for (b in fb.betterAnswers) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(b.question, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(b.improvedAnswer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        ExpandableText(
            "📝 Sizning javoblaringiz",
            a.answers.joinToString("\n\n") { "Part ${it.part} — ${it.question}\n(${it.seconds} s, ${it.wpm} soʻz/daq) ${it.transcript}" },
        )
    }
}
