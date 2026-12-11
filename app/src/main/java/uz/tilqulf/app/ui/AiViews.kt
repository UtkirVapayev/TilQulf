package uz.tilqulf.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import uz.tilqulf.app.ai.CriterionScore
import uz.tilqulf.app.ai.Correction
import uz.tilqulf.app.core.IeltsBand
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun dateText(at: Long): String = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(at))

@Composable
internal fun BandHeader(overall: Double, note: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Taxminiy band: ${IeltsBand.format(overall)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(note, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun CriteriaCards(criteria: List<CriterionScore>) {
    for (c in criteria) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(IeltsBand.format(c.band), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                Text(c.comment, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
internal fun BulletSection(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    for (s in items) Text("• $s", style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun CorrectionsSection(title: String, items: List<Correction>) {
    if (items.isEmpty()) return
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    for (c in items) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(c.original, color = Bad, textDecoration = TextDecoration.LineThrough)
                Text("→ ${c.corrected}", color = Good, fontWeight = FontWeight.Medium)
                Text(c.explanation, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Ochiladigan/yopiladigan uzun matn. */
@Composable
internal fun ExpandableText(title: String, text: String, startOpen: Boolean = false) {
    if (text.isBlank()) return
    var open by remember { mutableStateOf(startOpen) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            TextButton(onClick = { open = !open }) { Text((if (open) "▼ " else "▶ ") + title, fontWeight = FontWeight.Bold) }
            if (open) Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun GradingCard() {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator()
            Column {
                Text("AI baholamoqda…", fontWeight = FontWeight.Bold)
                Text(
                    "Odatda 1–3 daqiqa. Ekrandan chiqsangiz ham natija “Oldingi natijalar”ga saqlanadi.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
internal fun ErrorCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("⚠️ $message", modifier = Modifier.padding(14.dp))
    }
}

@Composable
internal fun NoKeyCard() {
    ErrorCard(
        "AI kaliti kiritilmagan. “Jadval” boʻlimidagi “AI baholash” kartasida provayderni tanlang va kalitni kiriting " +
            "(bepul: aistudio.google.com → Get API key).",
    )
}
