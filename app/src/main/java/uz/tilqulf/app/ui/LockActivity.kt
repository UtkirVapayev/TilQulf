package uz.tilqulf.app.ui

import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import uz.tilqulf.app.core.StarterLesson
import uz.tilqulf.app.data.GrammarRepository
import uz.tilqulf.app.core.LockGame
import uz.tilqulf.app.core.MiniGame
import uz.tilqulf.app.core.game
import uz.tilqulf.app.data.MiniGameStore
import uz.tilqulf.app.speech.Speaker
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.MinimalSet
import uz.tilqulf.app.core.Story
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.CourseRepository
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.PronRepository
import uz.tilqulf.app.data.StoryRepository
import uz.tilqulf.app.lock.AdminReceiver
import uz.tilqulf.app.lock.LockManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Qulf ekrani: telefon qulflanganda ochiladi va dars tugamaguncha yopilmaydi.
 * Orqaga tugmasi oʻchirilgan; boshqa ilovaga oʻtishga LockGuardService yoʻl qoʻymaydi;
 * qurilma egasi (Device Owner) rejimida haqiqiy kiosk (Lock Task) ishlatiladi.
 */
class LockActivity : ComponentActivity() {
    private var completedHere = false
    private var pinAsked = false

    companion object {
        const val EXTRA_WAKE = "wake"
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        applyWake(intent)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Qulf paytida orqaga qaytish taqiqlangan; dars tugagach esa yopish mumkin.
                if (completedHere || !LockManager.isLocked(this@LockActivity)) finish()
            }
        })
        if (!LockManager.isLocked(this)) {
            finish()
            return
        }
        setContent {
            TilQulfTheme {
                LockScreen(
                    onLessonDone = {
                        completedHere = true
                        LockManager.unlock(this, completed = true)
                        GameStore(this).award(Xp.LOCK_BONUS, mapOf("locks" to 1))
                        exitKiosk()
                    },
                    onClose = { finish() },
                    onEmergencyUnlocked = {
                        exitKiosk()
                        finish()
                    },
                    onCall = { dial() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyWake(intent)
    }

    /**
     * Ekranni faqat rejalashtirilgan qulf vaqtida yoqamiz. Bir necha soniyadan keyin bayroq olib tashlanadi:
     * aks holda ekran oʻchirilganda (quvvat tugmasi) Android uni qayta yoqib yuboradi.
     */
    @Suppress("DEPRECATION")
    private fun applyWake(intent: Intent?) {
        val wake = intent?.getBooleanExtra(EXTRA_WAKE, false) == true
        setTurnOn(wake)
        if (wake) window.decorView.postDelayed({ setTurnOn(false) }, 3000)
    }

    @Suppress("DEPRECATION")
    private fun setTurnOn(on: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setTurnScreenOn(on)
        } else if (on) {
            window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
    }

    override fun onResume() {
        super.onResume()
        if (completedHere) return
        if (!LockManager.isLocked(this)) {
            exitKiosk()
            finish()
        } else {
            enterKiosk()
        }
    }

    private fun dial() {
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
        } catch (_: Exception) {
        }
    }

    private fun enterKiosk() {
        if (!AdminReceiver.isDeviceOwner(this)) {
            // Oddiy rejim: Android'ning ekranni mahkamlash funksiyasi (foydalanuvchi tasdiqlaydi).
            // Bir qulf davomida faqat bir marta soʻraymiz: rad etilsa, dialog qayta-qayta chiqmasin.
            if (AppSettings(this).pinScreen && !pinAsked) {
                pinAsked = true
                try {
                    val am = getSystemService(ActivityManager::class.java)
                    if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) startLockTask()
                } catch (_: Exception) {
                }
            }
            return
        }
        try {
            val dpm = getSystemService(DevicePolicyManager::class.java)
            val admin = AdminReceiver.component(this)
            val pkgs = mutableListOf(packageName)
            getSystemService(TelecomManager::class.java)?.defaultDialerPackage?.let { pkgs += it }
            dpm.setLockTaskPackages(admin, pkgs.toTypedArray())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dpm.setLockTaskFeatures(
                    admin,
                    DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS or
                        DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO,
                )
            }
            val am = getSystemService(ActivityManager::class.java)
            if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) startLockTask()
        } catch (_: Exception) {
        }
    }

    private fun exitKiosk() {
        try {
            val am = getSystemService(ActivityManager::class.java)
            if (am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) stopLockTask()
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun LockScreen(
    onLessonDone: () -> Unit,
    onClose: () -> Unit,
    onEmergencyUnlocked: () -> Unit,
    onCall: () -> Unit,
) {
    val context = LocalContext.current
    // Darsdan keyingi qoʻshimcha bosqichlar (sozlamaga koʻra): hikoya va/yoki talaffuz mashqi.
    val extras: List<Any> = remember {
        val st = AppSettings(context)
        listOfNotNull(
            if (st.grammarInLock) GrammarRepository(context).nextForLock() else null,
            if (st.storyInLock) StoryRepository(context).next() else null,
            if (st.pronInLock) PronRepository(context).next() else null,
            if (st.shadowInLock) EXTRA_SHADOW else null,
            if (st.dictationInLock) EXTRA_DICTATION else null,
        )
    }
    var done by remember { mutableStateOf<LessonOutcome?>(null) }
    var stage by remember { mutableIntStateOf(-1) } // -1 = lugʻat natijasi, 0.. = qoʻshimcha bosqichlar
    var unlocked by remember { mutableStateOf(false) }
    var byGame by remember { mutableStateOf(false) }
    var showEmergency by remember { mutableStateOf(false) }
    // null — tanlov ekrani; "lesson" — kurs darsi; "game" — mini oʻyin. Sozlamada oʻchirilgan boʻlsa — darhol dars.
    var mode by remember { mutableStateOf(if (AppSettings(context).gameInLock) null else "lesson") }
    fun labelFor(i: Int): String = when {
        i > extras.lastIndex -> "📱 Telefonni ochish"
        extras[i] is StarterLesson -> "📐 Davom etish: Grammatika"
        extras[i] is MinimalSet -> "🗣️ Davom etish: Talaffuz"
        extras[i] == EXTRA_SHADOW -> "🎙️ Davom etish: Shadowing"
        extras[i] == EXTRA_DICTATION -> "✍️ Davom etish: Diktant"
        else -> "📚 Davom etish: Hikoya"
    }
    fun next(from: Int) {
        if (from + 1 <= extras.lastIndex) {
            stage = from + 1
        } else {
            if (!unlocked) {
                unlocked = true
                onLessonDone()
            }
            onClose()
        }
    }
    Scaffold { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding()) {
            val finished = done
            val current = extras.getOrNull(stage)
            when {
                finished == null && mode == null -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    LockChoice(Modifier.weight(1f), onLesson = { mode = "lesson" }, onGame = { mode = "game" })
                }
                finished == null && mode == "game" -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    LockGameHost(Modifier.weight(1f), onBack = { mode = null }) { s ->
                        AppSettings(context).let { it.gameStreak = LockGame.nextStreak(it.gameStreak, byGame = true) }
                        // Oʻyin bilan ochishda qoʻshimcha bosqichlar (hikoya, talaffuz…) yoʻq — shart yuqori ball.
                        byGame = true
                        done = s
                        unlocked = true
                        onLessonDone()
                    }
                }
                finished == null -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    val courseLesson = remember { CourseRepository(context).progress().next }
                    CourseLessonHost(courseLesson, Modifier.weight(1f)) { s ->
                        AppSettings(context).gameStreak = 0
                        done = s
                        if (extras.isEmpty()) {
                            unlocked = true
                            onLessonDone()
                        }
                    }
                }
                current is StarterLesson -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    key(current.id) { StarterHost(current, Modifier.weight(1f)) { next(stage) } }
                }
                current is Story -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    key(current.id) { LockStory(current, labelFor(stage + 1), Modifier.weight(1f)) { next(stage) } }
                }
                current == EXTRA_SHADOW -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    key(stage) { LockShadow(labelFor(stage + 1), Modifier.weight(1f)) { next(stage) } }
                }
                current == EXTRA_DICTATION -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    key(stage) { LockDictation(labelFor(stage + 1), Modifier.weight(1f)) { next(stage) } }
                }
                current is MinimalSet -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    key(current.id) { LockPron(current, labelFor(stage + 1), Modifier.weight(1f)) { next(stage) } }
                }
                extras.isNotEmpty() && !byGame -> ResultView(finished, labelFor(0)) { stage = 0 }
                else -> ResultView(finished, "📱 Telefonni ochish", onClose)
            }
        }
    }
    if (showEmergency) {
        EmergencyDialog(onDismiss = { showEmergency = false }, onUnlocked = onEmergencyUnlocked)
    }
}

