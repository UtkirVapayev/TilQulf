package uz.tilqulf.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.Certificate
import uz.tilqulf.app.core.Checkpoint
import uz.tilqulf.app.core.CheckpointSession
import uz.tilqulf.app.core.Course
import uz.tilqulf.app.core.Skill
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.CertStore
import uz.tilqulf.app.data.DiagnosticRepository
import uz.tilqulf.app.data.GameStore
import uz.tilqulf.app.speech.Speaker
import java.time.LocalDate

/** Daraja yakuniy imtihoni: kirish → 20 savol → natija (va sertifikat). */
@Composable
internal fun ExamScreen(level: String, modifier: Modifier, onBack: () -> Unit, onCertificate: () -> Unit) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var started by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val session = remember(attempt) { CheckpointSession(level, Checkpoint.questions(DiagnosticRepository(context).bank(), level)) }
    var tick by remember(attempt) { mutableIntStateOf(0) }
    var picked by remember(attempt) { mutableStateOf<String?>(null) }
    var saved by remember(attempt) { mutableStateOf(false) }
    BackHandler { onBack() }

    Column(modifier) {
        ScreenHeader("🏁 ${Course.levelTitle(level)} — yakuniy imtihon", onBack = onBack, close = true)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!started) {
                HeroCard(Brand.gradient) {
                    Text("🎓 Sertifikat imtihoni", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${session.total} ta savol: lugʻat, grammatika, tinglash va oʻqish. Sertifikat uchun kamida " +
                            "${Checkpoint.need(session.total)} ta toʻgʻri javob (80%) kerak. Vaqt cheklanmagan.",
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
                Text("Ovoz yoqilgan boʻlsin — tinglash savollari bor.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { started = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Boshlash") }
                return@Column
            }
            if (tick < 0) return@Column
            val q = session.current
            if (q != null) {
                LaunchedEffect(session.position) { q.speak?.let { speaker.speak(it) } }
                LinearProgressIndicator(progress = { session.position / session.total.toFloat() }, modifier = Modifier.fillMaxWidth())
                Text("Savol ${session.position + 1}/${session.total} · ${q.skill.emoji} ${q.skill.title}", style = MaterialTheme.typography.labelLarge)
                Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                if (q.display.isNotEmpty()) Text(q.display, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                q.speak?.let { audio ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { speaker.speak(audio) }) { Text("🔊 Yana") }
                        OutlinedButton(onClick = { speaker.speak(audio, slow = true) }) { Text("🐢 Sekin") }
                    }
                }
                q.options.forEach { opt ->
                    val chosen = picked
                    OutlinedButton(
                        onClick = { if (picked == null) picked = opt },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        Text(
                            when {
                                chosen == null -> opt
                                opt == q.answer -> "✅ $opt"
                                opt == chosen -> "❌ $opt"
                                else -> opt
                            },
                        )
                    }
                }
                if (picked != null) {
                    Button(onClick = { session.answer(picked!!); picked = null; tick++ }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(if (session.position + 1 < session.total) "Keyingisi →" else "Natijani koʻrish")
                    }
                }
            } else {
                val passed = session.passed
                LaunchedEffect(Unit) {
                    if (!saved) {
                        saved = true
                        if (passed) {
                            val cert = Certificate(level, AppSettings(context).userName, session.correct, session.total, LocalDate.now().toEpochDay())
                            val isNew = CertStore(context).get(level) == null
                            CertStore(context).save(cert)
                            GameStore(context).award(if (isNew) 100 else 20, if (isNew) mapOf("certs" to 1) else emptyMap())
                        } else {
                            GameStore(context).award(10)
                        }
                    }
                }
                Text(
                    if (passed) "🎉 Tabriklaymiz! ${session.correct}/${session.total}" else "Natija: ${session.correct}/${session.total}",
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                )
                Text(
                    if (passed) "Siz ${Course.levelTitle(level)} darajasini tasdiqladingiz. Sertifikatingiz tayyor!"
                    else "Sertifikat uchun ${Checkpoint.need(session.total)} ta kerak edi. Zaif koʻnikmani takrorlab, yana urinib koʻring.",
                )
                GroupCard {
                    Skill.entries.forEach { sk ->
                        val (c, t) = session.breakdown[sk] ?: return@forEach
                        SettingRow(sk.emoji, if (c * 10 >= t * 8) Green else Brand.Coral, sk.title, "$c / $t toʻgʻri")
                    }
                }
                if (passed) {
                    Button(onClick = onCertificate, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("🎓 Sertifikatni koʻrish") }
                } else {
                    Button(onClick = { attempt++; started = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("🔁 Qayta topshirish") }
                }
                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("🗺️ Xaritaga qaytish") }
            }
        }
    }
}

/** Sertifikat rasmi va ulashish tugmasi. */
@Composable
internal fun CertificateScreen(level: String, modifier: Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val cert = remember {
        CertStore(context).get(level)?.let { c -> if (c.name.isBlank()) c.copy(name = AppSettings(context).userName) else c }
    }
    BackHandler { onBack() }
    Column(modifier) {
        ScreenHeader("🎓 Sertifikat · $level", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (cert == null) {
                Text("Bu daraja uchun sertifikat hali yoʻq.")
                return@Column
            }
            val bitmap = remember(cert) { CertificateImage.render(cert).asImageBitmap() }
            Image(
                bitmap, contentDescription = "Sertifikat",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium),
            )
            Button(onClick = { CertificateImage.share(context, cert) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("📤 Ulashish (Telegram, Instagram…)")
            }
            if (cert.name.isBlank()) {
                Text("Maslahat: Sozlamalar → Profil boʻlimida ismingizni kiriting — sertifikatda koʻrinadi.", style = MaterialTheme.typography.bodySmall)
            }
            Text("Tekshirish kodi: ${cert.code}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
