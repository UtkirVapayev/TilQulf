package uz.tilqulf.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.core.Achievements
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.Xp
import uz.tilqulf.app.data.GameStore

/** Mukofot kartasi: +XP, yangi daraja, kunlik maqsad, yangi nishonlar. */
@Composable
fun RewardCard(reward: Reward?) {
    if (reward == null) return
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("+${reward.xp} XP ⚡", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            reward.newLevel?.let {
                Text("🎉 Yangi daraja: $it — ${Xp.rank(it)}", style = MaterialTheme.typography.titleMedium)
            }
            if (reward.goalReachedNow) Text("✅ Bugungi maqsad bajarildi!", style = MaterialTheme.typography.titleSmall)
            for (q in reward.quests) {
                Text("✅ Kunlik vazifa: ${q.emoji} ${q.title} (+${q.xp} XP)", style = MaterialTheme.typography.titleSmall)
            }
            for (b in reward.badges) {
                Text("🏅 Yangi nishon: ${b.emoji} ${b.title}", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

/** Bosh sahifadagi “qahramon” karta: daraja, XP, kunlik maqsad halqasi, seriya va nishonlar. */
@Composable
fun PlayerCard(tick: Int, streak: Int, freezes: Int, atRisk: Boolean, onAchievements: () -> Unit) {
    val context = LocalContext.current
    val game = remember(tick) { GameStore(context) }
    val xp = game.totalXp
    val level = Xp.level(xp)
    val today = game.todayXp
    val goal = game.dailyGoal
    val onBrand = Color.White
    Box(
        Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brand.gradient)
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("DARAJA $level", style = MaterialTheme.typography.labelLarge, color = onBrand.copy(alpha = 0.8f))
                    Text(Xp.rank(level), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = onBrand)
                    Text(
                        "$xp XP · yana ${Xp.forLevel(level + 1) - xp} XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = onBrand.copy(alpha = 0.85f),
                    )
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(76.dp)) {
                    CircularProgressIndicator(
                        progress = { (today.toFloat() / goal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxSize(),
                        color = if (today >= goal) Brand.Amber else onBrand,
                        trackColor = onBrand.copy(alpha = 0.22f),
                        strokeWidth = 7.dp,
                        strokeCap = StrokeCap.Round,
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (today >= goal) "✅" else "$today", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = onBrand)
                        Text("/$goal XP", style = MaterialTheme.typography.labelSmall, color = onBrand.copy(alpha = 0.8f))
                    }
                }
            }
            LinearProgressIndicator(
                progress = { Xp.progress(xp) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                color = onBrand,
                trackColor = onBrand.copy(alpha = 0.22f),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip(if (atRisk) "🔥 $streak · bugun mashq qiling!" else "🔥 $streak kun seriya")
                if (freezes > 0) HeroChip("🧊 $freezes")
                HeroChip("🏅 ${game.unlocked.size}/${Achievements.all.size}", onAchievements)
            }
        }
    }
}

@Composable
private fun HeroChip(text: String, onClick: (() -> Unit)? = null) {
    val base = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.18f))
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
        maxLines = 1,
        modifier = (if (onClick != null) base.clickable(onClick = onClick) else base)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** Nishonlar roʻyxati. */
@Composable
fun AchievementsScreen(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val game = remember { GameStore(context) }
    val snap = remember { game.snapshot() }
    val unlocked = remember { game.unlocked }
    Column(modifier) {
        ScreenHeader("🏅 Nishonlar ${unlocked.size}/${Achievements.all.size}", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (a in Achievements.all.sortedBy { if (it.id in unlocked) 0 else 1 }) {
                val got = a.id in unlocked
                Card(Modifier.fillMaxWidth().alpha(if (got) 1f else 0.55f)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (got) a.emoji else "🔒", style = MaterialTheme.typography.headlineMedium)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(a.title, fontWeight = FontWeight.Bold)
                            Text(a.description, style = MaterialTheme.typography.bodySmall)
                            if (!got) {
                                LinearProgressIndicator(
                                    progress = { a.progress(snap) },
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
