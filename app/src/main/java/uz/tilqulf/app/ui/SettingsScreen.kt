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
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import uz.tilqulf.app.core.TimeUtil
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.BackupStore
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.WordRepository
import uz.tilqulf.app.lock.AdminReceiver
import uz.tilqulf.app.lock.AlarmScheduler
import uz.tilqulf.app.lock.LockGuardService
import uz.tilqulf.app.lock.LockManager
import uz.tilqulf.app.lock.ReminderReceiver
import uz.tilqulf.app.speech.Speaker
import java.time.LocalDate

internal fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

internal fun Context.openSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: Exception) {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        } catch (_: Exception) {
        }
    }
}

internal class Perm(
    val emoji: String,
    val title: String,
    val desc: String,
    val ok: Boolean,
    val required: Boolean,
    val action: (() -> Unit)?,
)

/** Qulf uchun kerakli ruxsatlar holati. [refresh] oʻzgarsa qayta hisoblanadi (ilovaga qaytilganda). */
@Composable
internal fun rememberPermissions(refresh: Int): List<Perm> {
    val context = LocalContext.current
    var localTick by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { localTick++ }
    @Suppress("UNUSED_VARIABLE") val r = refresh + localTick
    val pkgUri = Uri.parse("package:${context.packageName}")
    return listOf(
        Perm("🔔", "Bildirishnomalar", "Qulf vaqti va kunlik eslatma uchun",
            Build.VERSION.SDK_INT < 33 || context.granted(Manifest.permission.POST_NOTIFICATIONS), true,
            if (Build.VERSION.SDK_INT >= 33) ({ launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) else null),
        Perm("🪟", "Boshqa ilovalar ustida", "Qulf ekranini fondan ochish uchun", Settings.canDrawOverlays(context), true) {
            context.openSafely(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri))
        },
        Perm("⏰", "Aniq vaqtli signallar", "Qulf aynan belgilangan daqiqada boshlanishi uchun",
            AlarmScheduler.canScheduleExact(context), true,
            if (Build.VERSION.SDK_INT >= 31) ({ context.openSafely(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkgUri)) }) else null),
        Perm("🛡️", "Qulf qoʻriqchisi", "Boshqa ilovaga oʻtilsa, darsga qaytaradi", LockGuardService.isEnabled(context), true) {
            context.openSafely(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        },
        Perm("🔋", "Batareya cheklovisiz", "Tizim ilovani “uxlatib” qoʻymasligi uchun",
            context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName), true) {
            context.openSafely(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri))
        },
        Perm("🎤", "Mikrofon", "Talaffuz bahosi va shadowing uchun", context.granted(Manifest.permission.RECORD_AUDIO), false) {
            launcher.launch(Manifest.permission.RECORD_AUDIO)
        },
        Perm("🗑️", "Oʻchirishdan himoya", "Ilovani tasodifan oʻchirib boʻlmaydi", AdminReceiver.isAdmin(context), false) {
            context.openSafely(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, AdminReceiver.component(context))
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "NowEnglish oʻchirib tashlanmasligi uchun."),
            )
        },
    )
}

