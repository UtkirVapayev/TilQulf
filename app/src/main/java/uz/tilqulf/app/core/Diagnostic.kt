package uz.tilqulf.app.core

import kotlin.random.Random

/** Diagnostika (9-bosqich): 4 koʻnikma boʻyicha moslashuvchan test, tavsiyalar va haftalik hisobot. */
enum class Skill(val emoji: String, val title: String) {
    VOCABULARY("🔤", "Lugʻat"),
    GRAMMAR("📐", "Grammatika"),
    LISTENING("👂", "Tinglab tushunish"),
    READING("📖", "Oʻqib tushunish"),
}

/** [speak] — tinglash savolida TTS aytadigan matn ([display] boʻsh boʻladi). */
data class DiagQuestion(
    val skill: Skill,
    val level: String,
    val prompt: String,
    val display: String,
    val speak: String?,
    val options: List<String>,
    val answer: String,
)

/** Darajalar boʻyicha savol manbai. */
class DiagnosticBank(
    private val words: List<Word>,
    grammarUnits: List<StarterUnit>,
    private val random: Random,
) {
    private val grammarByLevel: Map<String, List<GrammarItem>> = grammarUnits
        .groupBy { it.level }
        .mapValues { (_, us) -> us.flatMap { it.lessons }.flatMap { it.items }.filter { "___" in it.sentence } }

    /** Misol gaplari qisqa va aniq boʻlgan soʻzlar. */
    private fun sentencePool(level: String) = words.filter {
        it.level == level && it.exampleEn.split(' ').size in 4..14 && it.exampleUz.length <= 90
    }

    fun levels(skill: Skill): List<String> = Diagnostic.LEVELS.filter { lv ->
        when (skill) {
            Skill.VOCABULARY -> words.count { it.level == lv && it.topic != "collocations" } >= 8
            Skill.GRAMMAR -> grammarByLevel[lv].orEmpty().size >= 4
            Skill.LISTENING, Skill.READING -> sentencePool(lv).size >= 8
        }
    }

    fun questions(skill: Skill, level: String, count: Int): List<DiagQuestion> = when (skill) {
        Skill.VOCABULARY -> LevelQuiz.questions(level, words, count, random).map { q ->
            DiagQuestion(skill, level, "Soʻzning tarjimasi:", q.word.en, null, q.options.dropLast(1), q.correct)
        }
        Skill.GRAMMAR -> grammarByLevel[level].orEmpty().shuffled(random).take(count).map { g ->
            DiagQuestion(skill, level, "Boʻsh joyga mos variant:", g.sentence, null, g.options.shuffled(random), g.answer)
        }
        Skill.LISTENING, Skill.READING -> {
            val pool = sentencePool(level).shuffled(random)
            pool.take(count).map { w ->
                val distract = pool.filter { it.id != w.id && it.exampleUz != w.exampleUz }.shuffled(random).take(3).map { it.exampleUz }
                val opts = (distract + w.exampleUz).shuffled(random)
                if (skill == Skill.LISTENING) {
                    DiagQuestion(skill, level, "Gapni tinglang va maʼnosini tanlang:", "", w.exampleEn, opts, w.exampleUz)
                } else {
                    DiagQuestion(skill, level, "Gapni oʻqing va maʼnosini tanlang:", w.exampleEn, null, opts, w.exampleUz)
                }
            }
        }
    }
}

/**
 * Bitta koʻnikma boʻyicha zinapoya: har darajada 2 savol; ikkalasi toʻgʻri — keyingi daraja,
 * bittasi toʻgʻri — qoʻshimcha 3-savol (2/3 kerak), aks holda toʻxtaydi.
 * Natija — oʻtilgan eng yuqori daraja ("PRE" — A1 ham oʻtilmagan).
 */
class SkillLadder(val skill: Skill, private val bank: DiagnosticBank) {
    private val levels = bank.levels(skill)
    private var li = 0
    private var queue = ArrayDeque(if (levels.isEmpty()) emptyList() else bank.questions(skill, levels[0], 2))
    private var correctHere = 0
    private var askedHere = 0
    private val seen = mutableSetOf<String>()
    var passed: String = "PRE"
        private set
    var finished: Boolean = levels.isEmpty()
        private set
    var asked = 0
        private set

    val current: DiagQuestion? get() = if (finished) null else queue.firstOrNull()

    fun answer(option: String): Boolean {
        val q = current ?: return false
        queue.removeFirst()
        seen += q.answer
        val ok = option == q.answer
        asked++
        askedHere++
        if (ok) correctHere++
        if (queue.isEmpty()) decide()
        return ok
    }

    private fun decide() {
        when {
            askedHere == 2 && correctHere == 1 -> {
                val fresh = bank.questions(skill, levels[li], 8).filter { it.answer !in seen }
                queue.add(fresh.firstOrNull() ?: bank.questions(skill, levels[li], 1).first())
            }
            correctHere >= 2 -> {
                passed = levels[li]
                li++
                if (li >= levels.size) finished = true else nextLevel()
            }
            else -> finished = true
        }
    }

    private fun nextLevel() {
        correctHere = 0
        askedHere = 0
        queue = ArrayDeque(bank.questions(skill, levels[li], 2))
    }
}

