package uz.tilqulf.app.core

/** Bitta lugʻat birligi: soʻz yoki tayyor ibora (chunk) va kontekstdagi misol. */
data class Word(
    val en: String,
    val uz: String,
    val exampleEn: String,
    val exampleUz: String,
    val level: String = "A1",
    val topic: String = Topics.CORE,
    /** Soʻz oilasi: boshqa soʻz turkumidagi shakllari, masalan "analysis (n), analytical (adj)". */
    val forms: String = "",
) {
    /** Progress saqlash uchun barqaror kalit. */
    val id: String get() = en.lowercase()
}

object WordParser {
    /**
     * Format: `en|uz|example_en|example_uz|daraja|mavzu|soʻz_oilasi` (oxirgi uchtasi ixtiyoriy),
     * `#` bilan boshlangan qatorlar izoh.
     */
    fun parse(text: String): List<Word> = text.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .mapNotNull { line ->
            val p = line.split('|').map { it.trim() }
            if (p.size < 4 || p.take(4).any { it.isEmpty() }) null
            else Word(
                p[0], p[1], p[2], p[3],
                level = p.getOrNull(4)?.takeIf { it.isNotEmpty() } ?: "A1",
                topic = p.getOrNull(5)?.takeIf { it.isNotEmpty() } ?: Topics.CORE,
                forms = p.getOrNull(6) ?: "",
            )
        }
        .distinctBy { it.id }
        .toList()
}

object Topics {
    const val CORE = "core"

    /** Mavzu kaliti → oʻzbekcha nomi (koʻrsatish tartibida). */
    val all: List<Pair<String, String>> = listOf(
        "greetings" to "Salomlashish va tanishuv",
        "starter" to "Birinchi soʻzlar",
        CORE to "Asosiy",
        "numbers" to "Raqamlar va vaqt",
        "family" to "Oila va odamlar",
        "home" to "Uy va kundalik hayot",
        "food" to "Ovqat va restoran",
        "nature" to "Tabiat va ob-havo",
        "travel" to "Sayohat va shahar",
        "work" to "Ish va kasb",
        "study" to "Taʼlim",
        "health" to "Sogʻliq",
        "shopping" to "Xarid va pul",
        "feelings" to "His-tuygʻular",
        "tech" to "Texnologiya",
        "hobbies" to "Sport va hobbi",
        "society" to "Jamiyat va yangiliklar",
        "culture" to "Madaniyat va sanʼat",
        "academic" to "Akademik bogʻlovchilar",
        "ielts" to "Akademik lugʻat: AWL 1–5 (B2)",
        "ielts_c1" to "Akademik lugʻat: AWL 6–10 (C1)",
        "collocations" to "Kollokatsiyalar (B2)",
        "phrasal" to "Phrasal verbs (C1)",
        "colloc_adv" to "Akademik kollokatsiyalar (C1–C2)",
        "idioms" to "Idiomalar (C2)",
    )

    val keys: Set<String> = all.map { it.first }.toSet()

    fun label(key: String): String = all.firstOrNull { it.first == key }?.second ?: key

    /** CEFR darajasi tartibi: yengildan qiyinga. */
    fun levelRank(level: String): Int = when (level.uppercase()) {
        "PRE" -> -1
        "A1" -> 0
        "A2" -> 1
        "B1" -> 2
        "B2" -> 3
        "C1" -> 4
        "C2" -> 5
        else -> 6
    }
}
