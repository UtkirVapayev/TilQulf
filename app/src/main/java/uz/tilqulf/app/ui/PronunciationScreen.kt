package uz.tilqulf.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import uz.tilqulf.app.core.DiffResult
import uz.tilqulf.app.core.Dictation
import uz.tilqulf.app.core.MinimalPairQuiz
import uz.tilqulf.app.core.MinimalSet
import uz.tilqulf.app.core.PairKind
import uz.tilqulf.app.core.PairSpeakCheck
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.SpeakVerdict
import uz.tilqulf.app.core.PronScore
import uz.tilqulf.app.core.WordDiff
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.data.CourseRepository
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.PronRepository
import uz.tilqulf.app.data.WordRepository
import uz.tilqulf.app.lock.LockManager
import uz.tilqulf.app.speech.SpeechListener
import uz.tilqulf.app.speech.Speaker
import kotlin.random.Random

/** Talaffuz boʻlimi. Marshrut: null — menyu, "pairs:<id>", "shadow", "dictation". */
@Composable
fun PronunciationHost(modifier: Modifier, onExit: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { PronRepository(context) }
    val speaker = remember { Speaker(context) }
    val listener = remember { SpeechListener(context) }
    DisposableEffect(Unit) {
        onDispose {
            speaker.shutdown()
            listener.destroy()
        }
    }
    var route by rememberSaveable { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val back: () -> Unit = {
        route = null
        refresh++
    }
    val r = route
    when {
        r == null -> {
            BackHandler { onExit() }
            PronMenu(repo, refresh, modifier, onExit) { route = it }
        }
        r.startsWith("pairs:") -> {
            BackHandler { back() }
            val set = repo.set(r.removePrefix("pairs:"))
            if (set == null) Text("Topilmadi", modifier = modifier) else key(set.id) { PairsScreen(set, repo, speaker, listener, modifier, back) }
        }
        r == "shadow" -> {
            BackHandler { back() }
            ShadowScreen(repo, speaker, listener, modifier, back)
        }
        else -> {
            BackHandler { back() }
            DictationScreen(speaker, modifier, back)
        }
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    ScreenHeader(title, onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PronMenu(repo: PronRepository, refresh: Int, modifier: Modifier, onBack: () -> Unit, onOpen: (String) -> Unit) {
    Column(modifier) {
        TopBar("🗣️ Talaffuz", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val avg = remember(refresh) { repo.averageScore }
            if (avg != null) {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("🎯", style = MaterialTheme.typography.headlineMedium)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text("Talaffuz balingiz: $avg / 100", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Oxirgi ${repo.scores().size} ta urinish oʻrtachasi · ${PronScore.grade(avg)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Card(onClick = { onOpen("shadow") }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("🎙️ Shadowing", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Gapni tinglang va xuddi shunday ohangda takrorlang — ilova qaysi soʻzlar aniq eshitilganini koʻrsatadi.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Card(onClick = { onOpen("dictation") }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("✍️ Diktant", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Eshitgan gapingizni yozing — har bir soʻz tekshiriladi.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("👂 Minimal juftlar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Faqat bitta tovush bilan farq qiladigan soʻzlar. Oʻzbek tilida soʻzlashuvchilar uchun eng qiyin farqlar tanlangan.",
                style = MaterialTheme.typography.bodySmall,
            )
            for (s in repo.book.sets) {
                val best = remember(refresh, s.id) { repo.best(s.id) }
                Card(onClick = { onOpen("pairs:${s.id}") }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(s.sounds, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(if (best == null) "🆕" else "✅ $best%", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** Mikrofon ruxsati: berilmagan boʻlsa — soʻrash tugmasi. */
@Composable
private fun rememberMic(): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    return granted to { launcher.launch(Manifest.permission.RECORD_AUDIO) }
}

private fun award(context: android.content.Context, correct: Int, total: Int): Reward {
    LockManager.markCompleted(context)
    return GameStore(context).award(Xp.quiz(correct, total), mapOf("pron" to 1))
}

/** Qulf ekrani uchun: bitta minimal juftlar toʻplami — tushuntirish → eshitish testi → natija ([doneLabel]). */
@Composable
internal fun LockPron(set: MinimalSet, doneLabel: String, modifier: Modifier, onDone: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { PronRepository(context) }
    val speaker = remember { Speaker(context) }
    val listener = remember { SpeechListener(context) }
    DisposableEffect(Unit) {
        onDispose {
            speaker.shutdown()
            listener.destroy()
        }
    }
    PairsScreen(set, repo, speaker, listener, modifier, onDone, lockLabel = doneLabel)
}

/** Qulfda nechta gap shadowing qilinishi kerak. */
internal const val SHADOW_LOCK_LINES = 5

/** Qulf ekrani uchun shadowing: [SHADOW_LOCK_LINES] ta gapni takrorlagach [doneLabel] tugmasi ochiladi. */
@Composable
internal fun LockShadow(doneLabel: String, modifier: Modifier, onDone: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { PronRepository(context) }
    val speaker = remember { Speaker(context) }
    val listener = remember { SpeechListener(context) }
    DisposableEffect(Unit) {
        onDispose {
            speaker.shutdown()
            listener.destroy()
        }
    }
    ShadowScreen(repo, speaker, listener, modifier, onDone, lockLabel = doneLabel)
}

/** Qulf ekrani uchun diktant: barcha gaplar yozilgach [doneLabel] tugmasi. */
@Composable
internal fun LockDictation(doneLabel: String, modifier: Modifier, onDone: () -> Unit) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    DictationScreen(speaker, modifier, onDone, lockLabel = doneLabel)
}

@Composable
private fun LockTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PairsScreen(
    set: MinimalSet,
    repo: PronRepository,
    speaker: Speaker,
    listener: SpeechListener,
    modifier: Modifier,
    onBack: () -> Unit,
    lockLabel: String? = null,
) {
    val context = LocalContext.current
    var stage by remember { mutableIntStateOf(0) } // 0 — tushuntirish, 1 — eshitish testi, 2 — natija, 3 — gapirish
    val questions = remember { MinimalPairQuiz.questions(set, Random(System.nanoTime())) }
    var index by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<String?>(null) }
    var reward by remember { mutableStateOf<Reward?>(null) }
    Column(modifier) {
        if (lockLabel == null) {
            TopBar("👂 ${set.title}", onBack)
        } else {
            Text("👂 ${set.title}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (stage) {
                0 -> {
                    Text(set.sounds, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (t in set.tips) Text("• $t")
                        }
                    }
                    Text("Juftlarni tinglang (bosing):", style = MaterialTheme.typography.titleSmall)
                    for ((a, b) in set.pairs) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { speaker.speak(a, slow = true) }, modifier = Modifier.weight(1f)) { Text("🔊 $a") }
                            OutlinedButton(onClick = { speaker.speak(b, slow = true) }, modifier = Modifier.weight(1f)) { Text("🔊 $b") }
                        }
                    }
                    Button(onClick = { stage = 1 }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("▶ Eshitish testi (${questions.size} savol)") }
                    if (lockLabel == null) {
                        OutlinedButton(onClick = { stage = 3 }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("🎤 Gapirish mashqi") }
                    }
                }
                1 -> {
                    val q = questions[index]
                    val play = { speaker.speak(q.play.joinToString(". ")) }
                    LaunchedEffect(index) { play() }
                    LinearProgressIndicator(progress = { index.toFloat() / questions.size }, modifier = Modifier.fillMaxWidth())
                    Text(
                        if (q.kind == PairKind.WHICH) "Qaysi soʻz aytildi?" else "Ikki soʻz bir xilmi yoki har xil?",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(onClick = play, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) { Text("🔊 Yana tinglash", style = MaterialTheme.typography.titleLarge) }
                    TextButton(onClick = { speaker.speak(q.play.joinToString(". "), slow = true) }) { Text("🐢 Sekin") }
                    for (o in q.options) {
                        val p = picked
                        val colors = when {
                            p == null -> ButtonDefaults.outlinedButtonColors()
                            o == q.answer -> ButtonDefaults.outlinedButtonColors(containerColor = GoodColor.copy(alpha = 0.18f))
                            o == p -> ButtonDefaults.outlinedButtonColors(containerColor = BadColor.copy(alpha = 0.18f))
                            else -> ButtonDefaults.outlinedButtonColors()
                        }
                        OutlinedButton(
                            onClick = {
                                if (picked == null) {
                                    picked = o
                                    if (o == q.answer) correct++
                                }
                            },
                            colors = colors,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) { Text(o, style = MaterialTheme.typography.titleLarge) }
                    }
                    if (picked != null) {
                        Text(
                            (if (picked == q.answer) "✅ Toʻgʻri! " else "❌ ") + "Aytilgan: " + q.play.joinToString(" → "),
                            color = if (picked == q.answer) GoodColor else BadColor,
                            fontWeight = FontWeight.Bold,
                        )
                        Button(
                            onClick = {
                                picked = null
                                if (index + 1 < questions.size) {
                                    index++
                                } else {
                                    repo.record(set.id, correct * 100 / questions.size)
                                    reward = award(context, correct, questions.size)
                                    stage = 2
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        ) { Text("Davom etish →") }
                    }
                }
                2 -> {
                    Text("Natija: $correct / ${questions.size}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        if (correct * 100 / questions.size >= 85) "Ajoyib! Bu farqni yaxshi eshityapsiz." else "Bu farq hali qiyin — tushuntirishni qayta oʻqib, juftlarni yana tinglang.",
                    )
                    RewardCard(reward)
                    if (lockLabel != null) {
                        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(lockLabel) }
                    } else {
                        Button(onClick = { stage = 3 }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("🎤 Endi oʻzingiz ayting") }
                        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("🗣️ Talaffuz menyusi") }
                    }
                }
                else -> PairSpeaking(set, speaker, listener)
            }
        }
    }
}

@Composable
private fun PairSpeaking(set: MinimalSet, speaker: Speaker, listener: SpeechListener) {
    val (micOk, askMic) = rememberMic()
    var round by remember { mutableIntStateOf(0) }
    val target = remember(round) {
        val p = set.pairs[round % set.pairs.size]
        if (round % 2 == 0) p else p.second to p.first
    }
    var status by remember(round) { mutableStateOf<String?>(null) }
    var listening by remember(round) { mutableStateOf(false) }
    var hits by remember { mutableIntStateOf(0) }
    Text("Soʻzni aniq ayting. Telefon uni juftidagi soʻz bilan adashtirmasligi kerak.", style = MaterialTheme.typography.bodySmall)
    if (!listener.available) {
        Text("Bu telefonda nutqni tanish xizmati mavjud emas.")
        return
    }
    if (!micOk) {
        Button(onClick = askMic) { Text("🎤 Mikrofonga ruxsat berish") }
        return
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(target.first, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text("(“${target.second}” emas!)", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { speaker.speak(target.first, slow = true) }) { Text("🔊 Namuna") }
        }
    }
    Button(
        onClick = {
            listening = true
            status = "🎙️ Gapiring…"
            listener.listen(
                onText = { c ->
                    listening = false
                    status = when (PairSpeakCheck.verdict(c, target.first, target.second)) {
                        SpeakVerdict.CORRECT -> { hits++; "✅ Aniq! Telefon “${target.first}” deb tanidi." }
                        SpeakVerdict.OTHER_WORD -> "❌ “${target.second}” deb eshitildi. Maslahatni eslang va qayta urinib koʻring."
                        SpeakVerdict.UNCLEAR -> "🤔 Eshitildi: “${c.firstOrNull() ?: "—"}”. Qayta urinib koʻring."
                    }
                },
                onFail = { listening = false; status = it },
            )
        },
        enabled = !listening,
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
    ) { Text(if (listening) "Tinglanyapti…" else "🎤 Aytish", style = MaterialTheme.typography.titleLarge) }
    status?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { round++ }) { Text("Keyingi soʻz →") }
        Text("✅ $hits", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 10.dp))
    }
}

/** Talaffuz bahosi: katta foiz, baho va soʻzlar (yashil — aniq, qizil — aniq eshitilmadi). */
@Composable
internal fun PronScoreView(r: PronScore.Result) {
    val color = when {
        r.percent >= 75 -> GoodColor
        r.percent >= 55 -> Brand.Amber
        else -> BadColor
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🎯 ${r.percent}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = color)
                Text(" / 100  ", style = MaterialTheme.typography.titleMedium)
                Text(r.grade, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(progress = { r.percent / 100f }, color = color, modifier = Modifier.fillMaxWidth())
            DiffView(r.diff)
            Text("Eshitildi: “${r.heard}”", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiffView(d: DiffResult) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (t in d.tokens) {
            Text(
                t.word,
                color = if (t.ok) GoodColor else BadColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShadowScreen(repo: PronRepository, speaker: Speaker, listener: SpeechListener, modifier: Modifier, onBack: () -> Unit, lockLabel: String? = null) {
    val context = LocalContext.current
    val levels = remember { repo.book.shadows.map { it.level }.distinct() }
    var level by rememberSaveable {
        mutableStateOf(CourseRepository(context).currentLevel().let { l -> if (l in levels) l else levels.first() })
    }
    val lines = remember(level) { repo.book.shadows.filter { it.level == level }.shuffled() }
    var index by remember(level) { mutableIntStateOf(0) }
    var result by remember(level, index) { mutableStateOf<PronScore.Result?>(null) }
    var status by remember(level, index) { mutableStateOf<String?>(null) }
    var listening by remember { mutableStateOf(false) }
    var scores by remember(level) { mutableStateOf(listOf<Float>()) }
    var reward by remember(level) { mutableStateOf<Reward?>(null) }
    val (micOk, askMic) = rememberMic()
    val line = lines[index % lines.size]
    Column(modifier) {
        if (lockLabel == null) TopBar("🎙️ Shadowing", onBack) else LockTitle("🎙️ Shadowing")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (l in levels) FilterChip(selected = l == level, onClick = { level = l }, label = { Text(l) })
            }
            Text(
                "1) Tinglang  2) Ovoz chiqarib, xuddi shu ohang va tezlikda takrorlang  3) Natijani koʻring. Soʻzlarni alohida emas, bir oqimda ayting.",
                style = MaterialTheme.typography.bodySmall,
            )
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(line.en, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(line.uz, style = MaterialTheme.typography.bodyMedium)
                    Row {
                        TextButton(onClick = { speaker.speak(line.en) }) { Text("🔊 Tinglash") }
                        TextButton(onClick = { speaker.speak(line.en, slow = true) }) { Text("🐢 Sekin") }
                    }
                }
            }
            when {
                !listener.available -> Text("Bu telefonda nutqni tanish xizmati mavjud emas — gapni tinglab, ovoz chiqarib takrorlang.")
                !micOk -> Button(onClick = askMic) { Text("🎤 Mikrofonga ruxsat berish") }
                else -> Button(
                    onClick = {
                        listening = true
                        status = "🎙️ Gapiring…"
                        listener.listen(
                            onText = { c ->
                                listening = false
                                val d = PronScore.score(line.en, c, listener.lastConfidences)
                                result = d
                                status = null
                                if (d != null) {
                                    scores = scores + d.percent / 100f
                                    repo.addScore(d.percent)
                                }
                            },
                            onFail = { listening = false; status = it },
                        )
                    },
                    enabled = !listening,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                ) { Text(if (listening) "Tinglanyapti…" else "🎤 Takrorlash", style = MaterialTheme.typography.titleLarge) }
            }
            status?.let { Text(it) }
            result?.let { d ->
                PronScoreView(d)
                Text("Qizil soʻzlar aniq eshitilmadi — ularni sekin tinglab, qayta urinib koʻring.", style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    index++
                    if (scores.size == 5 && reward == null) {
                        val good = scores.count { it >= 0.7f }
                        reward = award(context, good, scores.size)
                    }
                }) { Text("Keyingi gap →") }
                Text("Urinishlar: ${scores.size}", modifier = Modifier.padding(top = 10.dp))
            }
            reward?.let { RewardCard(it) }
            if (lockLabel != null) {
                // Nutqni tanish boʻlmasa (xizmat yoʻq / mikrofon ruxsati yoʻq) — gaplarni tinglab oʻtish yetarli.
                val canCheck = listener.available && micOk
                val progress = if (canCheck) scores.size else index
                if (progress >= SHADOW_LOCK_LINES) {
                    Button(
                        onClick = {
                            if (reward == null) reward = award(context, scores.count { it >= 0.7f }, scores.size.coerceAtLeast(1))
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(lockLabel) }
                } else {
                    Text(
                        if (canCheck) "Qulfni ochish uchun $SHADOW_LOCK_LINES ta gapni takrorlang: $progress/$SHADOW_LOCK_LINES"
                        else "Qulfni ochish uchun $SHADOW_LOCK_LINES ta gapni tinglab, ovoz chiqarib takrorlang: $progress/$SHADOW_LOCK_LINES",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DictationScreen(speaker: Speaker, modifier: Modifier, onBack: () -> Unit, lockLabel: String? = null) {
    val context = LocalContext.current
    val items = remember {
        Dictation.pick(WordRepository(context).words, CourseRepository(context).currentLevel(), Random(System.nanoTime()))
    }
    var index by remember { mutableIntStateOf(0) }
    var text by remember(index) { mutableStateOf("") }
    var result by remember(index) { mutableStateOf<DiffResult?>(null) }
    var total by remember { mutableIntStateOf(0) }
    var good by remember { mutableIntStateOf(0) }
    var reward by remember { mutableStateOf<Reward?>(null) }
    val done = index >= items.size
    Column(modifier) {
        if (lockLabel == null) TopBar("✍️ Diktant", onBack) else LockTitle("✍️ Diktant")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (items.isEmpty()) {
                Text("Gaplar topilmadi.")
                if (lockLabel != null) Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(lockLabel) }
                return@Column
            }
            if (done) {
                Text("Diktant tugadi: ${total}% oʻrtacha aniqlik", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                RewardCard(reward)
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(lockLabel ?: "🗣️ Talaffuz menyusi") }
                return@Column
            }
            val w = items[index]
            LaunchedEffect(index) { speaker.speak(w.exampleEn) }
            LinearProgressIndicator(progress = { index.toFloat() / items.size }, modifier = Modifier.fillMaxWidth())
            Text("Gap ${index + 1} / ${items.size}: tinglang va yozing", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { speaker.speak(w.exampleEn) }) { Text("🔊 Tinglash") }
                OutlinedButton(onClick = { speaker.speak(w.exampleEn, slow = true) }) { Text("🐢 Sekin") }
            }
            OutlinedTextField(
                value = text,
                onValueChange = { if (result == null) text = it },
                label = { Text("Eshitganingizni yozing") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            val r = result
            if (r == null) {
                Button(
                    onClick = {
                        val d = WordDiff.compare(w.exampleEn, text)
                        result = d
                        total += (d.score * 100).toInt()
                        if (d.score >= 0.8f) good++
                    },
                    enabled = text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text("Tekshirish") }
            } else {
                Text("Aniqlik: ${(r.score * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DiffView(r)
                Text(w.exampleUz, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Start)
                Button(
                    onClick = {
                        if (index + 1 >= items.size) {
                            total /= items.size
                            reward = award(context, good, items.size)
                        }
                        index++
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(if (index + 1 >= items.size) "Yakunlash" else "Keyingi gap →") }
            }
        }
    }
}