private const val EXTRA_SHADOW = "shadow"
private const val EXTRA_DICTATION = "dictation"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LockChoice(modifier: Modifier, onLesson: () -> Unit, onGame: () -> Unit) {
    val context = LocalContext.current
    val next = remember {
        val repo = CourseRepository(context)
        repo.progress().next?.let { l -> repo.units.firstOrNull { l in it.lessons }?.let { u -> "${u.emoji} ${u.title} · ${l.title}" } }
    }
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Bugungi vazifani tanlang", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(onClick = onLesson, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("📘 Kurs darsi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Navbatdagi: ${next ?: "takrorlash darsi"}", style = MaterialTheme.typography.bodyMedium)
                Text("Yangi soʻz va qoidalar — eng foydali tanlov (5–10 daqiqa).", style = MaterialTheme.typography.bodySmall)
            }
        }
        val settings = remember { AppSettings(context) }
        val streak = settings.gameStreak
        val limit = settings.gameStreakLimit
        val gameAllowed = LockGame.allowed(streak, limit)
        Card(onClick = onGame, enabled = gameAllowed, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("🎮 Mini oʻyin", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (!gameAllowed) {
                    Text(
                        "🔒 Oldingi $streak marta oʻyin bilan ochildi — bu safar kurs darsi majburiy. Darsdan keyin oʻyin yana ochiladi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (limit > 0) {
                    Text("Ketma-ket yana ${limit - streak} marta tanlash mumkin, keyin dars majburiy.", style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    "Bitta oʻyinda kamida ${LockGame.TARGET} ball toʻplang (aniqlik ${(LockGame.MIN_ACCURACY * 100).toInt()}%+). " +
                        "Oʻtsangiz telefon darhol ochiladi — qoʻshimcha mashqlar yoʻq (1–1,5 daqiqa, urinishlar cheklanmagan).",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Qulfdagi mini oʻyin: oʻyinni tanlash → oʻynash → shart bajarilsa natija, aks holda qayta urinish. */
@Composable
private fun LockGameHost(modifier: Modifier, onBack: () -> Unit, onPassed: (LessonOutcome) -> Unit) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var game by remember { mutableStateOf<MiniGame?>(null) }
    var round by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf<String?>(null) }
    val g = game
    if (g != null) {
        key(g, round) {
            GamePlay(g, speaker, modifier, onQuit = { game = null }) { s ->
                MiniGameStore(context).record(g, s.score)
                val reward = GameStore(context).award(Xp.game(s.correct), mapOf("games" to 1), mapOf("best_combo" to s.bestCombo))
                if (LockGame.passed(s.score, s.accuracy)) {
                    onPassed(
                        LessonOutcome(
                            s.accuracy, null, reward,
                            "${g.emoji} ${g.title}: ${s.score} ball (kerak edi: ${LockGame.TARGET}) · ✅ ${s.correct} · ❌ ${s.wrong}",
                            false,
                        ),
                    )
                } else {
                    failed = "${g.emoji} ${g.title}: ${s.score} ball. " + LockGame.verdict(s.score, s.accuracy)
                    game = null
                }
            }
        }
        return
    }
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader("🎮 Oʻyinni tanlang", onBack = onBack)
        Text("Maqsad: ${LockGame.TARGET} ball. Ketma-ket toʻgʻri javoblar kombo bonus beradi.", style = MaterialTheme.typography.bodyMedium)
        failed?.let {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                Text("$it. Yana urinib koʻring!", modifier = Modifier.padding(14.dp))
            }
        }
        for (m in MiniGame.entries) {
            OutlinedButton(
                onClick = { failed = null; game = m; round++ },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text("${m.emoji}  ${m.title} · ${m.seconds} s") }
        }
    }
}

@Composable
private fun LockHeader(onCall: () -> Unit, onEmergency: () -> Unit) {
    val context = LocalContext.current
    val autoAt = remember { LockManager.autoUnlockAt(context) }
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = null)
                Column(Modifier.weight(1f)) {
                    Text("Telefon qulflangan", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("Vazifani bajaring — telefon ochiladi", style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (autoAt != null) {
                    val t = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(autoAt))
                    Text("Avto-ochilish: $t", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                } else {
                    Text("", modifier = Modifier.weight(1f))
                }
                TextButton(onClick = onCall) { Text("📞 112") }
                TextButton(onClick = onEmergency) { Text("Favqulodda") }
            }
        }
    }
}