@Composable
internal fun PermStatus(p: Perm) {
    when {
        p.ok -> Surface(color = Green.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
            Text("✓", color = Green, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        }
        p.action != null -> FilledTonalButton(onClick = p.action) { Text("Yoqish") }
        else -> Text("Qoʻlda", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Ixcham ruxsatlar qatori: belgi + nom + holat. */
@Composable
private fun PermRow(p: Perm) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        EmojiBadge(p.emoji, if (p.ok) Green else if (p.required) Brand.Coral else Brand.Blue, size = 34)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.title + if (p.required) "" else " · ixtiyoriy", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(p.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        PermStatus(p)
    }
}

/** Ruxsatlar holati: qisqa xulosa + (bosilsa) roʻyxat. Sozlamalar va yoʻriqnomada ishlatiladi. */
@Composable
internal fun PermissionsCard(perms: List<Perm>, startExpanded: Boolean = false) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(startExpanded) }
    var showGuardHelp by remember { mutableStateOf(false) }
    val required = perms.filter { it.required }
    val okCount = required.count { it.ok }
    val allOk = okCount == required.size
    val next = required.firstOrNull { !it.ok && it.action != null }
    GroupCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiBadge(if (allOk) "✅" else "⚠️", if (allOk) Green else Brand.Coral, size = 40)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Ruxsatlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (allOk) "Hammasi tayyor — qulf ishonchli ishlaydi" else "$okCount / ${required.size} zarur ruxsat yoqilgan",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (allOk) Green else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Yopish" else "Batafsil") }
            }
            LinearProgressIndicator(
                progress = { okCount / required.size.toFloat() },
                color = if (allOk) Green else Brand.Coral,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
            )
            if (next != null) {
                Button(onClick = next.action!!, modifier = Modifier.fillMaxWidth()) { Text("Yoqish: ${next.title}") }
            }
        }
        AnimatedVisibility(expanded) {
            Column(Modifier.padding(bottom = 8.dp)) {
                perms.forEach { p ->
                    PermRow(p)
                    if (p.title == "Qulf qoʻriqchisi" && !p.ok) {
                        TextButton(onClick = { showGuardHelp = !showGuardHelp }, modifier = Modifier.padding(start = 54.dp)) {
                            Text(if (showGuardHelp) "Yopish" else "“Ruxsat rad etildi” chiqyaptimi?")
                        }
                        AnimatedVisibility(showGuardHelp) {
                            Column(Modifier.padding(start = 62.dp, end = 16.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "1) Pastdagi tugma → NowEnglish maʼlumotlari.\n2) Yuqori oʻngdagi ⋮ ni bosing.\n" +
                                        "3) “Cheklangan sozlamalarga ruxsat berish”.\n4) Qaytib, “Qulf qoʻriqchisi”ni yoqing.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                FilledTonalButton(onClick = {
                                    context.openSafely(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                                }) { Text("Ilova maʼlumotlarini ochish") }
                            }
                        }
                    }
                }
                Text(
                    "Eng kuchli qulf (Device Owner), kompyuterdan bir marta:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text(
                        "adb shell dpm set-device-owner uz.tilqulf.app/.lock.AdminReceiver",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsTab(tick: Int, onOnboarding: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    val perms = rememberPermissions(tick)
    val game = remember { GameStore(context) }
    var name by remember { mutableStateOf(settings.userName) }
    var dailyGoal by remember { mutableIntStateOf(game.dailyGoal) }
    var newWords by remember { mutableFloatStateOf(settings.newWordsPerSession.toFloat()) }
    var topics by remember { mutableStateOf(settings.topics) }
    var showTopics by remember { mutableStateOf(false) }
    val topicProgress = remember { WordRepository(context).topicProgress() }
    var rate by remember { mutableFloatStateOf(settings.speechRate) }
    var accent by remember { mutableStateOf(settings.accent) }
    var reminder by remember { mutableStateOf(settings.reminderEnabled) }
    var reminderTime by remember { mutableStateOf(settings.reminderTime) }
    var confirmReset by remember { mutableStateOf(false) }
    val speaker = remember(accent, rate) { Speaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            val ok = runCatching { context.contentResolver.openOutputStream(uri)?.use { BackupStore.export(context, it) } != null }.getOrDefault(false)
            Toast.makeText(context, if (ok) "✅ Zaxira nusxa saqlandi" else "Saqlab boʻlmadi", Toast.LENGTH_LONG).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val ok = runCatching { context.contentResolver.openInputStream(uri)?.use { BackupStore.import(context, it) } == true }.getOrDefault(false)
            Toast.makeText(context, if (ok) "✅ Progress tiklandi — ilovani qayta oching" else "Bu NowEnglish zaxira fayli emas", Toast.LENGTH_LONG).show()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TabTitle("Sozlamalar", "Ruxsatlar, oʻqish, ovoz, koʻrinish va maʼlumotlar")

        // ── Ruxsatlar (ixcham)
        PermissionsCard(perms)

        // ── Profil
        SectionTitle("👤 Profil")
        GroupCard {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                EmojiBadge("👤", Brand.Blue, size = 40)
                Spacer(Modifier.width(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { v -> name = v.take(30); settings.userName = name },
                    label = { Text("Ismingiz (sertifikat va duel uchun)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // ── Oʻqish
        SectionTitle("🎯 Oʻqish")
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
                "Tanlangan: ${topics.size} / ${topicProgress.size}. Kurs darslari kurs xaritasi boʻyicha boradi.",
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
                                val n = if (selected) topics - tp.key else topics + tp.key
                                if (n.isNotEmpty()) { topics = n; settings.topics = n }
                            },
                            label = { Text("${tp.label} ${tp.learned}/${tp.total}") },
                        )
                    }
                }
            }
        }

        // ── Eslatma
        SectionTitle("🔔 Eslatma")
        GroupCard {
            SettingRow(
                "🔔", Brand.Amber, "Kunlik eslatma",
                "Shu vaqtgacha bugun mashq qilmasangiz, seriya uzilmasin deb eslatadi",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (reminder) {
                            TextButton(onClick = {
                                val t = TimeUtil.parseHhMm(reminderTime)
                                TimePickerDialog(context, { _, h, m ->
                                    reminderTime = TimeUtil.format(h, m); settings.reminderTime = reminderTime
                                    ReminderReceiver.schedule(context)
                                }, t?.hour ?: 20, t?.minute ?: 0, true).show()
                            }) { Text(reminderTime, style = MaterialTheme.typography.titleMedium) }
                        }
                        Switch(checked = reminder, onCheckedChange = {
                            reminder = it; settings.reminderEnabled = it; ReminderReceiver.schedule(context)
                        })
                    }
                },
            )
        }

        // ── Ovoz
        SectionTitle("🔊 Ovoz")
        GroupCard {
            ChoiceRow(
                "🐢", Brand.Indigo, "Talaffuz tezligi", null,
                listOf(0.7f to "Sekin", 0.85f to "Oʻrtacha", 0.95f to "Oddiy", 1.1f to "Tez"),
                rate,
            ) { rate = it; settings.speechRate = it }
            RowDivider()
            ChoiceRow(
                "🌍", Brand.Violet, "Aksent", "Telefonda shu ovoz oʻrnatilmagan boʻlsa, standart ovoz ishlatiladi.",
                listOf("US" to "🇺🇸 Amerika", "GB" to "🇬🇧 Britaniya"),
                accent,
            ) { accent = it; settings.accent = it }
            RowDivider()
            SettingRow(
                "▶️", Brand.Blue, "Ovozni sinash", "“Practice makes perfect.”",
                trailing = { FilledTonalButton(onClick = { speaker.speak("Practice makes perfect.") }) { Text("Eshitish") } },
            )
        }

        // ── Koʻrinish
        SectionTitle("🎨 Koʻrinish")
        GroupCard {
            ChoiceRow(
                "🌗", Brand.Indigo, "Mavzu", null,
                listOf(0 to "📱 Telefon bilan", 1 to "☀️ Yorugʻ", 2 to "🌙 Qorongʻi"),
                ThemeState.mode.coerceAtLeast(0),
            ) { ThemeState.mode = it; settings.themeMode = it }
        }

        // ── Maʼlumotlar
        SectionTitle("💾 Maʼlumotlar")
        GroupCard {
            SettingRow(
                "📤", Green, "Zaxira nusxa saqlash",
                "Butun progress bitta faylga (Telegram, Drive yoki xotiraga). Telefon almashtirsangiz shu fayldan tiklaysiz.",
                trailing = { FilledTonalButton(onClick = { exportLauncher.launch("NowEnglish-${LocalDate.now()}.txt") }) { Text("Saqlash") } },
            )
            RowDivider()
            SettingRow(
                "📥", Brand.Blue, "Zaxiradan tiklash", "Avval saqlangan fayldan progressni qaytarish",
                trailing = { OutlinedButton(onClick = { importLauncher.launch(arrayOf("text/plain", "*/*")) }) { Text("Tiklash") } },
            )
            RowDivider()
            SettingRow(
                "🗑️", MaterialTheme.colorScheme.error, "Progressni nolga tushirish", "Soʻzlar, darslar, XP — hammasi oʻchadi. Sozlamalar qoladi.",
                trailing = {
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Oʻchirish") }
                },
            )
        }

        // ── Ilova haqida
        SectionTitle("ℹ️ Ilova haqida")
        GroupCard {
            SettingRow("📱", Brand.Blue, "NowEnglish $version", "Ingliz tili 0 → C2, oʻzbek tilida. Internet talab qilinmaydi.")
            RowDivider()
            SettingRow(
                "⬇️", Green, "Yangi versiyani yuklab olish", "Eng soʻnggi NowEnglish.apk (brauzerda ochiladi)",
                trailing = {
                    FilledTonalButton(onClick = {
                        context.openSafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/UtkirVapayev/TilQulf/releases/latest")))
                    }) { Text("Ochish") }
                },
            )
            RowDivider()
            SettingRow(
                "🧭", Brand.Violet, "Sozlash yoʻriqnomasi", "Birinchi ochilishdagi qadamlarni qayta koʻrish",
                trailing = { OutlinedButton(onClick = onOnboarding) { Text("Ochish") } },
            )
            RowDivider()
            SettingRow(
                "📚", Brand.Blue, "Lugʻat manbalari",
                "Soʻz darajalari: CEFR-J Vocabulary Profile 1.5 (© Tono Lab, TUFS) va " +
                    "Octanove C1/C2 Vocabulary Profile (CC BY-SA 4.0). Tarjima va misollar — NowEnglish.",
            )
        }

        Button(
            onClick = { LockManager.lock(context) },
            enabled = Settings.canDrawOverlays(context),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text("🔒 Qulfni hozir sinab koʻrish") }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Progress oʻchirilsinmi?") },
            text = { Text("Barcha natijalar qaytarib boʻlmas tarzda oʻchadi. Avval zaxira nusxa saqlashni tavsiya qilamiz.") },
            confirmButton = {
                TextButton(onClick = {
                    BackupStore.resetProgress(context)
                    confirmReset = false
                    Toast.makeText(context, "Progress nolga tushirildi", Toast.LENGTH_LONG).show()
                }) { Text("Ha, oʻchirish", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Bekor qilish") } },
        )
    }
}
