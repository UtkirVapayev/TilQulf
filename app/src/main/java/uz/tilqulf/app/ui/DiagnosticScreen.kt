package uz.tilqulf.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.Diagnostic
import uz.tilqulf.app.core.DiagnosticResult
import uz.tilqulf.app.core.DiagnosticSession
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.Skill
import uz.tilqulf.app.core.Topics
import uz.tilqulf.app.core.WeeklyReport
import uz.tilqulf.app.data.DiagnosticRepository
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.speech.Speaker
import java.time.LocalDate

/** Diagnostika: haftalik hisobot + 4 koʻnikma testi + natija va tavsiyalar. */
@Composable
fun DiagnosticHost(modifier: Modifier, onExit: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { DiagnosticRepository(context) }
    var session by remember { mutableStateOf<DiagnosticSession?>(null) }
    var shown by remember { mutableStateOf<DiagnosticResult?>(null) }
    var reward by remember { mutableStateOf<Reward?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val s = session
    val r = shown
    when {
        s != null -> {
            BackHandler { session = null }
            DiagnosticTest(s, modifier, onExit = { session = null }) {
                val res = s.result(System.currentTimeMillis())
                repo.save(res)
                reward = GameStore(context).award(30, counters = mapOf("diagnostics" to 1))
                session = null
                shown = res
            }
        }
        r != null -> {
            val back: () -> Unit = {
                shown = null
                reward = null
                refresh++
            }
            BackHandler { back() }
            DiagnosticResultView(r, repo.history().dropLast(1).lastOrNull().takeIf { reward != null }, reward, modifier, back)
        }
        else -> {
            BackHandler { onExit() }
            DiagnosticHome(repo, refresh, modifier, onExit, onStart = { session = DiagnosticSession(repo.bank()) }, onShow = { shown = it })
        }
    }
}

@Composable
private fun DiagnosticHome(
    repo: DiagnosticRepository,
    refresh: Int,
    modifier: Modifier,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onShow: (DiagnosticResult) -> Unit,
) {
    val report = remember(refresh) { repo.weekly() }
    val last = remember(refresh) { repo.last }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = onBack) { Text("← Orqaga") }
            Text("📊 Diagnostika va hisobot", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WeeklyCard(report)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🧪 4 koʻnikma testi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Lugʻat, grammatika, tinglash va oʻqish boʻyicha moslashuvchan test (8–40 savol, 5–10 daqiqa). " +
                            "Savollar oson darajadan boshlanadi va siz toʻgʻri javob bergan sari qiyinlashadi.",
                    )
                    Text("Tinglash qismi uchun ovozni yoqing 🔊", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(if (last == null) "Testni boshlash" else "Testni qayta topshirish")
                    }
                }
            }
            if (last != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Oxirgi natija · ${dateText(last.date)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Umumiy daraja: ${levelText(last.overall)}")
                        SkillBars(last)
                        OutlinedButton(onClick = { onShow(last) }, modifier = Modifier.fillMaxWidth()) { Text("Tavsiyalarni koʻrish") }
                    }
                }
                val hist = repo.history()
                if (hist.size >= 2) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Natijalar tarixi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            hist.reversed().forEach { h ->
                                Text("${dateText(h.date)} — ${h.overall}  (" + Skill.entries.joinToString(" · ") { "${it.emoji} ${h.levels[it]}" } + ")")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyCard(report: WeeklyReport) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📅 Haftalik hisobot", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            val max = (report.days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
            Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                report.days.forEach { (day, xp) ->
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Text(if (xp > 0) "$xp" else "", style = MaterialTheme.typography.labelSmall)
                        Box(
                            Modifier.fillMaxWidth().height((70f * xp / max).coerceAtLeast(3f).dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (xp > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                        )
                        Text(dayName(day), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text("Jami: ${report.total} XP · faol kunlar: ${report.activeDays}/7")
            val change = report.changePercent
            Text(
                when {
                    change == null && report.total > 0 -> "Oʻtgan haftada maʼlumot yoʻq — yaxshi start! 🚀"
                    change == null -> "Bu hafta hali mashq qilinmadi. Bugundan boshlang! 💪"
                    change > 0 -> "📈 Oʻtgan haftadan $change% koʻp (${report.previousTotal} XP edi)"
                    change < 0 -> "📉 Oʻtgan haftadan ${-change}% kam (${report.previousTotal} XP edi)"
                    else -> "Oʻtgan hafta bilan bir xil"
                },
            )
            report.bestDay?.let { (d, xp) -> Text("🏆 Eng faol kun: ${dayName(d)} — $xp XP", style = MaterialTheme.typography.bodySmall) }
            if (report.activeDays < 5) {
                Text("Maslahat: haftada kamida 5 kun, kuniga 15 daqiqa — bir martalik uzun mashqdan samaraliroq.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DiagnosticTest(session: DiagnosticSession, modifier: Modifier, onExit: () -> Unit, onFinish: () -> Unit) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var tick by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<String?>(null) }
    val q = remember(tick) { session.current }
    LaunchedEffect(tick) { if (session.isFinished) onFinish() }
    LaunchedEffect(q) { q?.speak?.let { speaker.speak(it) } }
    if (q == null) return
    val skillIndex = Skill.entries.indexOf(q.skill)
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = onExit) { Text("← Chiqish") }
            Text("${q.skill.emoji} ${q.skill.title} · ${skillIndex + 1}/4", style = MaterialTheme.typography.titleMedium)
        }
        LinearProgressIndicator(progress = { (skillIndex + 0.5f) / 4f }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Savol ${session.asked + 1} · daraja ${q.level}", style = MaterialTheme.typography.labelMedium)
            Text(q.prompt, style = MaterialTheme.typography.titleMedium)
            if (q.display.isNotEmpty()) {
                Text(q.display, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            val audio = q.speak
            if (audio != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { speaker.speak(audio) }) { Text("🔊 Yana") }
                    OutlinedButton(onClick = { speaker.speak(audio, slow = true) }) { Text("🐢 Sekin") }
                }
            }
            q.options.forEach { opt ->
                val chosen = picked
                val label = when {
                    chosen == null -> opt
                    opt == q.answer -> "✅ $opt"
                    opt == chosen -> "❌ $opt"
                    else -> opt
                }
                OutlinedButton(
                    onClick = { if (picked == null) picked = opt },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(label) }
            }
            if (picked != null) {
                Button(
                    onClick = {
                        session.answer(picked!!)
                        picked = null
                        tick++
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text("Keyingisi →") }
            }
            Text(
                "Bilmasangiz taxmin qilmang — eng yaqin variantni tanlang. Test natijasi faqat tavsiya uchun.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun DiagnosticResultView(r: DiagnosticResult, previous: DiagnosticResult?, reward: Reward?, modifier: Modifier, onBack: () -> Unit) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = onBack) { Text("← Orqaga") }
            Text("Natija", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Taxminiy daraja", style = MaterialTheme.typography.titleMedium)
                    Text(levelText(r.overall), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    if (previous != null && previous.overall != r.overall) {
                        Text("Oldingi test: ${previous.overall} → hozir ${r.overall}")
                    }
                    SkillBars(r)
                }
            }
            RewardCard(reward)
            val weak = r.weakest
            val strong = r.strongest
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (r.levels[weak] == r.levels[strong]) {
                        Text("⚖️ Koʻnikmalaringiz bir tekis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Endi ${Diagnostic.nextLevel(r.overall)} darajasiga oʻtish uchun lugʻat va grammatikani birga oshiring.")
                    } else {
                        Text("💪 Kuchli tomon: ${strong.emoji} ${strong.title} (${r.levels[strong]})", fontWeight = FontWeight.Bold)
                        Text("🎯 Zaif tomon: ${weak.emoji} ${weak.title} (${r.levels[weak]})", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Shaxsiy tavsiyalar — ${weak.title.lowercase()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Diagnostic.advice(weak, r.levels[weak] ?: "PRE").forEach { Text("• $it") }
                }
            }
            Text(
                "Bu qisqa test — taxminiy baho. Aniqroq natija uchun 2–4 haftada bir marta qayta topshiring.",
                style = MaterialTheme.typography.bodySmall,
            )
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Tayyor") }
        }
    }
}

@Composable
private fun SkillBars(r: DiagnosticResult) {
    Skill.entries.forEach { sk ->
        val lv = r.levels[sk] ?: "PRE"
        Column {
            Text("${sk.emoji} ${sk.title}: $lv", style = MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(
                progress = { (Topics.levelRank(lv) + 1).coerceIn(0, 6) / 6f },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun levelText(lv: String) = if (lv == "PRE") "Boshlangʻich (A1 dan past)" else lv

private fun dateText(ms: Long): String {
    val d = LocalDate.ofEpochDay(ms / 86_400_000L)
    return "%02d.%02d.%d".format(d.dayOfMonth, d.monthValue, d.year)
}

private val DAY_NAMES = listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya")

private fun dayName(epochDay: Long): String = DAY_NAMES[LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1]
