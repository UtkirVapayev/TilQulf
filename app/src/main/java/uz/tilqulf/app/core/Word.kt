package uz.tilqulf.app.core

/** Bitta lugʻat birligi: soʻz yoki tayyor ibora (chunk) va kontekstdagi misol. */
data class Word(
    val en: String,
    val uz: String,
    val exampleEn: String,
    val exampleUz: String,
) {
    /** Progress saqlash uchun barqaror kalit. */
    val id: String get() = en.lowercase()
}

object WordParser {
    /** Format: `en|uz|example_en|example_uz`, `#` bilan boshlangan qatorlar izoh. */
    fun parse(text: String): List<Word> = text.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .mapNotNull { line ->
            val p = line.split('|').map { it.trim() }
            if (p.size < 4 || p.take(4).any { it.isEmpty() }) null
            else Word(p[0], p[1], p[2], p[3])
        }
        .distinctBy { it.id }
        .toList()
}
