package uz.tilqulf.app.ui

import androidx.compose.foundation.layout.Arrangement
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
            for (b in reward.badges) {
                Text("🏅 Yangi nishon: ${b.emoji} ${b.title}", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

/** Bosh sahifadagi oʻyinchi kartasi: daraja, XP, kunlik maqsad. */
@Composable
fun PlayerCard(tick: Int, onAchievements: () -> Unit) {
    val context = LocalContext.current
    val game = remember(tick) { GameStore(context) }
    val xp = game.totalXp
    val level = Xp.level(xp)
    val today = game.todayXp
    val goal = game.dailyGoal
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daraja $level · ${Xp.rank(level)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("$xp XP · keyingi darajagacha ${Xp.forLevel(level + 1) - xp} XP", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onAchievements) { Text("🏅 ${game.unlocked.size}/${Achievements.all.size}") }
            }
            LinearProgressIndicator(progress = { Xp.progress(xp) }, modifier = Modifier.fillMaxWidth())
            Text(
                if (today >= goal) "✅ Kunlik maqsad: $today/$goal XP" else "🎯 Kunlik maqsad: $today/$goal XP",
                style = MaterialTheme.typography.bodyMedium,
            )
            LinearProgressIndicator(progress = { (today.toFloat() / goal).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Nishonlar roʻyxati. */
@Composable
fun AchievementsScreen(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val game = remember { GameStore(context) }
    val snap = remember { game.snapshot() }
    val unlocked = remember { game.unlocked }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = onBack) { Text("← Orqaga") }
            Text("🏅 Nishonlar ${unlocked.size}/${Achievements.all.size}", style = MaterialTheme.typography.titleMedium)
        }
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
