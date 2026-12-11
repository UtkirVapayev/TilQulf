package uz.tilqulf.app.ui

import android.Manifest
import android.app.TimePickerDialog
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import java.time.LocalTime
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import uz.tilqulf.app.ai.GeminiGrader
import uz.tilqulf.app.ai.AiProvider
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import uz.tilqulf.app.core.LessonSession
import uz.tilqulf.app.core.TimeUtil
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.CourseRepository
import uz.tilqulf.app.data.GrammarRepository
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.ListeningRepository
import uz.tilqulf.app.data.ReadingRepository
import uz.tilqulf.app.data.Stats
import uz.tilqulf.app.data.WordRepository
import uz.tilqulf.app.lock.AdminReceiver
import uz.tilqulf.app.lock.AlarmScheduler
import uz.tilqulf.app.lock.LockGuardService
import uz.tilqulf.app.lock.LockManager
import java.time.LocalDate
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TilQulfTheme { MainScreen(resumeTick) } }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        AlarmScheduler.scheduleAll(this)
        if (LockManager.isLocked(this)) LockManager.launchLockScreen(this)
    }
}

@Composable
private fun MainScreen(tick: Int) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var practicing by rememberSaveable { mutableStateOf(false) }
    // null = yopiq, "" = matnlar roʻyxati, aks holda ochiq matn id si.
    var reading by rememberSaveable { mutableStateOf<String?>(null) }
    var listening by rememberSaveable { mutableStateOf<String?>(null) }
    var aiScreen by rememberSaveable { mutableStateOf<String?>(null) } // "writing" / "speaking" / "badges" / "grammar"
    var courseRoute by rememberSaveable { mutableStateOf<String?>(null) }
    if (practicing) {
        PracticeScreen(onExit = { practicing = false })
    } else if (courseRoute != null) {
        CourseHost(courseRoute!!, onRoute = { courseRoute = it }, onExit = { courseRoute = null })
    } else if (listening != null) {
        ListeningHost(
            sectionId = listening!!,
            onSelect = { listening = it },
            onExit = { listening = null },
        )
    } else if (reading != null) {
        ReadingHost(
            passageId = reading!!,
            onSelect = { reading = it },
            onExit = { reading = null },
        )
    } else if (aiScreen != null) {
        Scaffold { pad ->
            val m = Modifier.padding(pad).fillMaxSize().imePadding()
            if (aiScreen == "badges") {
                BackHandler { aiScreen = null }
                AchievementsScreen(modifier = m, onBack = { aiScreen = null })
            } else if (aiScreen == "grammar") {
                GrammarHost(modifier = m, onExit = { aiScreen = null })
            } else if (aiScreen == "games") {
                GamesHost(modifier = m, onExit = { aiScreen = null })
            } else if (aiScreen == "stories") {
                StoriesHost(modifier = m, onExit = { aiScreen = null })
            } else if (aiScreen == "diag") {
                DiagnosticHost(modifier = m, onExit = { aiScreen = null })
            } else if (aiScreen == "pron") {
                PronunciationHost(modifier = m, onExit = { aiScreen = null })
            } else if (aiScreen == "ielts") {
                BackHandler { aiScreen = null }
                IeltsHub(
                    modifier = m,
                    onBack = { aiScreen = null },
                    onReading = { reading = "" },
                    onListening = { listening = "" },
                    onWriting = { aiScreen = "writing" },
                    onSpeaking = { aiScreen = "speaking" },
                )
            } else if (aiScreen == "writing") {
                WritingHost(modifier = m, onExit = { aiScreen = "ielts" })
            } else {
                SpeakingHost(modifier = m, onExit = { aiScreen = "ielts" })
            }
        }
    } else {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = tab == 0, onClick = { tab = 0 },
                        icon = { Icon(Icons.Filled.Home, null) }, label = { Text("Bosh sahifa") },
                    )
                    NavigationBarItem(
                        selected = tab == 1, onClick = { tab = 1 },
                        icon = { Icon(Icons.Filled.DateRange, null) }, label = { Text("Jadval") },
                    )
                    NavigationBarItem(
                        selected = tab == 2, onClick = { tab = 2 },
                        icon = { Icon(Icons.Filled.Settings, null) }, label = { Text("Ruxsatlar") },
                    )
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize().imePadding()) {
                when (tab) {
                    0 -> HomeTab(tick, onPractice = { practicing = true }, onReading = { reading = "" }, onListening = { listening = "" }, onAi = { aiScreen = it }, onCourse = { courseRoute = it })
                    1 -> ScheduleTab()
                    else -> SetupTab(tick)
                }
            }
        }
    }
}

