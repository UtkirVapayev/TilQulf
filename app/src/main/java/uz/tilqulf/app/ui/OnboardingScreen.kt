package uz.tilqulf.app.ui

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.TimeUtil
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.lock.AlarmScheduler

/**
 * Birinchi ochilishdagi sozlash yoʻriqnomasi: ism → boshlash nuqtasi → kunlik maqsad → qulf jadvali → ruxsatlar.
 * Tugagach [onFinish] chaqiriladi; [startRoute] — kurs marshruti ("map" yoki "placement") yoki null.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingScreen(tick: Int, onFinish: (startRoute: String?) -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    val game = remember { GameStore(context) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(settings.userName) }
    var start by rememberSaveable { mutableStateOf<String?>(null) }
    var goal by remember { mutableIntStateOf(game.dailyGoal) }
    var lockOn by remember { mutableStateOf(settings.lockEnabled) }
    var times by remember { mutableStateOf(settings.times) }
    val perms = rememberPermissions(tick)
    val total = 5
    fun finish() {
        settings.userName = name.trim()
        settings.onboarded = true
        AlarmScheduler.scheduleAll(context)
        onFinish(start)
    }
    BackHandler(enabled = step > 0) { step-- }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row {
            Text("Qadam ${step + 1} / $total", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            TextButton(onClick = { finish() }) { Text("Oʻtkazib yuborish") }
        }
        LinearProgressIndicator(
            progress = { (step + 1) / total.toFloat() },
            strokeCap = StrokeCap.Round,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
        )
        when (step) {
            0 -> {
                HeroCard(Brand.gradient) {
                    Text("👋 Xush kelibsiz!", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "NowEnglish ingliz tilini noldan C2 gacha oʻzbek tilida oʻrgatadi. Telefon belgilangan vaqtda qulflanadi " +
                            "va qisqa darsdan keyin ochiladi — shunday qilib har kuni oʻqiysiz.",
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    label = { Text("Ismingiz") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Ism sertifikatlarda va duellarda koʻrinadi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            1 -> {
                Text("Qayerdan boshlaymiz?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                GroupCard {
                    SettingRow("🌱", Green, "Noldan boshlash", "Alifbo va eng oddiy soʻzlardan", checked = start == "map", trailing = { RadioButton(start == "map", { start = "map" }) }) { start = "map" }
                    RowDivider()
                    SettingRow("🎯", Brand.Blue, "Darajamni aniqlash", "3–5 daqiqalik test — bilganlaringiz oʻtkazib yuboriladi", checked = start == "placement", trailing = { RadioButton(start == "placement", { start = "placement" }) }) { start = "placement" }
                }
            }
            2 -> {
                Text("Kuniga qancha oʻqiysiz?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                GroupCard {
                    for ((g, label, desc) in listOf(
                        Triple(30, "🙂 Yengil · 30 XP", "~5 daqiqa"),
                        Triple(50, "💪 Oddiy · 50 XP", "~10 daqiqa"),
                        Triple(100, "🔥 Jiddiy · 100 XP", "~20 daqiqa"),
                        Triple(200, "🚀 Kuchli · 200 XP", "~40 daqiqa"),
                    )) {
                        SettingRow("⏱️", Brand.Coral, label, desc, checked = goal == g, trailing = { RadioButton(goal == g, { goal = g; game.dailyGoal = g }) }) { goal = g; game.dailyGoal = g }
                    }
                }
            }
            3 -> {
                Text("Dars-qulf jadvali", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Belgilangan vaqtda telefon qulflanadi va dars tugagach ochiladi. Keyin “Jadval” boʻlimida oʻzgartirasiz.", style = MaterialTheme.typography.bodyMedium)
                GroupCard {
                    SettingRow("🔒", Brand.Indigo, "Avtomatik qulf", if (lockOn) "Yoqilgan" else "Oʻchirilgan", lockOn) {
                        lockOn = it; settings.lockEnabled = it
                    }
                }
                if (lockOn) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        times.forEach { t ->
                            FilterChip(selected = true, onClick = { times = times - t; settings.times = times }, label = { Text("⏰ $t  ✕") })
                        }
                        FilterChip(selected = false, onClick = {
                            TimePickerDialog(context, { _, h, m ->
                                val t = TimeUtil.format(h, m)
                                if (t !in times) { times = (times + t).sorted(); settings.times = times }
                            }, 8, 0, true).show()
                        }, label = { Text("＋ Vaqt qoʻshish") })
                    }
                    Text("Maslahat: kuniga 2–3 vaqt (masalan ertalab, tushlik va kechqurun).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            else -> {
                Text("Ruxsatlar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Qulf ishonchli ishlashi uchun quyidagilarni yoqing. Har birini bir marta yoqish kifoya.", style = MaterialTheme.typography.bodyMedium)
                PermissionsCard(perms, startExpanded = true)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 0) {
                OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Orqaga") }
            }
            Button(
                onClick = { if (step < total - 1) step++ else finish() },
                enabled = step != 1 || start != null,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
            ) { Text(if (step < total - 1) "Keyingi" else "✅ Boshlash") }
        }
    }
}
