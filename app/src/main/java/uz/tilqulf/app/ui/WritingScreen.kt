package uz.tilqulf.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uz.tilqulf.app.ai.ClaudeGrader
import uz.tilqulf.app.ai.GradingException
import uz.tilqulf.app.ai.WritingAttempt
import uz.tilqulf.app.core.Exam
import uz.tilqulf.app.core.IeltsBand
import uz.tilqulf.app.core.WritingTask
import uz.tilqulf.app.data.AiJobs
import uz.tilqulf.app.data.AiRepository
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.Xp

/** Writing boʻlimi: roʻyxat → topshiriq (yozish) → AI natijasi; oldingi natijalar. */
@Composable
fun WritingHost(modifier: Modifier = Modifier, onExit: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { AiRepository(context) }
    var taskId by remember { mutableStateOf<String?>(null) }
    var viewing by remember { mutableStateOf<WritingAttempt?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var fresh by remember { mutableStateOf<Reward?>(null) }
    fun back() {
        if (viewing != null) {
            viewing = null
            fresh = null
        } else if (taskId != null) {
            taskId = null
            refresh++
        } else {
            onExit()
        }
    }
    BackHandler { back() }
    val shown = viewing
    val task = repo.writingTasks.firstOrNull { it.id == (shown?.taskId ?: taskId) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = { back() }) { Text("← Orqaga") }
            Text("✍️ IELTS Writing", style = MaterialTheme.typography.titleMedium)
        }
        when {
            shown != null && task != null -> WritingFeedbackView(task, shown, fresh, Modifier.weight(1f))
            task != null -> WritingEditor(task, repo, Modifier.weight(1f)) { a, r -> fresh = r; viewing = a }
            else -> WritingList(repo, refresh, Modifier.weight(1f), onOpen = { taskId = it.id }, onView = { viewing = it })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WritingList(
    repo: AiRepository,
    refresh: Int,
    modifier: Modifier,
    onOpen: (WritingTask) -> Unit,
    onView: (WritingAttempt) -> Unit,
) {
    val context = LocalContext.current
    val history = remember(refresh) { repo.writingHistory() }
    val hasKey = remember { AppSettings(context).apiKey.isNotBlank() }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!hasKey) NoKeyCard()
        Text(
            "Inshoni yozing — Claude uni IELTS mezonlari boʻyicha baholaydi: 4 mezon boʻyicha band, xatolar tahlili, " +
                "soʻz boyligini oshirish va band 9 darajadagi qayta yozilgan variant. Bitta baholash taxminan $0.10–0.25 turadi.",
            style = MaterialTheme.typography.bodyMedium,
        )
        for (t in listOf(1, 2)) {
            Text(
                if (t == 1) "Task 1 — jadval tavsifi (150+ soʻz, 20 daq)" else "Task 2 — insho (250+ soʻz, 40 daq)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            for (w in repo.writingTasks.filter { it.task == t }) {
                val best = history.filter { it.taskId == w.id }.maxOfOrNull { it.feedback.overallBand }
                Card(onClick = { onOpen(w) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(w.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        if (best != null) Text("Band ${IeltsBand.format(best)}", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (history.isNotEmpty()) {
            Text("Oldingi natijalar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            for (a in history) {
                val title = repo.writingTasks.firstOrNull { it.id == a.taskId }?.title ?: a.taskId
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

@Composable
internal fun TaskTable(rows: List<List<String>>) {
    if (rows.isEmpty()) return
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        rows.forEachIndexed { i, row ->
            Row {
                for (cell in row) {
                    Text(
                        cell,
                        modifier = Modifier.width(96.dp).padding(4.dp),
                        fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun WritingEditor(task: WritingTask, repo: AiRepository, modifier: Modifier, onResult: (WritingAttempt, Reward) -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    var text by remember(task.id) { mutableStateOf(repo.draft(task.id)) }
    var seconds by remember { mutableIntStateOf(0) }
    var grading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val words = Exam.wordCount(text)
    LaunchedEffect(grading) {
        while (!grading) {
            delay(1000)
            seconds++
        }
    }
    Column(modifier) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Task ${task.task}: ${task.title}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    "⏱ ${mmss(seconds)} / ${task.minutes}:00",
                    color = if (seconds > task.minutes * 60) Bad else MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(task.prompt, style = MaterialTheme.typography.bodyLarge)
                    TaskTable(task.table)
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    repo.saveDraft(task.id, it)
                },
                enabled = !grading,
                minLines = 12,
                label = { Text("Javobingiz (inglizcha)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Soʻzlar: $words / ${task.minWords}" + if (words < task.minWords) " — hali kam" else " ✓",
                color = if (words < task.minWords) Bad else Good,
            )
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
                        val essay = text
                        val minutes = (seconds + 59) / 60
                        AiJobs.scope.launch {
                            val result = runCatching {
                                val g = ClaudeGrader(key)
                                try {
                                    g.gradeWriting(task, essay, minutes)
                                } finally {
                                    g.close()
                                }
                            }
                            result.onSuccess { fb ->
                                val a = WritingAttempt(task.id, System.currentTimeMillis(), essay, minutes, fb)
                                repo.saveWriting(a)
                                repo.saveDraft(task.id, "")
                                val r = GameStore(context).award(Xp.WRITING, mapOf("writings" to 1))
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
                    enabled = words >= 20,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text("🤖 Claude bilan baholash") }
                Text(
                    "Matn qoralama sifatida avtomatik saqlanadi.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun WritingFeedbackView(task: WritingTask, a: WritingAttempt, reward: Reward?, modifier: Modifier) {
    val fb = a.feedback
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Task ${task.task}: ${task.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        RewardCard(reward)
        BandHeader(fb.overallBand, "${dateText(a.at)} · ${Exam.wordCount(a.text)} soʻz · ${a.minutes} daq. AI bahosi — taxminiy, rasmiy natija emas.")
        Text(fb.summary, style = MaterialTheme.typography.bodyLarge)
        CriteriaCards(fb.criteria)
        BulletSection("👍 Kuchli tomonlar", fb.strengths)
        BulletSection("🎯 Bandni oshirish uchun", fb.improvements)
        CorrectionsSection("✏️ Tuzatishlar", fb.corrections)
        CorrectionsSection("📚 Soʻz boyligini oshirish", fb.vocabularyUpgrades)
        ExpandableText("⭐ Band 9 darajadagi variant", fb.improvedVersion, startOpen = false)
        ExpandableText("📝 Sizning matningiz", a.text)
    }
}
