package uz.tilqulf.app.core

import kotlin.math.max
import kotlin.math.min

object TextMatch {
    private val nonAlnum = Regex("[^a-z0-9 ]")
    private val spaces = Regex("\\s+")

    fun normalize(s: String): String = s.lowercase()
        .replace("’", "").replace("'", "")
        .replace(nonAlnum, " ")
        .replace(spaces, " ")
        .trim()

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }

    fun similarity(a: String, b: String): Double {
        val x = normalize(a)
        val y = normalize(b)
        val len = max(x.length, y.length)
        if (len == 0) return 1.0
        return 1.0 - levenshtein(x, y).toDouble() / len
    }

    /** Yozma javob: aniq moslik yoki uzun soʻzlarda 1 ta harf xatosiga ruxsat. */
    fun isTypedAnswerCorrect(input: String, expected: String): Boolean {
        val x = normalize(input)
        val y = normalize(expected)
        if (x.isEmpty()) return false
        if (x == y) return true
        return y.length >= 5 && levenshtein(x, y) <= 1
    }

    /** Ogʻzaki javob: tanib olingan variantlardan birortasi yetarlicha oʻxshash boʻlsa. */
    fun isSpokenMatch(candidates: List<String>, expected: String, threshold: Double = 0.7): Boolean =
        candidates.any { similarity(it, expected) >= threshold }
}
