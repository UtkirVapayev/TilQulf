package uz.tilqulf.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.Course
import uz.tilqulf.app.core.CourseLesson
import uz.tilqulf.app.core.LevelQuiz
import uz.tilqulf.app.core.PlacementSession
import uz.tilqulf.app.core.QuizQuestion
import uz.tilqulf.app.data.CertStore
import uz.tilqulf.app.data.CourseRepository
import uz.tilqulf.app.data.WordRepository
import uz.tilqulf.app.lock.LockManager
import uz.tilqulf.app.speech.Speaker

/**
 * Kurs boʻlimi navigatsiyasi. Marshrutlar: "map", "lesson:<id>", "placement", "test:<daraja>".
 */
@Composable
fun CourseHost(route: String, onRoute: (String) -> Unit, onExit: () -> Unit) {
    Scaffold { pad ->
        val m = Modifier.padding(pad).fillMaxSize().imePadding()
        when {
            route.startsWith("lesson:") -> CourseLessonScreen(route.removePrefix("lesson:"), m) { onRoute("map") }
            route == "placement" -> PlacementScreen(m, onDone = { onRoute("map") }, onExit = onExit)
            route.startsWith("test:") -> LevelTestScreen(route.removePrefix("test:"), m) { onRoute("map") }
            route.startsWith("exam:") -> {
                val lv = route.removePrefix("exam:")
                ExamScreen(lv, m, onBack = { onRoute("map") }, onCertificate = { onRoute("cert:$lv") })
            }
            route.startsWith("cert:") -> CertificateScreen(route.removePrefix("cert:"), m) { onRoute("map") }
            else -> {
                BackHandler { onExit() }
                CourseMap(m, onBack = onExit, onLesson = { onRoute("lesson:${it.id}") }, onTest = { onRoute(it) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun CourseMap(modifier: Modifier, onBack: () -> Unit, onLesson: (CourseLesson) -> Unit, onTest: (String) -> Unit) {
    val context = LocalContext.current
    val repo = remember { CourseRepository(context) }
    val progress = remember { repo.progress() }
    val next = progress.next
    val certs = remember { CertStore(context).all() }
    Column(modifier) {
        ScreenHeader("🗺️ Kurs xaritasi: 0 → C2", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (next != null) {
                Button(onClick = { onLesson(next) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    val unit = repo.units.first { u -> u.lessons.any { it.id == next.id } }
                    Text("▶ Davom etish: ${unit.emoji} ${unit.title} · ${next.title}")
                }
            }
            for (level in Course.levels) {
                val units = repo.units.filter { it.level == level.code }
                val all = units.flatMap { it.lessons }
                val done = progress.doneCount(all)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(level.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(level.description, style = MaterialTheme.typography.bodySmall)
                        if (all.isEmpty()) {
                            Text("🚧 Tez kunda — keyingi bosqichlarda qoʻshiladi", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Text("$done / ${all.size} dars", style = MaterialTheme.typography.bodyMedium)
                            LinearProgressIndicator(progress = { done.toFloat() / all.size }, modifier = Modifier.fillMaxWidth())
                            // Oʻtkazish testi lugʻatga asoslangan: soʻzlar yetarli boʻlgan darajalardagina.
                            if (done < all.size && all.sumOf { it.words.size } >= 15) {
                                TextButton(onClick = { onTest("test:${level.code}") }) { Text("⏭ Bilaman — test bilan oʻtkazib yuborish") }
                            }
                        }
                    }
                }
                if (level.code != "PRE" && all.isNotEmpty()) {
                    val cert = certs.firstOrNull { it.level == level.code }
                    val ready = done >= all.size
                    Card(
                        onClick = { onTest(if (cert != null) "cert:${level.code}" else "exam:${level.code}") },
                        enabled = ready || cert != null,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (cert != null) "🎓" else if (ready) "🏁" else "🔒", style = MaterialTheme.typography.headlineMedium)
                            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                                Text("${level.code} yakuniy imtihoni", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    when {
                                        cert != null -> "Sertifikat olingan: ${cert.percent}% · bosib koʻring"
                                        ready -> "Tayyor! 20 savol, 80% — sertifikat"
                                        else -> "Darajadagi barcha darslardan keyin ochiladi (${all.size - done} ta qoldi)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
                for (u in units) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${u.emoji} ${u.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (l in u.lessons) {
                                    LessonDot(
                                        number = u.lessons.indexOf(l) + 1,
                                        stars = progress.starsOf(l),
                                        isNext = l.id == next?.id,
                                        unlocked = progress.isUnlocked(l),
                                    ) { onLesson(l) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonDot(number: Int, stars: Int?, isNext: Boolean, unlocked: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val label = when {
            !unlocked -> "🔒"
            isNext -> "▶"
            else -> "$number"
        }
        if (isNext) {
            Button(onClick = onClick, shape = CircleShape, modifier = Modifier.size(56.dp), contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Text(label)
            }
        } else {
            OutlinedButton(
                onClick = onClick,
                enabled = unlocked,
                shape = CircleShape,
                modifier = Modifier.size(56.dp),
                contentPadding = ButtonDefaults.TextButtonContentPadding,
            ) { Text(label) }
        }
        Text(
            when (stars) {
                null -> " "
                0 -> "⏭"
                else -> "⭐".repeat(stars)
            },
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun CourseLessonScreen(lessonId: String, modifier: Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CourseRepository(context) }
    val lesson = remember(lessonId) { repo.lesson(lessonId) }
    val unit = remember(lessonId) { repo.units.firstOrNull { u -> u.lessons.any { it.id == lessonId } } }
    var done by remember { mutableStateOf<LessonOutcome?>(null) }
    BackHandler { onBack() }
    Column(modifier) {
        val finished = done
        if (lesson == null) {
            Text("Dars topilmadi", modifier = Modifier.padding(16.dp))
            Button(onClick = onBack, modifier = Modifier.padding(16.dp)) { Text("Xaritaga qaytish") }
        } else if (finished == null) {
            ScreenHeader("${unit?.emoji ?: ""} ${unit?.title ?: ""} · ${lesson.title}", onBack = onBack, close = true)
            CourseLessonHost(lesson, Modifier.weight(1f)) { s ->
                LockManager.markCompleted(context)
                done = s
            }
        } else {
            ResultView(finished, "🗺️ Xaritaga qaytish", onBack)
        }
    }
}

/** Bitta test savoli: inglizcha soʻz (🔊) va tarjima variantlari. */
@Composable
private fun QuizQuestionView(q: QuizQuestion, speaker: Speaker, header: String, onAnswer: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(header, style = MaterialTheme.typography.labelLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(q.word.en, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                TextButton(onClick = { speaker.speak(q.word.en) }) { Text("🔊 Tinglash") }
            }
        }
        Text("Toʻgʻri tarjimani tanlang:", style = MaterialTheme.typography.bodyMedium)
        for (o in q.options) {
            OutlinedButton(onClick = { onAnswer(o) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(if (o == LevelQuiz.DONT_KNOW) "🤷 $o" else o)
            }
        }
    }
}

@Composable
private fun PlacementScreen(modifier: Modifier, onDone: () -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CourseRepository(context) }
    val session = remember { PlacementSession(WordRepository(context).words) }
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var version by remember { mutableIntStateOf(0) }
    var applied by remember { mutableStateOf(false) }
    BackHandler { onExit() }
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader("🧭 Darajani aniqlash", onBack = onExit, close = true)
        val q = if (version >= 0) session.current else null
        val result = session.result
        if (q != null) {
            Text(
                "Bilmasangiz — “Bilmayman”ni bosing, taxmin qilmang: shunda natija aniqroq boʻladi.",
                style = MaterialTheme.typography.bodySmall,
            )
            QuizQuestionView(q, speaker, "Savol ${session.questionNumber} · ${session.currentLevel} darajasi") {
                session.answer(it)
                version++
            }
        } else if (result != null) {
            LaunchedEffect(result) {
                if (!applied) {
                    // A1 dan ham oʻta olmagan — boshidan boshlaydi.
                    if (session.passed.isEmpty()) repo.placed = true else repo.placeAt(result)
                    applied = true
                }
            }
            Text("Natija", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (session.passed.isEmpty()) {
                        Text("Noldan boshlaymiz! 🌱", style = MaterialTheme.typography.titleLarge)
                        Text("Kurs eng birinchi darsdan boshlanadi.")
                    } else {
                        Text("Boshlash nuqtasi: ${Course.levelTitle(result)}", style = MaterialTheme.typography.titleLarge)
                        Text("Oʻtilgan darajalar: ${session.passed.joinToString(", ")}. Ularning darslari “⏭ oʻtkazilgan” deb belgilandi — xohlasangiz istalgan vaqtda takrorlashingiz mumkin.")
                    }
                    Text(
                        "Bu test lugʻat boʻyicha taxminiy natija beradi. Grammatika va 4 koʻnikma boʻyicha toʻliq diagnostika keyingi bosqichlarda qoʻshiladi.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("🗺️ Kursni boshlash") }
        }
    }
}

@Composable
private fun LevelTestScreen(level: String, modifier: Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CourseRepository(context) }
    val questions = remember(level) { LevelQuiz.questions(level, WordRepository(context).words, 12) }
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    var index by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var applied by remember { mutableStateOf(false) }
    val need = (questions.size * 5 + 5) / 6 // ~83%
    BackHandler { onBack() }
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader("⏭ ${Course.levelTitle(level)} — oʻtkazish testi", onBack = onBack, close = true)
        val q = questions.getOrNull(index)
        if (q != null) {
            Text("Oʻtish uchun kamida $need/${questions.size} toʻgʻri javob kerak.", style = MaterialTheme.typography.bodySmall)
            QuizQuestionView(q, speaker, "Savol ${index + 1}/${questions.size}") {
                if (it == q.correct) correct++
                index++
            }
        } else {
            val passed = correct >= need
            LaunchedEffect(passed) {
                if (passed && !applied) {
                    repo.skipLevel(level)
                    applied = true
                }
            }
            Text(
                if (passed) "🎉 Oʻtdingiz: $correct/${questions.size}" else "Natija: $correct/${questions.size}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (passed) {
                    "${Course.levelTitle(level)} darslari oʻtkazilgan deb belgilandi. Keyingi darajadan davom etasiz."
                } else {
                    "Bu darajani darslar orqali oʻtish foydaliroq — bilmagan soʻzlaringiz mustahkamlanadi."
                },
            )
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("🗺️ Xaritaga qaytish") }
        }
    }
}
