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
import uz.tilqulf.app.core.LessonSession
import uz.tilqulf.app.core.ListeningSection
import uz.tilqulf.app.core.Passage
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.CourseRepository
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.data.ListeningRepository
import uz.tilqulf.app.data.ReadingRepository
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

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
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
        if (!AdminReceiver.isDeviceOwner(this)) return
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
    // Lugʻat darsidan keyingi qoʻshimcha bosqichlar (sozlamaga koʻra): Reading va/yoki Listening.
    val extras: List<Any> = remember {
        val st = AppSettings(context)
        listOfNotNull(
            if (st.readingInLock) ReadingRepository(context).next() else null,
            if (st.listeningInLock) ListeningRepository(context).next() else null,
        )
    }
    var done by remember { mutableStateOf<LessonSession?>(null) }
    var stage by remember { mutableIntStateOf(-1) } // -1 = lugʻat natijasi, 0.. = qoʻshimcha bosqichlar
    var unlocked by remember { mutableStateOf(false) }
    var showEmergency by remember { mutableStateOf(false) }
    fun labelFor(i: Int): String = when {
        i > extras.lastIndex -> "📱 Telefonni ochish"
        extras[i] is ListeningSection -> "🎧 Davom etish: Listening"
        else -> "📖 Davom etish: Reading"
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
                finished == null -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    val courseLesson = remember { CourseRepository(context).progress().next }
                    LessonHost(modifier = Modifier.weight(1f), courseLesson = courseLesson) { s ->
                        done = s
                        if (extras.isEmpty()) {
                            unlocked = true
                            onLessonDone()
                        }
                    }
                }
                current is Passage -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    ReadingScreen(current, labelFor(stage + 1), modifier = Modifier.weight(1f)) { next(stage) }
                }
                current is ListeningSection -> {
                    LockHeader(onCall = onCall, onEmergency = { showEmergency = true })
                    ListeningScreen(current, labelFor(stage + 1), modifier = Modifier.weight(1f)) { next(stage) }
                }
                extras.isNotEmpty() -> ResultView(finished, labelFor(0)) { stage = 0 }
                else -> ResultView(finished, "📱 Telefonni ochish", onClose)
            }
        }
    }
    if (showEmergency) {
        EmergencyDialog(onDismiss = { showEmergency = false }, onUnlocked = onEmergencyUnlocked)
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
                    Text("Darsni tugating — telefon ochiladi", style = MaterialTheme.typography.bodySmall)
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
