package uz.tilqulf.app.core

import kotlin.random.Random

/** Mini oʻyinlar (5-bosqich): vaqtga qarshi, kombo ball bilan. Sof Kotlin — test qilinadi. */
enum class MiniGame(val id: String, val emoji: String, val title: String, val description: String, val seconds: Int) {
    MATCH("match", "🧩", "Juftini top", "Inglizcha soʻzni oʻzbekcha tarjimasi bilan juftlang", 60),
    SPEED("speed", "⚡", "Tezkor tanlov", "Soʻzning tarjimasini iloji boricha tez toping", 60),
    LISTEN("listen", "👂", "Eshit va top", "Eshitgan soʻzingiz tarjimasini tanlang", 60),
    BUILD("build", "🔠", "Soʻz yasash", "Aralash harflardan inglizcha soʻzni yigʻing", 90),
    TRUE_FALSE("truefalse", "✅", "Toʻgʻri yoki xato?", "Gap grammatik jihatdan toʻgʻrimi — tez qaror qiling", 60),
    ;

    companion object {
        fun byId(id: String): MiniGame? = entries.firstOrNull { it.id == id }
    }
}

/** Ball: har toʻgʻri javob 10 + kombo bonusi (ketma-ket toʻgʻri javoblar, 20 gacha), xato komboni nolga tushiradi. */
class ScoreKeeper {
    var score = 0
        private set
    var correct = 0
        private set
    var wrong = 0
        private set
    var combo = 0
        private set
    var bestCombo = 0
        private set

    /** Toʻgʻri javob — qoʻshilgan ballni qaytaradi. */
    fun hit(): Int {
        val pts = 10 + 2 * minOf(combo, 10)
        combo++
        bestCombo = maxOf(bestCombo, combo)
        correct++
        score += pts
        return pts
    }

    fun miss() {
        combo = 0
        wrong++
    }

    val accuracy: Float get() = if (correct + wrong == 0) 0f else correct.toFloat() / (correct + wrong)
}

object GamePool {
    /** Oʻyin uchun yaroqli soʻz: tarjimasi qisqa (tugmaga sigʻadi). */
    private fun usable(w: Word) = w.uz.length <= 40 && w.topic != "collocations"

    /**
     * Oʻyin soʻzlari: avval oʻrganilgan soʻzlar (mustahkamlash), yetmasa — foydalanuvchi darajasigacha boʻlgan
     * soʻzlardan qoʻshiladi (eng yengildan). [level] — kursdagi joriy daraja kodi.
     */
    fun words(all: List<Word>, learned: Set<String>, level: String, random: Random, min: Int = 40): List<Word> {
        val ok = all.filter(::usable)
        val known = ok.filter { it.id in learned }.shuffled(random)
        if (known.size >= min) return known
        val rank = Topics.levelRank(level)
        val extra = ok.filter { it.id !in learned && Topics.levelRank(it.level) <= maxOf(rank, 0) }
            .sortedBy { Topics.levelRank(it.level) }
            .take(min * 2)
            .shuffled(random)
        return (known + extra).take(maxOf(min, known.size))
    }
}

/** Bitta tanlov savoli (Tezkor tanlov / Eshit va top): inglizcha soʻz → oʻzbekcha variantlar. */
data class ChoiceRound(val word: Word, val options: List<String>) {
    val answer: String get() = word.uz
}

/** Soʻzlar oqimi: takrorlanmasdan aylanadi, har savolda 4 xil tarjima. */
class ChoiceStream(private val pool: List<Word>, private val random: Random) {
    private var order = pool.shuffled(random)
    private var i = 0

    fun next(): ChoiceRound {
        if (i >= order.size) {
            order = pool.shuffled(random)
            i = 0
        }
        val w = order[i++]
        val distract = pool.asSequence().filter { it.uz != w.uz }.map { it.uz }.distinct()
            .toList().shuffled(random).take(3)
        return ChoiceRound(w, (distract + w.uz).shuffled(random))
    }
}

/** Juftini top: [size] juftli raund; chap ustun — inglizcha, oʻng — oʻzbekcha. */
class MatchRound(words: List<Word>, random: Random, size: Int = 6) {
    val pairs: List<Word> = words.distinctBy { it.uz }.take(size)
    val left: List<Word> = pairs.shuffled(random)
    val right: List<Word> = pairs.shuffled(random)
    private val done = mutableSetOf<String>()

    val matched: Set<String> get() = done
    val isComplete: Boolean get() = done.size == pairs.size

    /** [en] va [uz] bir soʻzga tegishlimi (uz — oʻng ustundagi soʻzning id si). */
    fun tryMatch(enId: String, uzId: String): Boolean {
        if (enId in done || uzId in done) return false
        val ok = enId == uzId
        if (ok) done += enId
        return ok
    }
}

