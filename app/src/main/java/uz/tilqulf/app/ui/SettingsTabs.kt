package uz.tilqulf.app.ui

import android.Manifest
import android.app.TimePickerDialog
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import uz.tilqulf.app.core.TimeUtil
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.WordRepository
import uz.tilqulf.app.lock.AdminReceiver
import uz.tilqulf.app.lock.AlarmScheduler
import uz.tilqulf.app.lock.LockGuardService
import uz.tilqulf.app.lock.LockManager

private val Green = Color(0xFF2E7D32)
private val GreenGradient = Brush.linearGradient(listOf(Color(0xFF43A047), Color(0xFF00897B)))

// ───────────────────────── umumiy bloklar ─────────────────────────

/** Sarlavha + izoh: har bir tab tepasida. */
@Composable
private fun TabTitle(title: String, subtitle: String) {
    Column(Modifier.padding(top = 4.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Bir guruh sozlamalar — bitta oq kartada, qatorlar ingichka chiziq bilan ajratiladi. */
@Composable
private fun GroupCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
        content = content,
    )
}

@Composable
private fun RowDivider() {
    HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

/** Belgi + nom + izoh + oʻng tomonda kalit (yoki boshqa element). Butun qator bosiladi. */
@Composable
private fun SettingRow(
    emoji: String,
    tint: Color,
    title: String,
    desc: String,
    checked: Boolean? = null,
    trailing: (@Composable () -> Unit)? = null,
    onChange: ((Boolean) -> Unit)? = null,
) {
    val click = if (checked != null && onChange != null) Modifier.clickable { onChange(!checked) } else Modifier
    Row(
        click.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmojiBadge(emoji, tint, size = 40)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        when {
            trailing != null -> trailing()
            checked != null && onChange != null -> Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

/** Nom + tanlov chiplari (qator ichida). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceRow(
    emoji: String,
    tint: Color,
    title: String,
    hint: String?,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji, tint, size = 40)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 52.dp, top = 6.dp),
        ) {
            options.forEach { (v, label) ->
                FilterChip(selected = selected == v, onClick = { onSelect(v) }, label = { Text(label, maxLines = 1) })
            }
        }
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 52.dp, top = 2.dp),
            )
        }
    }
}

/** Gradient fonli “qahramon” karta. */
@Composable
private fun HeroCard(brush: Brush, content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(brush).padding(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/** Oq yarim shaffof “tabletka” (gradient ustida). */
@Composable
private fun Pill(text: String, onClick: () -> Unit) {
    Surface(
        color = Color.White.copy(alpha = 0.2f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick),
    ) {
        Text(
            text,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

// ───────────────────────── Jadval ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScheduleTab() {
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
    var pinScreen by remember { mutableStateOf(settings.pinScreen) }
    var showTopics by remember { mutableStateOf(false) }
    val game = remember { GameStore(context) }
    var dailyGoal by remember { mutableIntStateOf(game.dailyGoal) }
    val topicProgress = remember { WordRepository(context).topicProgress() }
    val reschedule = { AlarmScheduler.scheduleAll(context) }
    val addTime = {
        TimePickerDialog(context, { _, h, m ->
            val t = TimeUtil.format(h, m)
            if (t !in times) {
                times = (times + t).sorted()
                settings.times = times
                reschedule()
            }
        }, 8, 0, true).show()
    }
    // Bir qulf taxminan necha daqiqa oladi.
    val minutes = 5 + (if (storyInLock) 6 else 0) + (if (pronInLock) 3 else 0) +
        (if (shadowInLock) 3 else 0) + (if (dictationInLock) 3 else 0)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TabTitle("Jadval va sozlamalar", "Qachon va qanday dars bilan telefon qulflanadi")

        // ── Qahramon: qulf yoqilgan/oʻchirilgan + vaqtlar
        HeroCard(if (enabled) Brand.gradient else Brush.linearGradient(listOf(Color(0xFF78809A), Color(0xFF5C637A)))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("🔒 Avtomatik qulf", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        // times/enabled oʻzgarsa matn qayta hisoblanadi
                        if (enabled && times.isNotEmpty()) nextLockText(settings) else if (enabled) "Pastdan vaqt qoʻshing" else "Oʻchirilgan — telefon qulflanmaydi",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it; settings.lockEnabled = it; reschedule() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Brand.Indigo,
                        checkedTrackColor = Color.White,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.3f),
                    ),
                )
            }
            Text("Har kuni:", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                times.forEach { t ->
                    Pill("⏰ $t  ✕") { times = times - t; settings.times = times; reschedule() }
                }
                Pill("＋ Vaqt qoʻshish") { addTime() }
            }
            Text(
                "Har qulf ≈ $minutes daqiqa · vaqtni oʻchirish uchun ✕ ni bosing",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // ── Qulfdagi bosqichlar
        SectionTitle("🧩 Qulfda nimalar boʻladi")
        GroupCard {
            SettingRow("📘", Brand.Blue, "Kurs darsi", "Har doim: 6 ta yangi soʻz yoki grammatika + takrorlash (~5 daq)",
                trailing = { Text("doim", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) })
            RowDivider()
            SettingRow("📚", Brand.Violet, "Qulfda Hikoya ham", "Qisqa hikoya + tushunish savollari (~6 daq)", storyInLock) {
                storyInLock = it; settings.storyInLock = it
            }
            RowDivider()
            SettingRow("🗣️", Brand.Coral, "Qulfda Talaffuz ham", "Oʻxshash tovushlarni eshitib ajratish (~3 daq, ovoz kerak)", pronInLock) {
                pronInLock = it; settings.pronInLock = it
            }
            RowDivider()
            SettingRow("🎙️", Brand.Indigo, "Qulfda Shadowing ham", "5 ta gapni tinglab, ovoz chiqarib takrorlash (~3 daq)", shadowInLock) {
                shadowInLock = it; settings.shadowInLock = it
            }
            RowDivider()
            SettingRow("✍️", Brand.Amber, "Qulfda Diktant ham", "5 ta gapni eshitib yozish (~3 daq, ovoz kerak)", dictationInLock) {
                dictationInLock = it; settings.dictationInLock = it
            }
            RowDivider()
            SettingRow(
                "🎮", Green, "Dars oʻrniga mini oʻyin",
                "Qulfda oʻyinni tanlash mumkin: 150+ ball, 60%+ aniqlik kerak",
                gameInLock,
            ) { gameInLock = it; settings.gameInLock = it }
            AnimatedVisibility(gameInLock) {
                Column(Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp)) {
                    Text("Ketma-ket necha marta oʻyin, keyin dars majburiy:", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((v, name) in listOf(1 to "1", 2 to "2", 3 to "3", 0 to "Cheklanmagan")) {
                            FilterChip(selected = gameLimit == v, onClick = { gameLimit = v; settings.gameStreakLimit = v }, label = { Text(name) })
                        }
                    }
                }
            }
        }

        // ── Himoya
        SectionTitle("🛡️ Qulf himoyasi")
        GroupCard {
            SettingRow(
                "📌", Brand.Indigo, "Ekranni mahkamlash",
                "Qulf ekranidan boshqa ilovaga oʻtib boʻlmaydi (Android tasdiq soʻraydi). Kuchliroq: telefon sozlamalari → " +
                    "Xavfsizlik → Ilovani mahkamlash → “Yechishdan oldin PIN soʻrash”.",
                pinScreen,
            ) { pinScreen = it; settings.pinScreen = it }
            RowDivider()
            ChoiceRow(
                "⏳", Brand.Coral, "Maksimal qulf vaqti",
                if (maxLock == 0) "Telefon faqat dars bajarilgach ochiladi. Favqulodda ochish va 112 baribir ishlaydi."
                else "Dars bajarilmasa ham, $maxLock daqiqadan keyin telefon ochiladi.",
                listOf(30 to "30 daq", 60 to "60 daq", 90 to "90 daq", 120 to "120 daq", 0 to "♾️ Cheksiz"),
                maxLock,
            ) { maxLock = it; settings.maxLockMinutes = it }
            RowDivider()
            ChoiceRow(
                "⏭️", Brand.Violet, "Yaqinda mashq qilgan boʻlsa, qulfni oʻtkazish",
                null,
                listOf(0 to "Yoʻq", 30 to "30 daq", 60 to "60 daq", 120 to "120 daq"),
                skipRecent,
            ) { skipRecent = it; settings.skipIfRecentMinutes = it }
            RowDivider()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge("🔑", Brand.Amber, size = 40)
                    Spacer(Modifier.width(12.dp))
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { v ->
                            if (v.length <= 8 && v.all { it.isDigit() }) { pin = v; settings.pin = v }
                        },
                        label = { Text("Nazoratchi PIN (ixtiyoriy)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    if (pin.isEmpty()) "PIN yoʻq: kuniga 1 marta darssiz ochish mumkin."
                    else "PIN oʻrnatilgan: favqulodda ochish faqat PIN bilan (ota-ona nazorati).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 52.dp, top = 4.dp),
                )
            }
        }

        // ── Maqsad va erkin mashq
        SectionTitle("🎯 Maqsad va erkin mashq")
        GroupCard {
            ChoiceRow(
                "🎯", Brand.Coral, "Kunlik XP maqsadi", null,
                listOf(30 to "Yengil · 30", 50 to "Oddiy · 50", 100 to "Jiddiy · 100", 200 to "Kuchli · 200"),
                dailyGoal,
            ) { dailyGoal = it; game.dailyGoal = it }
            RowDivider()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge("🆕", Brand.Blue, size = 40)
                    Spacer(Modifier.width(12.dp))
                    Text("Erkin mashqda yangi soʻzlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("${newWords.toInt()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = newWords,
                    onValueChange = { newWords = it },
                    onValueChangeFinished = { settings.newWordsPerSession = newWords.toInt() },
                    valueRange = 3f..10f,
                    steps = 6,
                    modifier = Modifier.padding(start = 52.dp),
                )
            }
            RowDivider()
            SettingRow(
                "🏷️", Brand.Violet, "Erkin mashq mavzulari",
                "Tanlangan: ${topics.size} / ${topicProgress.size}. Qulf va kurs darslari kurs xaritasi boʻyicha boradi.",
                trailing = { TextButton(onClick = { showTopics = !showTopics }) { Text(if (showTopics) "Yopish" else "Tanlash") } },
            )
            AnimatedVisibility(showTopics) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                ) {
                    topicProgress.forEach { tp ->
                        val selected = tp.key in topics
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) topics - tp.key else topics + tp.key
                                if (next.isNotEmpty()) { topics = next; settings.topics = next }
                            },
                            label = { Text("${tp.label} ${tp.learned}/${tp.total}") },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ───────────────────────── Ruxsatlar ─────────────────────────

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

private class Perm(
    val emoji: String,
    val title: String,
    val desc: String,
    val ok: Boolean,
    val required: Boolean,
    val action: (() -> Unit)?,
)

@Composable
private fun PermStatus(p: Perm) {
    when {
        p.ok -> Surface(color = Green.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
            Text("✓ Yoqilgan", color = Green, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
        }
        p.action != null -> FilledTonalButton(onClick = p.action) { Text("Yoqish") }
        else -> Text("Qoʻlda", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SetupTab(tick: Int) {
    val context = LocalContext.current
    var localTick by remember { mutableIntStateOf(0) }
    var showGuardHelp by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { localTick++ }
    // tick va localTick oʻqilishi qayta chizishni taʼminlaydi
    @Suppress("UNUSED_VARIABLE") val refresh = tick + localTick
    val pkgUri = Uri.parse("package:${context.packageName}")

    val guardOk = LockGuardService.isEnabled(context)
    val overlayOk = Settings.canDrawOverlays(context)
    val required = listOf(
        Perm("🔔", "Bildirishnomalar", "Qulf vaqti kelganda toʻliq ekranli ogohlantirish",
            Build.VERSION.SDK_INT < 33 || context.granted(Manifest.permission.POST_NOTIFICATIONS), true,
            if (Build.VERSION.SDK_INT >= 33) ({ launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) else null),
        Perm("🪟", "Boshqa ilovalar ustida koʻrsatish", "Qulf ekranini fondan ochish uchun", overlayOk, true) {
            context.open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri))
        },
        Perm("⏰", "Aniq vaqtli signallar", "Qulf aynan belgilangan daqiqada ishga tushishi uchun",
            AlarmScheduler.canScheduleExact(context), true,
            if (Build.VERSION.SDK_INT >= 31) ({ context.open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkgUri)) }) else null),
        Perm("🛡️", "Qulf qoʻriqchisi", "Maxsus imkoniyatlar: boshqa ilovaga oʻtilsa, darsga qaytaradi", guardOk, true) {
            context.open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        },
        Perm("🔋", "Batareya cheklovisiz", "Tizim ilovani “uxlatib” qoʻymasligi uchun",
            context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName), true) {
            context.open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri))
        },
    )
    val optional = listOf(
        Perm("🎤", "Mikrofon", "Talaffuz va shadowing mashqlari uchun", context.granted(Manifest.permission.RECORD_AUDIO), false) {
            launcher.launch(Manifest.permission.RECORD_AUDIO)
        },
        Perm("🗑️", "Oʻchirishdan himoya", "Qurilma administratori: ilovani tasodifan oʻchirib boʻlmaydi", AdminReceiver.isAdmin(context), false) {
            context.open(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, AdminReceiver.component(context))
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "NowEnglish oʻchirib tashlanmasligi uchun."),
            )
        },
    )
    val okCount = required.count { it.ok }
    val nextMissing = required.firstOrNull { !it.ok && it.action != null }
    val allOk = okCount == required.size

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TabTitle("Ruxsatlar", "Qulf ishonchli ishlashi uchun telefon ruxsatlari")

        HeroCard(if (allOk) GreenGradient else Brand.warmGradient) {
            Text(
                if (allOk) "✅ Hammasi tayyor" else "⚠️ ${required.size - okCount} ta zarur ruxsat yoqilmagan",
                color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
            )
            Text(
                if (allOk) "Qulf belgilangan vaqtda ishonchli ishga tushadi." else "Har birini bir marta yoqsangiz kifoya — $okCount / ${required.size} tayyor.",
                color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium,
            )
            LinearProgressIndicator(
                progress = { okCount / required.size.toFloat() },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
            )
            if (nextMissing != null) {
                Button(
                    onClick = nextMissing.action!!,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Brand.Coral),
                ) { Text("Keyingisini yoqish: ${nextMissing.title}", fontWeight = FontWeight.SemiBold) }
            }
        }

        SectionTitle("Zarur")
        GroupCard {
            required.forEachIndexed { i, p ->
                if (i > 0) RowDivider()
                SettingRow(p.emoji, if (p.ok) Green else Brand.Coral, p.title, p.desc, trailing = { PermStatus(p) })
                if (p.title == "Qulf qoʻriqchisi" && !guardOk) {
                    TextButton(onClick = { showGuardHelp = !showGuardHelp }, modifier = Modifier.padding(start = 60.dp)) {
                        Text(if (showGuardHelp) "Yopish" else "“Ruxsat rad etildi” chiqyaptimi?")
                    }
                    AnimatedVisibility(showGuardHelp) {
                        Column(Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "1) Pastdagi tugmani bosing — NowEnglish maʼlumotlari ochiladi.\n" +
                                    "2) Yuqori oʻng burchakdagi ⋮ ni bosing.\n" +
                                    "3) “Cheklangan sozlamalarga ruxsat berish”ni tanlang.\n" +
                                    "4) Qaytib, “Qulf qoʻriqchisi”ni yana yoqing.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            FilledTonalButton(onClick = {
                                context.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
                            }) { Text("Ilova sozlamalarini ochish") }
                        }
                    }
                }
            }
        }

        SectionTitle("Ixtiyoriy")
        GroupCard {
            optional.forEachIndexed { i, p ->
                if (i > 0) RowDivider()
                SettingRow(p.emoji, if (p.ok) Green else Brand.Blue, p.title, p.desc, trailing = { PermStatus(p) })
            }
            RowDivider()
            val ownerOk = AdminReceiver.isDeviceOwner(context)
            SettingRow("🏰", if (ownerOk) Green else Brand.Violet, "Qatʼiy kiosk rejimi", "Eng kuchli qulf (Device Owner). Kompyuterdan bir marta:",
                trailing = { PermStatus(Perm("", "", "", ownerOk, false, null)) })
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.padding(start = 68.dp, end = 16.dp, bottom = 14.dp),
            ) {
                Text(
                    "adb shell dpm set-device-owner uz.tilqulf.app/.lock.AdminReceiver",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }

        Button(
            onClick = { LockManager.lock(context) },
            enabled = overlayOk,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("🔒 Qulfni hozir sinab koʻrish") }
        if (!overlayOk) {
            Text(
                "Sinash uchun avval “Boshqa ilovalar ustida koʻrsatish”ni yoqing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
