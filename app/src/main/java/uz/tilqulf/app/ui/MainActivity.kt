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
import uz.tilqulf.app.data.Stats
import uz.tilqulf.app.data.WordRepository
import uz.tilqulf.app.core.Quests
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
        AppSettings(this).purgeLegacy()
        markOnboardedIfReturning()
        setContent { TilQulfTheme { MainScreen(resumeTick) } }
    }

    /** Yangilanishdan oldin ilovadan foydalangan boʻlsa — yoʻriqnoma koʻrsatilmaydi. */
    private fun markOnboardedIfReturning() {
        val st = AppSettings(this)
        if (st.onboarded) return
        val used = getSharedPreferences("course", MODE_PRIVATE).getBoolean("placed", false) ||
            getSharedPreferences("stats", MODE_PRIVATE).all.isNotEmpty() ||
            getSharedPreferences("progress", MODE_PRIVATE).all.isNotEmpty()
        if (used) st.onboarded = true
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
    var aiScreen by rememberSaveable { mutableStateOf<String?>(null) } // "badges" / "grammar" / "games" / ...
    var courseRoute by rememberSaveable { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current
    var onboarding by rememberSaveable { mutableStateOf(!AppSettings(ctx).onboarded) }
    if (onboarding) {
        Scaffold { pad ->
            Box(Modifier.padding(pad).fillMaxSize().imePadding()) {
                OnboardingScreen(tick) { route ->
                    onboarding = false
                    if (route == "map") CourseRepository(ctx).placed = true
                    if (route != null) courseRoute = route
                }
            }
        }
    } else if (practicing) {
        PracticeScreen(onExit = { practicing = false })
    } else if (courseRoute != null) {
        CourseHost(courseRoute!!, onRoute = { courseRoute = it }, onExit = { courseRoute = null })
    } else if (aiScreen != null) {
        Scaffold { pad ->
            val m = Modifier.padding(pad).fillMaxSize().imePadding()
            if (aiScreen == "badges") {
                BackHandler { aiScreen = null }
                AchievementsScreen(modifier = m, onBack = { aiScreen = null })
            } else if (aiScreen == "grammar") {
                GrammarHost(modifier = m, onExit = { aiScreen = null })
            } else if (aiScreen == "duel") {
                DuelHost(modifier = m, onExit = { aiScreen = null })
            } else if (aiScreen == "games") {
                GamesHost(modifier = m, onExit = { aiScreen = null })
            } else if (aiScreen == "stories") {
                StoriesHost(modifier = m, onExit = { aiScreen = null })
            } else if (aiScreen == "diag") {
                DiagnosticHost(modifier = m, onExit = { aiScreen = null })
            } else {
                PronunciationHost(modifier = m, onExit = { aiScreen = null })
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
                        icon = { Icon(Icons.Filled.Settings, null) }, label = { Text("Sozlamalar") },
                    )
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize().imePadding()) {
                when (tab) {
                    0 -> HomeTab(tick, onPractice = { practicing = true }, onAi = { aiScreen = it }, onCourse = { courseRoute = it })
                    1 -> ScheduleTab()
                    else -> SettingsTab(tick, onOnboarding = { onboarding = true })
                }
            }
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

internal fun nextLockText(settings: AppSettings): String {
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
        PlayerCard(tick, stats.streak, stats.freezes, stats.streakAtRisk, onAchievements = { onAi("badges") })
        CourseCard(tick, onCourse)
        QuestsCard(tick)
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
            Tile("📐", "Grammatika", "A1 → C2, qoida va mashq", Brand.Blue, if (grammarDue > 0) "🔁 $grammarDue" else null) { onAi("grammar") },
            Tile("📚", "Hikoyalar", "A1 → B2, lugʻat bilan", Brand.Coral) { onAi("stories") },
            Tile("🗣️", "Talaffuz", "Juftlar, shadowing, diktant", Color(0xFF00897B)) { onAi("pron") },
            Tile("🎮", "Mini oʻyinlar", "Tez va qiziqarli mashq", Brand.Amber) { onAi("games") },
            Tile("⚔️", "Duel", "Doʻstingiz bilan bellashuv", Color(0xFF6D4C41)) { onAi("duel") },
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

/** Kunlik vazifalar: 3 ta, bajarilganda bonus XP avtomatik beriladi. */
@Composable
private fun QuestsCard(tick: Int) {
    val context = LocalContext.current
    val game = remember(tick) { GameStore(context) }
    val quests = remember(tick) { game.todayQuests() }
    val daily = remember(tick) { game.daily() }
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val done = quests.count { Quests.progress(it, daily) >= it.target }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("📋 Kunlik vazifalar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("$done/${quests.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            for (q in quests) {
                val p = Quests.progress(q, daily)
                val ok = p >= q.target
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (ok) "✅" else q.emoji, style = MaterialTheme.typography.titleMedium)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(q.title, style = MaterialTheme.typography.bodyMedium, color = if (ok) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        LinearProgressIndicator(
                            progress = { p.toFloat() / q.target },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                        )
                    }
                    Text("+${q.xp}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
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