/** AI baholash sozlamalari: provayder (Gemini / Claude), kalitlar va Gemini modelini tekshirish. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AiSettingsCard(settings: AppSettings) {
    val scope = rememberCoroutineScope()
    var provider by remember { mutableStateOf(settings.aiProvider) }
    var geminiKey by remember { mutableStateOf(settings.geminiKey) }
    var claudeKey by remember { mutableStateOf(settings.apiKey) }
    var model by remember { mutableStateOf(settings.geminiModel) }
    var status by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🤖 AI baholash (Writing / Speaking)", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (p in AiProvider.entries) {
                    FilterChip(
                        selected = provider == p,
                        onClick = { provider = p; settings.aiProvider = p; status = null },
                        label = { Text(if (p == AiProvider.GEMINI) "Gemini · bepul" else "Claude · pullik") },
                    )
                }
            }
            if (provider == AiProvider.GEMINI) {
                Text(
                    "Bepul kalit: aistudio.google.com → Get API key → Create API key. " +
                        "Bepul tarifda kunlik soʻrovlar soni cheklangan va yuborilgan matnlardan Google oʻz mahsulotlarini yaxshilashda foydalanishi mumkin. " +
                        "Kalit faqat shu telefonda saqlanadi va faqat Google serveriga yuboriladi.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it; status = null },
                    singleLine = true,
                    label = { Text("Gemini API kalit (AIza…)") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        enabled = !checking && geminiKey.isNotBlank(),
                        onClick = {
                            settings.geminiKey = geminiKey
                            checking = true
                            status = "Tekshirilmoqda…"
                            scope.launch {
                                val r = withContext(Dispatchers.IO) {
                                    runCatching { GeminiGrader(geminiKey).detectModel(settings.geminiModel) }
                                }
                                checking = false
                                r.onSuccess { m ->
                                    settings.geminiModel = m
                                    model = m
                                    status = "✓ Kalit ishlayapti. Model: $m"
                                }.onFailure { e ->
                                    status = "⚠️ " + (e.message ?: "Xato")
                                }
                            }
                        },
                    ) { Text("Saqlash va tekshirish") }
                    if (geminiKey.isNotEmpty()) {
                        TextButton(onClick = { geminiKey = ""; settings.geminiKey = ""; status = "Oʻchirildi" }) { Text("Oʻchirish") }
                    }
                }
                Text("Model: $model", style = MaterialTheme.typography.labelMedium)
            } else {
                Text(
                    "Claude uchun Anthropic API kaliti kerak: console.anthropic.com → API Keys → Create Key " +
                        "(hisobga mablagʻ qoʻshilgan boʻlishi kerak). Bitta baholash taxminan $0.10–0.25. " +
                        "Kalit faqat shu telefonda saqlanadi va faqat Anthropic serveriga yuboriladi.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = claudeKey,
                    onValueChange = { claudeKey = it; status = null },
                    singleLine = true,
                    label = { Text("Claude API kalit (sk-ant-…)") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { settings.apiKey = claudeKey; status = "✓ Saqlandi" }) { Text("Saqlash") }
                    if (claudeKey.isNotEmpty()) {
                        TextButton(onClick = { claudeKey = ""; settings.apiKey = ""; status = "Oʻchirildi" }) { Text("Oʻchirish") }
                    }
                }
            }
            status?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

/** IELTS boʻlimi: toʻrt koʻnikma bitta joyda. */
@Composable
private fun IeltsHub(
    modifier: Modifier,
    onBack: () -> Unit,
    onReading: () -> Unit,
    onListening: () -> Unit,
    onWriting: () -> Unit,
    onSpeaking: () -> Unit,
) {
    val context = LocalContext.current
    val readingCount = remember { ReadingRepository(context).passages.size }
    val listeningCount = remember { ListeningRepository(context).sections.size }
    Column(modifier) {
        ScreenHeader("🎓 IELTS tayyorgarlik", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "IELTS Academic formatidagi mashqlar. Reading va Listening natijalari band shkalasida koʻrsatiladi, " +
                    "Writing va Speaking esa AI tomonidan rasmiy mezonlar boʻyicha baholanadi (Claude API kaliti kerak).",
                style = MaterialTheme.typography.bodySmall,
            )
            IeltsCard("📖", "Reading", "$readingCount ta matn · True / False / Not Given, boʻsh joy va boshqa savollar", onReading)
            IeltsCard("🎧", "Listening", "$listeningCount ta boʻlim · imtihon rejimi (bir marta eshitish)", onListening)
            IeltsCard("✍️", "Writing — AI baholash", "Task 1 va Task 2 · 4 mezon boʻyicha band va izohlar", onWriting)
            IeltsCard("🎤", "Speaking — AI baholash", "Part 1–3 imtihondagidek · nutqingiz AI bilan baholanadi", onSpeaking)
        }
    }
}

