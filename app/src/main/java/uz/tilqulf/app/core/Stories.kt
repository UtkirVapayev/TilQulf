package uz.tilqulf.app.core

/** Darajalangan hikoya (graded reader). */
data class Story(
    val id: String,
    val level: String,
    val emoji: String,
    val title: String,
    val titleUz: String,
    val paragraphs: List<String>,
    val questions: List<GrammarItem>,
    /** Shu hikoyadagi lugʻatda yoʻq soʻzlar izohi (kichik harfda). */
    val gloss: Map<String, String>,
) {
    val wordCount: Int get() = paragraphs.sumOf { p -> p.split(Regex("\\s+")).count { it.isNotBlank() } }
}

data class StoryBook(val stories: List<Story>, val globalGloss: Map<String, String>)

object StoryParser {
    fun parse(text: String): StoryBook {
        val stories = mutableListOf<Story>()
        val global = mutableMapOf<String, String>()
        var cur: MutableMap<String, MutableList<String>>? = null
        var id = ""

        fun parts(s: String) = s.split('|').map { it.trim() }
        fun flush() {
            val c = cur ?: return
            fun one(k: String) = c[k]?.firstOrNull() ?: ""
            stories += Story(
                id = id,
                level = one("level").uppercase().ifEmpty { "A1" },
                emoji = one("emoji").ifEmpty { "📖" },
                title = one("title").ifEmpty { id },
                titleUz = one("uz"),
                paragraphs = c["p"].orEmpty(),
                questions = c["q"].orEmpty().map(::parts).filter { it.size >= 2 }.map { p ->
                    val opts = p.getOrElse(2) { "" }.split(";;").map { it.trim() }.filter { it.isNotEmpty() }
                    GrammarItem(p[0], p[1], (opts + p[1]).distinct(), p.getOrElse(3) { "" })
                },
                gloss = c["gloss"].orEmpty().map(::parts).filter { it.size >= 2 }.associate { it[0].lowercase() to it[1] },
            )
            cur = null
        }

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            when {
                line.startsWith("@gloss ") -> parts(line.removePrefix("@gloss ")).let { if (it.size >= 2) global[it[0].lowercase()] = it[1] }
                line.startsWith("=== ") -> {
                    flush()
                    id = line.removePrefix("=== ").trim()
                    cur = mutableMapOf()
                }
                else -> {
                    val c = cur ?: continue
                    c.getOrPut(line.substringBefore(':').trim()) { mutableListOf() } += line.substringAfter(':').trim()
                }
            }
        }
        flush()
        return StoryBook(stories, global)
    }
}

/** Matndagi soʻz shaklini lugʻatdagi asosiy shaklga keltirish (went → go, stopped → stop, cities → city). */
object Lemma {
    private val irregular = mapOf(
        "went" to "go", "gone" to "go", "goes" to "go", "saw" to "see", "seen" to "see", "took" to "take",
        "taken" to "take", "ate" to "eat", "eaten" to "eat", "had" to "have", "has" to "have", "made" to "make",
        "bought" to "buy", "came" to "come", "got" to "get", "left" to "leave", "met" to "meet", "thought" to "think",
        "found" to "find", "gave" to "give", "given" to "give", "wrote" to "write", "written" to "write",
        "drew" to "draw", "felt" to "feel", "taught" to "teach", "brought" to "bring", "began" to "begin",
        "lost" to "lose", "said" to "say", "told" to "tell", "knew" to "know", "known" to "know", "sat" to "sit",
        "stood" to "stand", "ran" to "run", "won" to "win", "woke" to "wake", "spoke" to "speak", "read" to "read",
        "children" to "child", "people" to "person", "men" to "man", "women" to "woman", "teeth" to "tooth",
        "feet" to "foot", "better" to "good", "best" to "good", "worse" to "bad", "worst" to "bad",
        "did" to "do", "does" to "do", "done" to "do", "was" to "be", "were" to "be", "been" to "be",
        "is" to "be", "am" to "be", "are" to "be", "lives" to "life", "kept" to "keep", "slept" to "sleep",
        "paid" to "pay", "sent" to "send", "spent" to "spend", "built" to "build", "understood" to "understand",
    )

    /** Tinish belgilarini olib tashlab, kichik harfga oʻtkazadi ("Bobur's," → "bobur's"). */
    fun clean(token: String): String = token.replace('’', '\'').replace('“', ' ').replace('”', ' ').trim()
        .lowercase()
        .trim { !(it.isLetterOrDigit() || it == '\'' || it == '-') }
        .trim('\'', '-')

    /** Lugʻatdan qidirish uchun nomzod shakllar (eng ehtimoliysi birinchi). */
    fun candidates(token: String): List<String> {
        val t = clean(token)
        if (t.isEmpty()) return emptyList()
        val out = mutableListOf(t)
        irregular[t]?.let { out += it }
        val base = if (t.endsWith("'s")) t.dropLast(2).also { out += it } else t
        fun add(s: String) { if (s.length >= 2) out += s }
        if (base.endsWith("ies")) add(base.dropLast(3) + "y")
        if (base.endsWith("es")) add(base.dropLast(2))
        if (base.endsWith("s") && !base.endsWith("ss")) add(base.dropLast(1))
        if (base.endsWith("ied")) add(base.dropLast(3) + "y")
        if (base.endsWith("ed")) {
            add(base.dropLast(2))
            add(base.dropLast(1))
            val stem = base.dropLast(2)
            if (stem.length >= 3 && stem.last() == stem[stem.length - 2]) add(stem.dropLast(1))
        }
        if (base.endsWith("ing")) {
            val stem = base.dropLast(3)
            add(stem)
            add(stem + "e")
            if (stem.length >= 3 && stem.last() == stem[stem.length - 2]) add(stem.dropLast(1))
        }
        if (base.endsWith("ly")) add(base.dropLast(2))
        if (base.endsWith("ily")) add(base.dropLast(3) + "y")
        if (base.endsWith("er")) add(base.dropLast(2))
        if (base.endsWith("est")) add(base.dropLast(3))
        return out.distinct()
    }
}

/** Bosilgan soʻz haqida: lugʻatdagi yozuv (qoʻshish mumkin) yoki izoh. */
data class WordLookup(val token: String, val word: Word?, val gloss: String?) {
    val translation: String? get() = word?.uz ?: gloss
}

class StoryDictionary(words: List<Word>, private val global: Map<String, String>) {
    private val byId = words.associateBy { it.id }

    fun lookup(token: String, story: Story?): WordLookup? {
        val cands = Lemma.candidates(token)
        if (cands.isEmpty()) return null
        val t = cands.first()
        story?.gloss?.get(t)?.let { return WordLookup(t, byId[t], it) }
        // Toʻgʻridan-toʻgʻri izoh (masalan, "was", "didn't") lemmadan aniqroq.
        global[t]?.let { return WordLookup(t, byId[t], it) }
        for (c in cands) {
            byId[c]?.let { return WordLookup(c, it, null) }
            story?.gloss?.get(c)?.let { return WordLookup(c, null, it) }
            global[c]?.let { return WordLookup(c, null, it) }
        }
        if (t.all { it.isDigit() }) return WordLookup(t, null, t)
        return null
    }
}
