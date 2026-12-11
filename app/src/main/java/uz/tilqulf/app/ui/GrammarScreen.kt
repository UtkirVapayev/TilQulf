package uz.tilqulf.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.Course
import uz.tilqulf.app.core.DAY_MS
import uz.tilqulf.app.data.GrammarRepository
import uz.tilqulf.app.lock.LockManager

/** Grammatika boʻlimi: barcha mavzular (0 → C2), istalganini ochish va FSRS boʻyicha takrorlash. */
@Composable
fun GrammarHost(modifier: Modifier, onExit: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { GrammarRepository(context) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf<LessonOutcome?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val lesson = openId?.let { repo.lesson(it) }

    fun close() {
        openId = null
        done = null
        refresh++
    }

    val finished = done
    when {
        lesson != null && finished != null -> {
            BackHandler { close() }
            Column(modifier) { ResultView(finished, "📐 Grammatikaga qaytish") { close() } }
        }
        lesson != null -> {
            BackHandler { close() }
            Column(modifier) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                    TextButton(onClick = { close() }) { Text("← Chiqish") }
                    Text("📐 ${lesson.title}", style = MaterialTheme.typography.titleMedium)
                }
                key(lesson.id) {
                    StarterHost(lesson, Modifier.weight(1f)) {
                        LockManager.markCompleted(context)
                        done = it
                    }
                }
            }
        }
        else -> {
            BackHandler { onExit() }
            GrammarList(repo, refresh, modifier, onBack = onExit) { openId = it }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GrammarList(repo: GrammarRepository, refresh: Int, modifier: Modifier, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val now = remember(refresh) { System.currentTimeMillis() }
    val states = remember(refresh) { repo.states() }
    val due = remember(refresh) { repo.due(now) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = onBack) { Text("← Orqaga") }
            Text("📐 Grammatika: 0 → C2", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val learned = repo.lessons.count { it.id in states }
            Text(
                "Oʻrganilgan mavzular: $learned / ${repo.lessons.size}. Har mavzu oraliqli takrorlash (FSRS) boʻyicha " +
                    "unutilay deganda qayta beriladi.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (due.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("🔁 Takrorlash vaqti keldi: ${due.size} ta mavzu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(due.take(4).joinToString(" · ") { it.title }, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { onOpen(due.first().id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("▶ Takrorlash: ${due.first().title}")
                        }
                    }
                }
            }
            var lastLevel = ""
            for (u in repo.units) {
                if (u.level != lastLevel) {
                    lastLevel = u.level
                    Text(Course.levelTitle(u.level), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text("${u.emoji} ${u.title}", style = MaterialTheme.typography.titleSmall)
                for (l in u.lessons) {
                    val st = states[l.id]
                    val status = when {
                        st == null -> "🆕 yangi"
                        st.dueAt <= now -> "🔁 takrorlash"
                        else -> "✅ ${((st.dueAt - now + DAY_MS - 1) / DAY_MS)} kundan keyin"
                    }
                    Card(onClick = { onOpen(l.id) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(l.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text(status, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