@Composable
private fun EmergencyDialog(onDismiss: () -> Unit, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    val needPin = settings.pin.isNotEmpty()
    val available = needPin || LockManager.emergencyAvailableToday(context)
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Favqulodda ochish") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    needPin -> {
                        Text("Nazoratchi (ota-ona) PIN kodini kiriting.")
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it; wrong = false },
                            singleLine = true,
                            isError = wrong,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            label = { Text(if (wrong) "Notoʻgʻri PIN" else "PIN") },
                        )
                    }
                    available -> Text(
                        "PIN oʻrnatilmagan. Darssiz ochish kuniga faqat 1 marta mumkin. Hozir ishlatasizmi?",
                    )
                    else -> Text(
                        "Bugungi favqulodda ochish ishlatib boʻlingan. Darsni tugating yoki avtomatik ochilishni kuting.",
                    )
                }
            }
        },
        confirmButton = {
            if (available) {
                TextButton(onClick = {
                    if (needPin) {
                        if (pin == settings.pin) {
                            LockManager.unlock(context, completed = false)
                            onUnlocked()
                        } else {
                            wrong = true
                        }
                    } else {
                        LockManager.useEmergency(context)
                        onUnlocked()
                    }
                }) { Text("Ochish") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Bekor qilish") } },
    )
}