@Composable
private fun IeltsCard(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(end = 14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Text("›", style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun PracticeScreen(onExit: () -> Unit) {
    val context = LocalContext.current
    var done by remember { mutableStateOf<LessonSession?>(null) }
    BackHandler { onExit() }
    Scaffold { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding()) {
            val finished = done
            if (finished == null) {
                ScreenHeader("Erkin mashq", onBack = onExit, close = true)
                LessonHost(modifier = Modifier.weight(1f)) { s ->
                    LockManager.markCompleted(context)
                    done = s
                }
            } else {
                ResultView(finished.outcome(), "Bosh sahifaga qaytish", onExit)
            }
        }
    }
}

@Composable
private fun ReadingHost(passageId: String, onSelect: (String) -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    val passage = remember(passageId) { ReadingRepository(context).passages.firstOrNull { it.id == passageId } }
    BackHandler { if (passage != null) onSelect("") else onExit() }
    Scaffold { pad ->
        val m = Modifier.padding(pad).fillMaxSize().imePadding()
        if (passage == null) {
            ReadingListScreen(modifier = m, onBack = onExit, onOpen = { onSelect(it.id) })
        } else {
            ReadingScreen(passage, "Roʻyxatga qaytish", modifier = m) { onSelect("") }
        }
    }
}

@Composable
private fun ListeningHost(sectionId: String, onSelect: (String) -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    val section = remember(sectionId) { ListeningRepository(context).sections.firstOrNull { it.id == sectionId } }
    BackHandler { if (section != null) onSelect("") else onExit() }
    Scaffold { pad ->
        val m = Modifier.padding(pad).fillMaxSize().imePadding()
        if (section == null) {
            ListeningListScreen(modifier = m, onBack = onExit, onOpen = { onSelect(it.id) })
        } else {
            ListeningScreen(section, "Roʻyxatga qaytish", modifier = m) { onSelect("") }
        }
    }
}

/** Kurs: boshlash nuqtasini tanlash yoki navbatdagi darsni davom ettirish. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseCard(tick: Int, onCourse: (String) -> Unit) {
    val context = LocalContext.current
    val repo = remember(tick) { CourseRepository(context) }
    val progress = remember(tick) { repo.progress() }
    val fresh = remember(tick) { !repo.placed && WordRepository(context).states().isEmpty() }
    if (fresh) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("👋 Qayerdan boshlaymiz?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Ingliz tilini umuman bilmasangiz — noldan. Biroz bilsangiz — 3–5 daqiqalik test darajangizni aniqlaydi.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = { repo.placed = true; onCourse("map") }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("🌱  Noldan boshlash")
                }
                OutlinedButton(onClick = { onCourse("placement") }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("🧭  Darajamni aniqlash testi")
                }
            }
        }
        return
    }
    val next = progress.next
    val done = progress.doneCount(repo.lessons)
    val total = repo.lessons.size.coerceAtLeast(1)
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (next != null) {
                val unit = repo.units.first { u -> u.lessons.any { it.id == next.id } }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EmojiBadge(unit.emoji, MaterialTheme.colorScheme.primary, size = 52)
                    Column(Modifier.weight(1f)) {
                        Text(
                            "KEYINGI DARS · ${unit.level}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(next.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2)
                        Text(unit.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            } else {
                Text("🏆 Kursning barcha darslari tugallandi!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LinearProgressIndicator(
                    progress = { done.toFloat() / total },
                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                Text("$done/${repo.lessons.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (next != null) {
                    Button(onClick = { onCourse("lesson:${next.id}") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("▶  Davom etish")
                    }
                }
                FilledTonalButton(onClick = { onCourse("map") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("🗺️  Xarita")
                }
            }
        }
    }
}

@Composable
private fun LockToggle(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(desc, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

private fun nextLockText(settings: AppSettings): String {
    if (!settings.lockEnabled) return "Avtomatik qulf oʻchirilgan. “Jadval” boʻlimida yoqing."
    val now = LocalDateTime.now()
    val next = settings.times.mapNotNull { TimeUtil.parseHhMm(it) }
        .map { TimeUtil.nextOccurrence(it, now) }
        .minOrNull() ?: return "Qulf vaqtlari belgilanmagan."
    val day = if (next.toLocalDate() == LocalDate.now()) "bugun" else "ertaga"
    return "Keyingi dars-qulf: $day, ${TimeUtil.format(next.hour, next.minute)}"
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Xayrli tong"
    in 12..17 -> "Xayrli kun"
    else -> "Xayrli kech"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTab(
    tick: Int,
    onPractice: () -> Unit,
    onReading: () -> Unit,
    onListening: () -> Unit,
    onAi: (String) -> Unit,
    onCourse: (String) -> Unit,
) {
    val context = LocalContext.current
    val summary = remember(tick) { WordRepository(context).summary() }
    val stats = remember(tick) { Stats(context) }
    val settings = remember(tick) { AppSettings(context) }
    val grammarDue = remember(tick) { GrammarRepository(context).due().size }
    var showMethod by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.padding(top = 4.dp, start = 4.dp)) {
            Text(
                "${greeting()} 👋",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("NowEnglish", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        }
        PlayerCard(tick, stats.streak, onAchievements = { onAi("badges") })
        CourseCard(tick, onCourse)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatPill("📚", "${summary.learned}", "soʻz oʻrganilgan", Modifier.weight(1f))
            StatPill("⭐", "${summary.mastered}", "mustahkam", Modifier.weight(1f))
            StatPill("🔁", "${summary.due}", "takrorlash", Modifier.weight(1f))
        }
        if (summary.due > 0) {
            Button(onClick = onPractice, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("🔁  ${summary.due} ta soʻzni takrorlash")
            }
        }
        SectionTitle("Boʻlimlar")
        val tiles = listOf(
            Tile("📐", "Grammatika", "0 → C2, 77 mavzu", Brand.Blue, if (grammarDue > 0) "🔁 $grammarDue" else null) { onAi("grammar") },
            Tile("🎓", "IELTS", "Reading · Listening · Writing · Speaking", Brand.Violet) { onAi("ielts") },
            Tile("📚", "Hikoyalar", "A1 → B2, lugʻat bilan", Brand.Coral) { onAi("stories") },
            Tile("🗣️", "Talaffuz", "Juftlar, shadowing, diktant", Color(0xFF00897B)) { onAi("pron") },
            Tile("🎮", "Mini oʻyinlar", "Tez va qiziqarli mashq", Brand.Amber) { onAi("games") },
            Tile("📊", "Diagnostika", "Daraja testi va hisobot", Color(0xFF1E88E5)) { onAi("diag") },
            Tile("🔁", "Erkin mashq", "Tanlangan mavzular", Color(0xFF43A047)) { onPractice() },
            Tile("🏅", "Nishonlar", "Yutuqlaringiz", Color(0xFFD81B60)) { onAi("badges") },
        )
        for (pair in tiles.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                for (t in pair) {
                    FeatureTile(t.emoji, t.title, t.subtitle, t.tint, Modifier.weight(1f).fillMaxHeight(), t.badge, t.onClick)
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        SectionTitle("Dars-qulf")
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EmojiBadge(if (stats.doneToday) "✅" else "🔒", MaterialTheme.colorScheme.secondary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(nextLockText(settings), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        (if (stats.doneToday) "Bugungi dars bajarildi. " else "") +
                            "Oxirgi ${settings.skipIfRecentMinutes} daqiqada mashq qilgan boʻlsangiz, qulf oʻtkazib yuboriladi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
        }
        Card(
            onClick = { showMethod = !showMethod },
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("💡 Metodika", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(if (showMethod) "▲" else "▼", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (showMethod) {
                    for (line in METHOD_LINES) Text(line, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private class Tile(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val tint: Color,
    val badge: String? = null,
    val onClick: () -> Unit,
)

private val METHOD_LINES = listOf(
    "• Chastotali lugʻat: eng koʻp ishlatiladigan soʻz va iboralar birinchi.",
    "• Oraliqli takrorlash (FSRS): soʻz unutilay deganda (90% eslash chegarasida) qaytariladi.",
    "• Faol eslash: tanlash → tinglash → yozish → gap tuzish → gapirish.",
    "• Interleaving: mashqlar aralash va pogʻonali tartibda.",
    "• Shadowing: ona tili egasi talaffuzini ovoz chiqarib takrorlash.",
    "• Mastery: xato mashq qayta chiqadi — hammasi toʻgʻri boʻlmaguncha dars tugamaydi.",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ScheduleTab() {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    var times by remember { mutableStateOf(settings.times) }
    var enabled by remember { mutableStateOf(settings.lockEnabled) }
    var newWords by remember { mutableFloatStateOf(settings.newWordsPerSession.toFloat()) }
    var maxLock by remember { mutableIntStateOf(settings.maxLockMinutes) }
    var skipRecent by remember { mutableIntStateOf(settings.skipIfRecentMinutes) }
    var pin by remember { mutableStateOf(settings.pin) }
    var topics by remember { mutableStateOf(settings.topics) }
    var storyInLock by remember { mutableStateOf(settings.storyInLock) }
    var pronInLock by remember { mutableStateOf(settings.pronInLock) }
    var shadowInLock by remember { mutableStateOf(settings.shadowInLock) }
    var dictationInLock by remember { mutableStateOf(settings.dictationInLock) }
    var gameInLock by remember { mutableStateOf(settings.gameInLock) }
    var gameLimit by remember { mutableIntStateOf(settings.gameStreakLimit) }
    val game = remember { GameStore(context) }
    var dailyGoal by remember { mutableIntStateOf(game.dailyGoal) }
    val topicProgress = remember { WordRepository(context).topicProgress() }
    val reschedule = { AlarmScheduler.scheduleAll(context) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Jadval va sozlamalar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Avtomatik qulf", style = MaterialTheme.typography.titleMedium)
                    Text("Belgilangan vaqtda telefonni qulflash", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    settings.lockEnabled = it
                    reschedule()
                })
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Qulfda Hikoya ham", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Darsdan keyin bitta hikoyani oʻqib, tushunish savollariga javob bermaguncha telefon ochilmaydi (~5–8 daqiqa qoʻshiladi)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = storyInLock, onCheckedChange = {
                    storyInLock = it
                    settings.storyInLock = it
                })
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Qulfda Talaffuz ham", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Bitta talaffuz mashqi (oʻxshash tovushlarni eshitib ajratish) ham bajarilishi kerak (~3 daqiqa; ovoz yoqilgan boʻlsin)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = pronInLock, onCheckedChange = {
                    pronInLock = it
                    settings.pronInLock = it
                })
            }
        }
        LockToggle(
            "Qulfda Shadowing ham",
            "5 ta gapni tinglab, xuddi shunday ohangda ovoz chiqarib takrorlash (~3 daqiqa; mikrofon kerak, boʻlmasa tinglab takrorlash yetarli)",
            shadowInLock,
        ) { shadowInLock = it; settings.shadowInLock = it }
        LockToggle(
            "Qulfda Diktant ham",
            "5 ta gapni eshitib, yozib chiqish (~3 daqiqa; ovoz yoqilgan boʻlsin)",
            dictationInLock,
        ) { dictationInLock = it; settings.dictationInLock = it }
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Qulfda mini oʻyin tanlovi", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Qulf ekranida dars oʻrniga mini oʻyinni tanlash mumkin: bitta oʻyinda 150+ ball (60%+ aniqlik) toʻplash kerak. Oʻchirilsa — faqat dars.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = gameInLock, onCheckedChange = {
                    gameInLock = it
                    settings.gameInLock = it
                })
            }
            if (gameInLock) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ketma-ket oʻyin chegarasi: shundan keyin dars majburiy", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((v, name) in listOf(1 to "1 marta", 2 to "2 marta", 3 to "3 marta", 0 to "Cheklanmagan")) {
                            FilterChip(
                                selected = gameLimit == v,
                                onClick = { gameLimit = v; settings.gameStreakLimit = v },
                                label = { Text(name) },
                            )
                        }
                    }
                }
            }
        }
        Text("🎯 Kunlik XP maqsadi", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((g, name) in listOf(30 to "Yengil", 50 to "Oddiy", 100 to "Jiddiy", 200 to "Kuchli")) {
                FilterChip(
                    selected = dailyGoal == g,
                    onClick = { dailyGoal = g; game.dailyGoal = g },
                    label = { Text("$name · $g XP") },
                )
            }
        }
        AiSettingsCard(settings)

        Text("Qulf vaqtlari (har kuni)", style = MaterialTheme.typography.titleMedium)
        times.forEach { t ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⏰ $t", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        times = times - t
                        settings.times = times
                        reschedule()
                    }) { Icon(Icons.Filled.Delete, contentDescription = "Oʻchirish") }
                }
            }
        }
        OutlinedButton(onClick = {
            TimePickerDialog(context, { _, h, m ->
                val t = TimeUtil.format(h, m)
                if (t !in times) {
                    times = (times + t).sorted()
                    settings.times = times
                    reschedule()
                }
            }, 8, 0, true).show()
        }) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Vaqt qoʻshish")
        }

        Text("Erkin mashqda yangi soʻzlar: ${newWords.toInt()}", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = newWords,
            onValueChange = { newWords = it },
            onValueChangeFinished = { settings.newWordsPerSession = newWords.toInt() },
            valueRange = 3f..10f,
            steps = 6,
        )

        Text("Erkin mashq mavzulari (qulf va kurs darslari kurs xaritasi boʻyicha boradi)", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            topicProgress.forEach { tp ->
                val selected = tp.key in topics
                FilterChip(
                    selected = selected,
                    onClick = {
                        val next = if (selected) topics - tp.key else topics + tp.key
                        if (next.isNotEmpty()) {
                            topics = next
                            settings.topics = next
                        }
                    },
                    label = { Text("${tp.label} ${tp.learned}/${tp.total}") },
                )
            }
        }
        Text(
            "Soʻzlar avval oson darajadan (A1 → A2 → B1) beriladi. Takrorlashlar mavzudan qatʼi nazar davom etadi.",
            style = MaterialTheme.typography.bodySmall,
        )

        Text("Maksimal qulf vaqti (xavfsizlik uchun)", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60, 90, 120, 0).forEach { m ->
                FilterChip(
                    selected = maxLock == m,
                    onClick = { maxLock = m; settings.maxLockMinutes = m },
                    label = { Text(if (m == 0) "♾️ Cheksiz" else "$m daq", maxLines = 1) },
                )
            }
        }
        Text(
            if (maxLock == 0) {
                "Cheksiz: telefon faqat dars (yoki oʻyin) bajarilgach ochiladi. Favqulodda ochish va 112 ga qoʻngʻiroq baribir ishlaydi."
            } else {
                "Dars bajarilmasa ham, $maxLock daqiqadan keyin telefon avtomatik ochiladi."
            },
            style = MaterialTheme.typography.bodySmall,
        )

        Text("Yaqinda mashq qilgan boʻlsa, qulfni oʻtkazib yuborish", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 30, 60, 120).forEach { m ->
                FilterChip(
                    selected = skipRecent == m,
                    onClick = { skipRecent = m; settings.skipIfRecentMinutes = m },
                    label = { Text(if (m == 0) "Yoʻq" else "$m daq", maxLines = 1) },
                )
            }
        }

        OutlinedTextField(
            value = pin,
            onValueChange = { v ->
                if (v.length <= 8 && v.all { it.isDigit() }) {
                    pin = v
                    settings.pin = v
                }
            },
            label = { Text("Nazoratchi PIN (ixtiyoriy)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "PIN oʻrnatilsa, favqulodda ochish faqat PIN bilan ishlaydi (ota-ona nazorati). " +
                "PIN boʻlmasa — kuniga 1 marta darssiz ochish mumkin.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: Exception) {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun PermissionRow(title: String, desc: String, granted: Boolean, required: Boolean, onClick: (() -> Unit)?) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    (if (granted) "✅ " else if (required) "⚠️ " else "◻️ ") + title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(desc, style = MaterialTheme.typography.bodySmall)
            }
            if (!granted && onClick != null) {
                Button(onClick = onClick) { Text("Yoqish") }
            }
        }
    }
}

@Composable
private fun SetupTab(tick: Int) {
    val context = LocalContext.current
    var localTick by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { localTick++ }
    // tick va localTick oʻqilishi qayta chizishni taʼminlaydi
    @Suppress("UNUSED_VARIABLE") val refresh = tick + localTick
    val pkgUri = Uri.parse("package:${context.packageName}")

    val notifOk = Build.VERSION.SDK_INT < 33 || context.granted(Manifest.permission.POST_NOTIFICATIONS)
    val overlayOk = Settings.canDrawOverlays(context)
    val exactOk = AlarmScheduler.canScheduleExact(context)
    val guardOk = LockGuardService.isEnabled(context)
    val micOk = context.granted(Manifest.permission.RECORD_AUDIO)
    val batteryOk = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    val adminOk = AdminReceiver.isAdmin(context)
    val ownerOk = AdminReceiver.isDeviceOwner(context)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Ruxsatlar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Qulf ishonchli ishlashi uchun ⚠️ belgili ruxsatlarni yoqing.",
            style = MaterialTheme.typography.bodyMedium,
        )
        PermissionRow("Bildirishnomalar", "Qulf vaqti kelganda toʻliq ekranli ogohlantirish.", notifOk, true,
            if (Build.VERSION.SDK_INT >= 33) ({ launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) else null)
        PermissionRow("Boshqa ilovalar ustida koʻrsatish", "Qulf ekranini fondan ochish uchun zarur.", overlayOk, true) {
            context.open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri))
        }
        PermissionRow("Aniq vaqtli signallar", "Qulf aynan belgilangan daqiqada ishga tushishi uchun.", exactOk, true,
            if (Build.VERSION.SDK_INT >= 31) ({ context.open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkgUri)) }) else null)
        PermissionRow(
            "Qulf qoʻriqchisi (Maxsus imkoniyatlar)",
            "Qulf paytida boshqa ilovaga oʻtilsa, darsga qaytaradi. Android 13+ da “Cheklangan sozlama” chiqsa: " +
                "Sozlamalar → Ilovalar → NowEnglish → ⋮ → “Cheklangan sozlamalarga ruxsat berish”.",
            guardOk, true,
        ) { context.open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        if (!guardOk) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("“Ilovaga ruxsat rad etildi” chiqsa:", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "1) Pastdagi tugmani bosing → NowEnglish maʼlumotlari ochiladi.\n" +
                            "2) Yuqori oʻng burchakdagi ⋮ (uch nuqta) ni bosing.\n" +
                            "3) “Cheklangan sozlamalarga ruxsat berish” ni tanlang va tasdiqlang.\n" +
                            "4) Qaytib, “Qulf qoʻriqchisi”ni yana yoqing.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(onClick = {
                        context.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
                    }) { Text("Ilova sozlamalarini ochish") }
                }
            }
        }
        PermissionRow("Mikrofon", "Gapirish (talaffuz) mashqlari uchun.", micOk, false) {
            launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
        PermissionRow("Batareya cheklovisiz", "Tizim ilovani “uxlatib” qoʻymasligi uchun.", batteryOk, true) {
            context.open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri))
        }
        PermissionRow("Oʻchirishdan himoya", "Qurilma administratori: ilovani tasodifan oʻchirib boʻlmaydi.", adminOk, false) {
            context.open(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, AdminReceiver.component(context))
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "NowEnglish oʻchirib tashlanmasligi uchun."),
            )
        }
        PermissionRow(
            "Qatʼiy kiosk rejimi (Device Owner)",
            "Eng kuchli qulf. Kompyuterdan bir marta: adb shell dpm set-device-owner uz.tilqulf.app/.lock.AdminReceiver",
            ownerOk, false, null,
        )
        Button(
            onClick = { LockManager.lock(context) },
            enabled = overlayOk,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("🔒 Qulfni hozir sinab koʻrish") }
    }
}