data class DiagnosticResult(val levels: Map<Skill, String>, val date: Long) {
    /** Umumiy daraja: koʻnikmalar darajalarining oʻrtachasi (pastga yaxlitlangan). */
    val overall: String get() = Diagnostic.overall(levels.values)
    val weakest: Skill get() = levels.minByOrNull { Topics.levelRank(it.value) }!!.key
    val strongest: Skill get() = levels.maxByOrNull { Topics.levelRank(it.value) }!!.key

    fun encode(): String = "$date;" + Skill.entries.joinToString(";") { levels[it] ?: "PRE" }

    companion object {
        fun decode(s: String): DiagnosticResult? {
            val p = s.split(';')
            if (p.size != Skill.entries.size + 1) return null
            val date = p[0].toLongOrNull() ?: return null
            return DiagnosticResult(Skill.entries.mapIndexed { i, sk -> sk to p[i + 1] }.toMap(), date)
        }
    }
}

/** Butun diagnostika: koʻnikmalar ketma-ket. */
class DiagnosticSession(bank: DiagnosticBank) {
    val ladders: List<SkillLadder> = Skill.entries.map { SkillLadder(it, bank) }

    val currentLadder: SkillLadder? get() = ladders.firstOrNull { !it.finished }
    val current: DiagQuestion? get() = currentLadder?.current
    val isFinished: Boolean get() = currentLadder == null
    val asked: Int get() = ladders.sumOf { it.asked }

    fun answer(option: String): Boolean = currentLadder?.answer(option) ?: false

    fun result(now: Long): DiagnosticResult = DiagnosticResult(ladders.associate { it.skill to it.passed }, now)
}

object Diagnostic {
    val LEVELS = listOf("A1", "A2", "B1", "B2", "C1", "C2")
    private val ALL = listOf("PRE") + LEVELS

    fun overall(levels: Collection<String>): String {
        if (levels.isEmpty()) return "PRE"
        val avg = levels.sumOf { ALL.indexOf(it).coerceAtLeast(0) }.toDouble() / levels.size
        return ALL[avg.toInt().coerceIn(0, ALL.lastIndex)]
    }

    /** Eng zaif koʻnikma boʻyicha tavsiyalar (ilovaning qaysi boʻlimi yordam beradi). */
    fun advice(skill: Skill, level: String): List<String> = when (skill) {
        Skill.VOCABULARY -> listOf(
            "Har kuni kurs darslarini bajaring: yangi soʻzlar va FSRS takrorlash lugʻatni eng tez oshiradi.",
            "🎮 Mini oʻyinlar (Juftini top, Tezkor tanlov) oʻrganilgan soʻzlarni mustahkamlaydi.",
            if (Topics.levelRank(level) >= 3) "B2–C2: phrasal verbs, akademik lugʻat, kollokatsiya va idioma boʻlimlarini oʻting." else "📚 Hikoyalarda notanish soʻzlarni takrorlashga qoʻshing.",
        )
        Skill.GRAMMAR -> listOf(
            "📐 Grammatika boʻlimida ${nextLevel(level)} mavzularini oʻting va “🔁 takrorlash”ni oʻtkazib yubormang.",
            "🎮 “Toʻgʻri yoki xato?” oʻyini xatolarni tez payqashni oʻrgatadi.",
            "Har bir qoidadan keyin oʻzingiz 3 ta gap tuzing va ovoz chiqarib ayting.",
        )
        Skill.LISTENING -> listOf(
            "🗣️ Talaffuz → ✍️ Diktant: eshitganni yozish tinglashni eng tez rivojlantiradi.",
            "🎙️ Shadowing: tinglab, xuddi shunday takrorlang — quloq va til birga mashq qiladi.",
            "👂 “Eshit va top” oʻyini va hikoyalarni ovozli tinglash bilan har kuni 10 daqiqa mashq qiling.",
        )
        Skill.READING -> listOf(
            "📚 Hikoyalarni oʻqing: avval tarjimasiz, keyin notanish soʻzlarni bosib tekshiring.",
            "Hikoyani 2 marta oʻqing: birinchisida umumiy maʼno, ikkinchisida tafsilotlar.",
            "Har kuni kamida bitta qisqa matn oʻqish odatini shakllantiring.",
        )
    }

    fun nextLevel(level: String): String = ALL.getOrNull(ALL.indexOf(level) + 1) ?: level
}

/** Haftalik hisobot: soʻnggi 7 kun XP va oldingi hafta bilan solishtirish. */
data class WeeklyReport(
    val days: List<Pair<Long, Int>>,
    val total: Int,
    val previousTotal: Int,
    val activeDays: Int,
    val bestDay: Pair<Long, Int>?,
) {
    /** Oldingi haftaga nisbatan oʻzgarish foizi (oldingi hafta 0 boʻlsa — null). */
    val changePercent: Int? get() = if (previousTotal == 0) null else ((total - previousTotal) * 100) / previousTotal

    companion object {
        fun build(dailyXp: Map<Long, Int>, today: Long): WeeklyReport {
            val days = (6 downTo 0).map { d -> (today - d) to (dailyXp[today - d] ?: 0) }
            val prev = (13 downTo 7).sumOf { d -> dailyXp[today - d] ?: 0 }
            return WeeklyReport(
                days,
                days.sumOf { it.second },
                prev,
                days.count { it.second > 0 },
                days.filter { it.second > 0 }.maxByOrNull { it.second },
            )
        }
    }
}
