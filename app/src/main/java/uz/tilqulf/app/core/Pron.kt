package uz.tilqulf.app.core

import kotlin.random.Random

/** Minimal juftlar toʻplami: faqat bitta tovush bilan farq qiladigan soʻzlar (ship / sheep). */
data class MinimalSet(
    val id: String,
    val title: String,
    val sounds: String,
    val tips: List<String>,
    val pairs: List<Pair<String, String>>,
)

/** Shadowing gapi. */
data class ShadowLine(val level: String, val en: String, val uz: String)

data class PronBook(val sets: List<MinimalSet>, val shadows: List<ShadowLine>)

object PronParser {
    fun parse(text: String): PronBook {
        val sets = mutableListOf<MinimalSet>()
        val shadows = mutableListOf<ShadowLine>()
        var cur: MutableMap<String, MutableList<String>>? = null
        var id = ""
        fun flush() {
            val c = cur ?: return
            sets += MinimalSet(
                id,
                c["title"]?.firstOrNull() ?: id,
                c["sounds"]?.firstOrNull() ?: "",
                c["tip"].orEmpty(),
                c["pair"].orEmpty().map { p -> p.split('|').map { it.trim() } }.filter { it.size == 2 }.map { it[0] to it[1] },
            )
            cur = null
        }
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            when {
                line.startsWith("@shadow ") -> {
                    val p = line.removePrefix("@shadow ").split('|').map { it.trim() }
                    if (p.size >= 3) shadows += ShadowLine(p[0].uppercase(), p[1], p[2])
                }
                line.startsWith("=== ") -> {
                    flush()
                    id = line.removePrefix("=== ").trim()
                    cur = mutableMapOf()
                }
                else -> cur?.getOrPut(line.substringBefore(':').trim()) { mutableListOf() }?.add(line.substringAfter(':').trim())
            }
        }
        flush()
        return PronBook(sets, shadows)
    }
}

enum class PairKind { WHICH, SAME_DIFFERENT }

/**
 * Eshitish savoli: [play] dagi soʻz(lar) TTS orqali aytiladi.
 * WHICH — qaysi soʻz aytildi (2 variant); SAME_DIFFERENT — ikki soʻz bir xilmi.
 */
data class PairQuestion(val kind: PairKind, val play: List<String>, val options: List<String>, val answer: String, val pair: Pair<String, String>)

object MinimalPairQuiz {
    const val SAME = "Bir xil"
    const val DIFFERENT = "Har xil"

    fun questions(set: MinimalSet, random: Random, count: Int = 12): List<PairQuestion> {
        val out = mutableListOf<PairQuestion>()
        val pairs = set.pairs.shuffled(random)
        var i = 0
        while (out.size < count && pairs.isNotEmpty()) {
            val p = pairs[i % pairs.size]
            val target = if (random.nextBoolean()) p.first else p.second
            out += if (i % 3 == 2) {
                val same = random.nextBoolean()
                val other = if (target == p.first) p.second else p.first
                PairQuestion(PairKind.SAME_DIFFERENT, listOf(target, if (same) target else other), listOf(SAME, DIFFERENT), if (same) SAME else DIFFERENT, p)
            } else {
                PairQuestion(PairKind.WHICH, listOf(target), listOf(p.first, p.second), target, p)
            }
            i++
        }
        return out
    }
}

enum class SpeakVerdict { CORRECT, OTHER_WORD, UNCLEAR }

object PairSpeakCheck {
    /** Tanib olingan variantlardan: aytilgan soʻz maqsadli soʻzmi, juftidagi soʻzmi yoki noaniq. */
    fun verdict(candidates: List<String>, target: String, other: String): SpeakVerdict {
        val t = TextMatch.normalize(target)
        val o = TextMatch.normalize(other)
        for (c in candidates) {
            val words = TextMatch.normalize(c).split(' ')
            if (t in words) return SpeakVerdict.CORRECT
            if (o in words) return SpeakVerdict.OTHER_WORD
        }
        return SpeakVerdict.UNCLEAR
    }
}

/** Kutilgan gapning har bir soʻzi: toʻgʻri aytildi/yozildimi. */
data class DiffToken(val word: String, val ok: Boolean)

