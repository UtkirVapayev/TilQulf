package uz.tilqulf.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.Course
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.Story
import uz.tilqulf.app.core.WordLookup
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.StoryRepository
import uz.tilqulf.app.lock.LockManager
import uz.tilqulf.app.speech.Speaker

/** Hikoyalar boʻlimi: roʻyxat → oʻqish (soʻzga bosib tarjima) → tushunish savollari. */
@Composable
fun StoriesHost(modifier: Modifier, onExit: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { StoryRepository(context) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val story = openId?.let { repo.story(it) }
    if (story == null) {
        BackHandler { onExit() }
        StoryList(repo, refresh, modifier, onExit) { openId = it }
    } else {
        StoryHost(story, repo, modifier, onClose = {
            openId = null
            refresh++
        })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoryList(repo: StoryRepository, refresh: Int, modifier: Modifier, onBack: () -> Unit, onOpen: (String) -> Unit) {
    Column(modifier) {
        ScreenHeader("📚 Hikoyalar A1 → B2", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Hikoyalar darajangizga mos soʻzlar bilan yozilgan. Notanish soʻzga bosing — tarjimasi chiqadi va uni " +
                    "takrorlashga qoʻshishingiz mumkin. Oxirida tushunish savollari bor.",
                style = MaterialTheme.typography.bodySmall,
            )
            var lastLevel = ""
            for (s in repo.book.stories) {
                if (s.level != lastLevel) {
                    lastLevel = s.level
                    Text(Course.levelTitle(s.level), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                val best = remember(refresh, s.id) { repo.best(s.id) }
                Card(onClick = { onOpen(s.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(s.emoji, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(end = 12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${s.titleUz} · ${s.wordCount} soʻz", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            if (best == null) "🆕" else "✅ $best/${s.questions.size}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

/** Qulf ekrani uchun: bitta hikoya — oʻqish va savollar; chiqish tugmasi yoʻq, oxirida [doneLabel]. */
@Composable
internal fun LockStory(story: Story, doneLabel: String, modifier: Modifier, onDone: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { StoryRepository(context) }
    StoryHost(story, repo, modifier, onClose = onDone, lockLabel = doneLabel)
}

@Composable
private fun StoryHost(story: Story, repo: StoryRepository, modifier: Modifier, onClose: () -> Unit, lockLabel: String? = null) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var stage by rememberSaveable(story.id) { mutableIntStateOf(0) } // 0 — oʻqish, 1 — savollar
    if (lockLabel == null) {
        BackHandler { if (stage == 1) stage = 0 else onClose() }
    } else {
        BackHandler(enabled = stage == 1) { stage = 0 }
    }
    Column(modifier) {
        if (lockLabel == null) {
            ScreenHeader("${story.emoji} ${story.title}", onBack = onClose, close = true)
        } else {
            Text(
                "${story.emoji} ${story.title}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (stage == 0) {
            StoryReader(story, repo, speaker, Modifier.weight(1f)) { stage = 1 }
        } else {
            StoryQuiz(story, repo, Modifier.weight(1f), onReread = { stage = 0 }, onDone = onClose, doneLabel = lockLabel ?: "📚 Hikoyalar roʻyxati")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryReader(story: Story, repo: StoryRepository, speaker: Speaker, modifier: Modifier, onQuestions: () -> Unit) {
    var selected by remember { mutableStateOf<Pair<Int, Int>?>(null) } // (abzas, soʻz)
    var lookup by remember { mutableStateOf<WordLookup?>(null) }
    var notFound by remember { mutableStateOf<String?>(null) }
    var added by remember { mutableIntStateOf(0) }
    Column(modifier) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(story.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("${story.titleUz} · ${story.level}", style = MaterialTheme.typography.bodySmall)
            Text("Soʻzga bosing — tarjimasi pastda chiqadi. 🔊 — abzasni tinglash.", style = MaterialTheme.typography.labelMedium)
            story.paragraphs.forEachIndexed { pi, p ->
                Column {
                    FlowRow(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        p.split(Regex("\\s+")).filter { it.isNotEmpty() }.forEachIndexed { wi, tok ->
                            val isSel = selected == (pi to wi)
                            Text(
                                tok,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .padding(end = 5.dp)
                                    .clickable {
                                        selected = pi to wi
                                        val l = repo.dictionary.lookup(tok, story)
                                        lookup = l
                                        notFound = if (l == null) tok else null
                                        speaker.speak(l?.token ?: tok)
                                    },
                                color = if (isSel) MaterialTheme.colorScheme.primary else Color.Unspecified,
                                fontWeight = if (isSel) FontWeight.Bold else null,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { speaker.speak(p) }) { Text("🔊 Tinglash") }
                        TextButton(onClick = { speaker.speak(p, slow = true) }) { Text("🐢 Sekin") }
                    }
                }
            }
            Button(onClick = onQuestions, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("❓ Tushunish savollariga oʻtish")
            }
        }
        val l = lookup
        if (l != null || notFound != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (l == null) {
                        Text("“$notFound” — lugʻatda topilmadi", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(l.word?.en ?: l.token, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton(onClick = { speaker.speak(l.word?.en ?: l.token) }) { Text("🔊") }
                            TextButton(onClick = { lookup = null; notFound = null; selected = null }) { Text("✕") }
                        }
                        Text(l.translation ?: "", style = MaterialTheme.typography.bodyLarge)
                        val w = l.word
                        if (w != null && l.gloss == null) {
                            Text("${w.exampleEn} — ${w.exampleUz}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (w != null) {
                            val inReview = remember(w.id, added) { repo.isInReview(w) }
                            if (inReview) {
                                Text("✅ Takrorlash roʻyxatida bor", style = MaterialTheme.typography.labelLarge, color = GoodColor)
                            } else {
                                OutlinedButton(onClick = { repo.addToReview(w); added++ }) { Text("➕ Takrorlashga qoʻshish") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryQuiz(story: Story, repo: StoryRepository, modifier: Modifier, onReread: () -> Unit, onDone: () -> Unit, doneLabel: String) {
    val context = LocalContext.current
    val answers = remember { mutableStateMapOf<Int, String>() }
    var checked by remember { mutableStateOf(false) }
    var reward by remember { mutableStateOf<Reward?>(null) }
    val shuffled = remember { story.questions.map { it.options.shuffled() } }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("❓ Tushunish savollari", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        story.questions.forEachIndexed { i, q ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${i + 1}. ${q.sentence}", style = MaterialTheme.typography.titleMedium)
                    for (o in shuffled[i]) {
                        val chosen = answers[i] == o
                        val colors = when {
                            checked && o == q.answer -> ButtonDefaults.outlinedButtonColors(containerColor = GoodColor.copy(alpha = 0.18f))
                            checked && chosen -> ButtonDefaults.outlinedButtonColors(containerColor = BadColor.copy(alpha = 0.18f))
                            chosen -> ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            else -> ButtonDefaults.outlinedButtonColors()
                        }
                        OutlinedButton(
                            onClick = { if (!checked) answers[i] = o },
                            colors = colors,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(o) }
                    }
                    if (checked && q.explain.isNotEmpty()) {
                        Text("📌 ${q.explain}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (!checked) {
            Button(
                onClick = {
                    checked = true
                    val correct = story.questions.indices.count { answers[it] == story.questions[it].answer }
                    val total = story.questions.size
                    repo.record(story.id, correct)
                    LockManager.markCompleted(context)
                    reward = GameStore(context).award(
                        Xp.quiz(correct, total),
                        mapOf("stories" to 1, "perfect_quiz" to if (correct == total) 1 else 0),
                    )
                },
                enabled = answers.size == story.questions.size,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text("Tekshirish") }
            TextButton(onClick = onReread) { Text("← Hikoyani qayta oʻqish") }
        } else {
            val correct = story.questions.indices.count { answers[it] == story.questions[it].answer }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Natija: $correct / ${story.questions.size}" + if (correct == story.questions.size) " 🎉" else "",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp),
                )
            }
            RewardCard(reward)
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(doneLabel) }
        }
    }
}
