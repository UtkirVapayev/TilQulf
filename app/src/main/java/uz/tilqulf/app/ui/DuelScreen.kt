package uz.tilqulf.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import uz.tilqulf.app.core.Course
import uz.tilqulf.app.core.Duel
import uz.tilqulf.app.core.DuelMatch
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.CourseRepository
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.WordRepository
import uz.tilqulf.app.speech.Speaker

/** ⚔️ Duel: bir telefonda ikki kishi navbat bilan bir xil 10 savolga javob beradi. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DuelHost(modifier: Modifier, onExit: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    val words = remember { WordRepository(context).words }
    var p1 by remember { mutableStateOf(settings.userName.ifBlank { "1-oʻyinchi" }) }
    var p2 by remember { mutableStateOf("2-oʻyinchi") }
    var level by remember { mutableStateOf(CourseRepository(context).currentLevel().let { if (it == "PRE") "A1" else it }) }
    var match by remember { mutableStateOf<DuelMatch?>(null) }
    var round by remember { mutableIntStateOf(0) }
    BackHandler { if (match != null) match = null else onExit() }

    Column(modifier) {
        ScreenHeader("⚔️ Duel", onBack = { if (match != null) match = null else onExit() })
        val m = match
        if (m == null) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroCard(Brand.warmGradient) {
                    Text("Doʻstingiz bilan bellashing!", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Ikkalangiz navbat bilan bir xil ${Duel.QUESTIONS} ta savolga javob berasiz. Toʻgʻri javob — 100 ball, tez javob — yana 50 gacha bonus.",
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
                OutlinedTextField(p1, { p1 = it.take(20) }, label = { Text("1-oʻyinchi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(p2, { p2 = it.take(20) }, label = { Text("2-oʻyinchi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Daraja", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (lv in Course.levels.map { it.code }.filter { it != "PRE" }) {
                        FilterChip(selected = level == lv, onClick = { level = lv }, label = { Text(lv) })
                    }
                }
                Button(
                    onClick = {
                        round++
                        match = DuelMatch(listOf(p1.ifBlank { "1-oʻyinchi" }, p2.ifBlank { "2-oʻyinchi" }), Duel.questions(level, words))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text("⚔️ Boshlash") }
            }
        } else {
            androidx.compose.runtime.key(round) {
                DuelPlay(m, Modifier.weight(1f), onRematch = {
                    round++
                    match = DuelMatch(m.names.reversed(), Duel.questions(level, words))
                }, onExit = { match = null })
            }
        }
    }
}

@Composable
private fun DuelPlay(m: DuelMatch, modifier: Modifier, onRematch: () -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var tick by remember { mutableIntStateOf(0) }
    var ready by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<String?>(null) }
    var left by remember { mutableFloatStateOf(1f) }
    var answerMs by remember { mutableStateOf(0L) }
    var saved by remember { mutableStateOf(false) }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tick < 0) return@Column
        when {
            m.finished -> {
                LaunchedEffect(Unit) {
                    if (!saved) {
                        saved = true
                        GameStore(context).award(15, mapOf("duels" to 1))
                    }
                }
                val w = m.winner
                HeroCard(Brand.gradient) {
                    Text(if (w == null) "🤝 Durang!" else "🏆 ${m.names[w]} gʻolib!", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    m.names.forEachIndexed { i, n ->
                        Text("$n: ${m.score(i)} ball · ✅ ${m.correct(i)}/${m.questions.size}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Button(onClick = onRematch, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("🔁 Revansh (navbat almashadi)") }
                OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Chiqish") }
            }
            m.turnOver || !ready -> {
                if (m.turnOver) {
                    LaunchedEffect(m.player) { m.nextPlayer(); ready = false; tick++ }
                }
                val name = m.names.getOrNull(if (m.turnOver) m.player + 1 else m.player) ?: ""
                Text("📱 Telefonni $name ga bering", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                if (m.player > 0 || m.turnOver) {
                    Text("${m.names[0]} javob berib boʻldi — natija oxirida koʻrinadi 🤫", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Text("Har savolga ${Duel.SECONDS} soniya. Tayyormisiz?", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Button(onClick = { ready = true; tick++ }, enabled = !m.turnOver, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("✅ Tayyorman") }
            }
            else -> {
                val q = m.current ?: return@Column
                val startedAt = remember(m.player, m.index) { System.currentTimeMillis() }
                LaunchedEffect(m.player, m.index) {
                    picked = null
                    left = 1f
                    while (picked == null) {
                        val el = System.currentTimeMillis() - startedAt
                        left = 1f - el / (Duel.SECONDS * 1000f)
                        if (left <= 0f) {
                            m.timeout(); tick++
                            break
                        }
                        delay(100)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${m.names[m.player]} · ${m.index + 1}/${m.questions.size}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("⭐ ${m.score(m.player)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(progress = { left.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(q.word.en, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        androidx.compose.material3.TextButton(onClick = { speaker.speak(q.word.en) }) { Text("🔊") }
                    }
                }
                q.options.forEach { opt ->
                    val chosen = picked
                    OutlinedButton(
                        onClick = {
                            if (picked == null) {
                                answerMs = System.currentTimeMillis() - startedAt
                                picked = opt
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        Text(
                            when {
                                chosen == null -> opt
                                opt == q.correct -> "✅ $opt"
                                opt == chosen -> "❌ $opt"
                                else -> opt
                            },
                        )
                    }
                }
                val p = picked
                if (p != null) {
                    LaunchedEffect(p) {
                        delay(700)
                        m.answer(p, answerMs)
                        tick++
                    }
                }
            }
        }
    }
}