data class DiffResult(val tokens: List<DiffToken>, val extra: Int) {
    val matched: Int get() = tokens.count { it.ok }
    /** 0..1: topilgan soʻzlar ulushi, ortiqcha soʻzlar uchun kichik jarima. */
    val score: Float get() = if (tokens.isEmpty()) 0f else ((matched - extra * 0.5f) / tokens.size).coerceIn(0f, 1f)
}

/** Soʻzlar boʻyicha solishtirish (eng uzun umumiy ketma-ketlik): diktant va shadowing uchun. */
object WordDiff {
    fun compare(expected: String, actual: String, typoTolerant: Boolean = true): DiffResult {
        val exp = expected.split(Regex("\\s+")).filter { it.isNotBlank() }
        val e = exp.map { TextMatch.normalize(it) }
        val a = TextMatch.normalize(actual).split(' ').filter { it.isNotEmpty() }
        fun eq(x: String, y: String) = x == y || (typoTolerant && x.length >= 5 && TextMatch.levenshtein(x, y) <= 1)
        val dp = Array(e.size + 1) { IntArray(a.size + 1) }
        for (i in e.indices.reversed()) for (j in a.indices.reversed()) {
            dp[i][j] = if (eq(e[i], a[j])) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
        }
        val ok = BooleanArray(e.size)
        var i = 0
        var j = 0
        while (i < e.size && j < a.size) {
            when {
                eq(e[i], a[j]) -> { ok[i] = true; i++; j++ }
                dp[i + 1][j] >= dp[i][j + 1] -> i++
                else -> j++
            }
        }
        // Tinish belgisidan iborat "soʻz" (masalan, "—") hisobga olinmaydi.
        val tokens = exp.indices.map { DiffToken(exp[it], ok[it] || e[it].isEmpty()) }
        val matched = ok.count { it }
        return DiffResult(tokens, extra = maxOf(0, a.size - matched))
    }

    /** Nutqni tanishning bir nechta variantidan eng yaxshisi. */
    fun best(expected: String, candidates: List<String>): DiffResult? =
        candidates.map { compare(expected, it) }.maxByOrNull { it.score }
}

/**
 * Talaffuz bahosi (0–100): nutqni tanish natijasini kutilgan matn bilan solishtiradi.
 * Soʻzlar aniqligi (70%) + harflar oʻxshashligi (30%); pastroq variantlar va past ishonch (confidence) biroz kamaytiradi.
 */
object PronScore {
    data class Result(val percent: Int, val diff: DiffResult, val heard: String) {
        val grade: String get() = grade(percent)
    }

    fun grade(percent: Int): String = when {
        percent >= 90 -> "🌟 Ajoyib"
        percent >= 75 -> "👍 Yaxshi"
        percent >= 55 -> "🙂 Yomon emas"
        else -> "🔁 Yana urinib koʻring"
    }

    fun score(expected: String, candidates: List<String>, confidences: FloatArray? = null): Result? =
        candidates.mapIndexedNotNull { i, c ->
            if (c.isBlank()) return@mapIndexedNotNull null
            val diff = WordDiff.compare(expected, c)
            val base = 0.7 * diff.score + 0.3 * TextMatch.similarity(expected, c)
            val rank = 1.0 - 0.04 * i
            val conf = confidences?.getOrNull(i)?.takeIf { it > 0f }?.let { 0.8 + 0.2 * it } ?: 1.0
            Result((base * rank * conf * 100).toInt().coerceIn(0, 100), diff, c)
        }.maxByOrNull { it.percent }
}

object Dictation {
    /** Diktant gaplari: darajangizgacha boʻlgan soʻzlarning misol gaplaridan (4–12 soʻz). */
    fun pick(words: List<Word>, level: String, random: Random, count: Int = 5): List<Word> {
        val rank = maxOf(Topics.levelRank(level), 0)
        return words.filter { w ->
            val n = w.exampleEn.split(' ').size
            Topics.levelRank(w.level) <= rank && n in 4..12 && w.exampleEn.none { it == '…' || it == '/' }
        }.shuffled(random).take(count)
    }
}