/** Soʻz yasash: harflar + 2 ta chalgʻituvchi harf, aralashtirilgan. */
data class BuildPuzzle(val word: Word, val tiles: List<Char>) {
    val target: String get() = word.en.lowercase()

    fun check(input: String): Boolean = input.lowercase() == target

    companion object {
        private const val LETTERS = "abcdefghijklmnopqrstuvwxyz"

        fun suitable(w: Word): Boolean = w.en.length in 3..9 && w.en.all { it.isLetter() && it.code < 128 }

        fun of(w: Word, random: Random): BuildPuzzle {
            val t = w.en.lowercase()
            val decoys = LETTERS.filter { it !in t }.toList().shuffled(random).take(2)
            var tiles = (t.toList() + decoys).shuffled(random)
            // Aralashtirilgan harflar tasodifan soʻzning oʻzi boʻlib qolmasin.
            while (tiles.take(t.length).joinToString("") == t) tiles = tiles.shuffled(random)
            return BuildPuzzle(w, tiles)
        }
    }
}

/** Toʻgʻri yoki xato: grammatika savolidan yasalgan gap. [correctSentence] — toʻgʻri varianti. */
data class TrueFalseRound(
    val sentence: String,
    val isCorrect: Boolean,
    val correctSentence: String,
    val explain: String,
    val topic: String,
)

object TrueFalseGen {
    /**
     * Chalgʻituvchi variantlari aniq notoʻgʻri boʻlgan (kontekstga koʻra) mavzular. Zamon tanlash mavzulari
     * (masalan, will / going to) kiritilmagan: ularda “xato” variant ham baʼzan grammatik jihatdan toʻgʻri boʻladi.
     */
    val safeLessons = setOf(
        "be-1", "be-2", "be-3", "gr-aan", "gr-this", "gr-my",
        "a1-ps1", "a1-ps2", "a1-have", "a1-there", "a1-can", "a1-plural", "a1-poss", "a1-place", "a1-time",
        "a2-was", "a2-past-reg", "a2-past-irr", "a2-past-q", "a2-comp", "a2-super", "a2-some",
        "b1-gerund", "b1-relative", "b1-passive", "b1-usedto",
    )

    fun rounds(lessons: List<StarterLesson>, random: Random): List<TrueFalseRound> =
        lessons.filter { it.id in safeLessons }.flatMap { l ->
            l.items.filter { "___" in it.sentence }.flatMap { item ->
                val right = item.sentence.replace("___", item.answer)
                listOf(TrueFalseRound(right, true, right, item.explain, l.title)) +
                    item.options.filter { it != item.answer }.map { wrong ->
                        TrueFalseRound(item.sentence.replace("___", wrong), false, right, item.explain, l.title)
                    }
            }
        }.let { all ->
            // Toʻgʻri va xato gaplar taxminan teng boʻlsin.
            val (t, f) = all.partition { it.isCorrect }
            (t.shuffled(random) + f.shuffled(random).take(t.size)).shuffled(random)
        }
}

/** Oʻyin natijasi uchun XP: 10 + har toʻgʻri javobga 2, koʻpi bilan 60. */
fun Xp.game(correct: Int): Int = minOf(60, 10 + 2 * correct)

/** Qulfni mini oʻyin bilan ochish sharti: yetarli ball va tasodifiy bosishlarga qarshi aniqlik. */
object LockGame {
    const val TARGET = 150
    const val MIN_ACCURACY = 0.6f

    fun passed(score: Int, accuracy: Float): Boolean = score >= TARGET && accuracy >= MIN_ACCURACY

    /** Ketma-ket oʻyin bilan ochishlar chegarasi (standart). 0 — cheklanmagan. */
    const val DEFAULT_STREAK_LIMIT = 2

    /** [streak] — oxirgi qulflarda ketma-ket necha marta oʻyin tanlangan. */
    fun allowed(streak: Int, limit: Int): Boolean = limit <= 0 || streak < limit

    /** Dars bilan ochilsa hisob nolga tushadi, oʻyin bilan — bittaga oshadi. */
    fun nextStreak(streak: Int, byGame: Boolean): Int = if (byGame) streak + 1 else 0

    /** Natija haqida qisqa izoh (nega oʻtmadi). */
    fun verdict(score: Int, accuracy: Float): String = when {
        passed(score, accuracy) -> "✅ Shart bajarildi"
        score < TARGET -> "Yana ${TARGET - score} ball yetmadi"
        else -> "Aniqlik ${(accuracy * 100).toInt()}% — kamida ${(MIN_ACCURACY * 100).toInt()}% kerak"
    }
}
