package uz.tilqulf.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import uz.tilqulf.app.core.BuildPuzzle
import uz.tilqulf.app.core.ChoiceStream
import uz.tilqulf.app.core.GamePool
import uz.tilqulf.app.core.MatchRound
import uz.tilqulf.app.core.MiniGame
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.ScoreKeeper
import uz.tilqulf.app.core.TrueFalseGen
import uz.tilqulf.app.core.Word
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.core.game
import uz.tilqulf.app.data.CourseRepository
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.GrammarRepository
import uz.tilqulf.app.data.MiniGameStore
import uz.tilqulf.app.data.WordRepository
import uz.tilqulf.app.speech.Speaker
import kotlin.random.Random

private data class GameResult(
    val game: MiniGame,
    val score: Int,
    val correct: Int,
    val wrong: Int,
    val bestCombo: Int,
    val record: Boolean,
    val reward: Reward,
)

/** Mini oʻyinlar boʻlimi: roʻyxat → oʻyin → natija. */
@Composable
fun GamesHost(modifier: Modifier, onExit: () -> Unit) {
    val context = LocalContext.current
    val store = remember { MiniGameStore(context) }
    var game by remember { mutableStateOf<MiniGame?>(null) }
    var result by remember { mutableStateOf<GameResult?>(null) }
    var round by remember { mutableIntStateOf(0) }
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }

    val g = game
    val r = result
    when {
        r != null -> {
            BackHandler { result = null; game = null }
            GameResultView(r, modifier, onAgain = { result = null; round++ }, onList = { result = null; game = null })
        }
        g != null -> {
            BackHandler { game = null }
            key(g, round) {
                GamePlay(g, speaker, modifier, onQuit = { game = null }) { s ->
                    val rec = store.record(g, s.score)
                    val reward = GameStore(context).award(
                        Xp.game(s.correct),
                        mapOf("games" to 1),
                        mapOf("best_combo" to s.bestCombo),
                    )
                    result = GameResult(g, s.score, s.correct, s.wrong, s.bestCombo, rec, reward)
                }
            }
        }
        else -> {
            BackHandler { onExit() }
            GameList(store, modifier, onExit) { game = it; round++ }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameList(store: MiniGameStore, modifier: Modifier, onBack: () -> Unit, onPlay: (MiniGame) -> Unit) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = onBack) { Text("← Orqaga") }
            Text("🎮 Mini oʻyinlar", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Oʻyinlar siz oʻrgangan soʻz va grammatikadan tuziladi (yetmasa — darajangizdagi soʻzlardan). " +
                    "Ketma-ket toʻgʻri javoblar kombo bonus beradi.",
                style = MaterialTheme.typography.bodySmall,
            )
            for (g in MiniGame.entries) {
                Card(onClick = { onPlay(g) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(g.emoji, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(end = 12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(g.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(g.description, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "⏱ ${g.seconds} s · 🏆 rekord: ${store.best(g)} · oʻynalgan: ${store.plays(g)}",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GamePlay(game: MiniGame, speaker: Speaker, modifier: Modifier, onQuit: () -> Unit, onFinish: (ScoreKeeper) -> Unit) {
    val context = LocalContext.current
    val random = remember { Random(System.nanoTime()) }
    val pool = remember {
        val wr = WordRepository(context)
        val course = CourseRepository(context)
        val next = course.progress().next
        val level = next?.let { n -> course.units.firstOrNull { u -> u.lessons.any { it.id == n.id } }?.level } ?: "C1"
        GamePool.words(wr.words, wr.states().keys, level, random)
    }
    val score = remember { ScoreKeeper() }
    var tick by remember { mutableIntStateOf(0) } // ScoreKeeper oʻzgarganda qayta chizish uchun
    var left by remember { mutableIntStateOf(game.seconds) }
    var finished by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1000)
            left--
        }
        if (!finished) {
            finished = true
            onFinish(score)
        }
    }
    val onHit: () -> Unit = { score.hit(); tick++ }
    val onMiss: () -> Unit = { score.miss(); tick++ }

    Column(modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = onQuit) { Text("✕") }
            Text("${game.emoji} ${game.title}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("⏱ $left", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (left <= 10) BadColor else MaterialTheme.colorScheme.onSurface)
        }
        LinearProgressIndicator(
            progress = { left.toFloat() / game.seconds },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text("Ball: ${if (tick >= 0) score.score else 0}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (score.combo >= 2) Text("🔥 x${score.combo}", style = MaterialTheme.typography.titleLarge, color = GoodColor)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (game) {
                MiniGame.MATCH -> MatchGame(pool, random, onHit, onMiss)
                MiniGame.SPEED -> ChoiceGame(pool, random, speaker, listen = false, onHit, onMiss)
                MiniGame.LISTEN -> ChoiceGame(pool, random, speaker, listen = true, onHit, onMiss)
                MiniGame.BUILD -> BuildGame(pool, random, speaker, onHit, onMiss)
                MiniGame.TRUE_FALSE -> TrueFalseGame(random, speaker, onHit, onMiss)
            }
        }
    }
}

@Composable
private fun Feedback(text: String?, ok: Boolean) {
    Text(
        text ?: " ",
        color = if (ok) GoodColor else BadColor,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun ChoiceGame(pool: List<Word>, random: Random, speaker: Speaker, listen: Boolean, onHit: () -> Unit, onMiss: () -> Unit) {
    val stream = remember { ChoiceStream(pool, random) }
    var q by remember { mutableStateOf(stream.next()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(true) }
    LaunchedEffect(q) { if (listen) speaker.speak(q.word.en) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (listen) {
                Text("👂", style = MaterialTheme.typography.displaySmall)
                TextButton(onClick = { speaker.speak(q.word.en, slow = true) }) { Text("🔊 Yana tinglash") }
            } else {
                Text(q.word.en, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
    for (o in q.options) {
        OutlinedButton(
            onClick = {
                if (o == q.answer) {
                    onHit()
                    ok = true
                    feedback = "✅ ${q.word.en} = ${q.answer}"
                } else {
                    onMiss()
                    ok = false
                    feedback = "❌ ${q.word.en} = ${q.answer}"
                }
                q = stream.next()
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text(o, textAlign = TextAlign.Center) }
    }
    Feedback(feedback, ok)
}

@Composable
private fun MatchGame(pool: List<Word>, random: Random, onHit: () -> Unit, onMiss: () -> Unit) {
    var offset by remember { mutableIntStateOf(0) }
    val round = remember(offset) {
        val from = offset % maxOf(1, pool.size)
        MatchRound((pool.drop(from) + pool.take(from)), random)
    }
    var selected by remember(offset) { mutableStateOf<String?>(null) }
    var version by remember(offset) { mutableIntStateOf(0) }
    var wrongPair by remember(offset) { mutableStateOf<String?>(null) }
    Text("Avval inglizcha soʻzni, keyin uning tarjimasini bosing.", style = MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (w in round.left) {
                val done = w.id in round.matched
                val sel = selected == w.id
                val colors = when {
                    done -> ButtonDefaults.outlinedButtonColors(containerColor = GoodColor.copy(alpha = 0.18f))
                    sel -> ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    else -> ButtonDefaults.outlinedButtonColors()
                }
                OutlinedButton(
                    onClick = { if (!done) selected = w.id },
                    enabled = !done,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(w.en, textAlign = TextAlign.Center) }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (w in round.right) {
                val done = w.id in round.matched
                val colors = when {
                    done -> ButtonDefaults.outlinedButtonColors(containerColor = GoodColor.copy(alpha = 0.18f))
                    wrongPair == w.id -> ButtonDefaults.outlinedButtonColors(containerColor = BadColor.copy(alpha = 0.18f))
                    else -> ButtonDefaults.outlinedButtonColors()
                }
                OutlinedButton(
                    onClick = {
                        val s = selected
                        if (s != null) {
                            if (round.tryMatch(s, w.id)) {
                                onHit()
                                wrongPair = null
                            } else {
                                onMiss()
                                wrongPair = w.id
                            }
                            selected = null
                            version++
                            if (round.isComplete) offset += round.pairs.size
                        }
                    },
                    enabled = !done,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(if (version >= 0) w.uz else "", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildGame(pool: List<Word>, random: Random, speaker: Speaker, onHit: () -> Unit, onMiss: () -> Unit) {
    val words = remember { pool.filter(BuildPuzzle::suitable).ifEmpty { pool.take(1) } }
    var index by remember { mutableIntStateOf(0) }
    val puzzle = remember(index) { BuildPuzzle.of(words[index % words.size], random) }
    var chosen by remember(index) { mutableStateOf(listOf<Int>()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(true) }

    fun next() {
        index++
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(puzzle.word.uz, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("${puzzle.target.length} ta harf", style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = { speaker.speak(puzzle.word.en) }) { Text("🔊 Yordam: tinglash") }
        }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
    ) {
        Text(
            chosen.joinToString(" ") { puzzle.tiles[it].uppercase() }.ifEmpty { "_ ".repeat(puzzle.target.length).trim() },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(14.dp),
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        puzzle.tiles.forEachIndexed { i, c ->
            val used = i in chosen
            Button(
                onClick = {
                    val now = if (used) chosen - i else chosen + i
                    chosen = now
                    if (now.size == puzzle.target.length) {
                        val word = now.joinToString("") { puzzle.tiles[it].toString() }
                        if (puzzle.check(word)) {
                            onHit()
                            ok = true
                            feedback = "✅ ${puzzle.word.en}"
                            speaker.speak(puzzle.word.en)
                            next()
                        } else {
                            onMiss()
                            ok = false
                            feedback = "❌ Qayta urinib koʻring"
                            chosen = emptyList()
                        }
                    }
                },
                colors = if (used) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant) else ButtonDefaults.buttonColors(),
                contentPadding = ButtonDefaults.TextButtonContentPadding,
                modifier = Modifier.size(52.dp),
            ) { Text(c.uppercase(), style = MaterialTheme.typography.titleLarge) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { chosen = emptyList() }) { Text("↺ Tozalash") }
        OutlinedButton(onClick = {
            onMiss()
            ok = false
            feedback = "⏭ Javob: ${puzzle.word.en}"
            next()
        }) { Text("⏭ Oʻtkazish") }
    }
    Feedback(feedback, ok)
}

@Composable
private fun TrueFalseGame(random: Random, speaker: Speaker, onHit: () -> Unit, onMiss: () -> Unit) {
    val context = LocalContext.current
    val rounds = remember { TrueFalseGen.rounds(GrammarRepository(context).lessons, random) }
    var index by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(true) }
    if (rounds.isEmpty()) {
        Text("Savollar topilmadi.")
        return
    }
    val r = rounds[index % rounds.size]
    Text("Gap toʻgʻrimi? (qavs ichidagi izoh — maʼno uchun)", style = MaterialTheme.typography.bodySmall)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(r.sentence, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(r.topic, style = MaterialTheme.typography.labelSmall)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (answer in listOf(true, false)) {
            Button(
                onClick = {
                    if (answer == r.isCorrect) {
                        onHit()
                        ok = true
                        feedback = "✅ Toʻgʻri topdingiz"
                        detail = if (r.isCorrect) null else "Toʻgʻrisi: ${r.correctSentence}"
                    } else {
                        onMiss()
                        ok = false
                        feedback = if (r.isCorrect) "❌ Bu gap toʻgʻri edi" else "❌ Bu gap xato edi"
                        detail = (if (r.isCorrect) "" else "Toʻgʻrisi: ${r.correctSentence}\n") + r.explain
                    }
                    speaker.speak(r.correctSentence)
                    index++
                },
                colors = ButtonDefaults.buttonColors(containerColor = if (answer) GoodColor else BadColor),
                modifier = Modifier.weight(1f).heightIn(min = 64.dp),
            ) { Text(if (answer) "✅ Toʻgʻri" else "❌ Xato", style = MaterialTheme.typography.titleMedium) }
        }
    }
    Feedback(feedback, ok)
    detail?.let { Text(it.trim(), style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun GameResultView(r: GameResult, modifier: Modifier, onAgain: () -> Unit, onList: () -> Unit) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("${r.game.emoji} ${r.game.title}", style = MaterialTheme.typography.titleLarge)
        Text("${r.score} ball", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        if (r.record) Text("🏆 Yangi rekord!", style = MaterialTheme.typography.headlineSmall, color = GoodColor, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("✅ Toʻgʻri: ${r.correct}   ❌ Xato: ${r.wrong}")
                Text("🔥 Eng uzun kombo: ${r.bestCombo}")
            }
        }
        RewardCard(r.reward)
        Button(onClick = onAgain, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("🔁 Yana oʻynash") }
        OutlinedButton(onClick = onList, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("🎮 Oʻyinlar roʻyxati") }
    }
}
