package uz.tilqulf.app.core

/** Gamifikatsiya: XP qoidalari, oʻyinchi darajasi va nishonlar (sof Kotlin, test qilinadi). */
object Xp {
    /** Lugʻat darsi: har bir birinchi urinishda toʻgʻri topshiriq + yakunlash bonusi + xatosiz bonus. */
    fun lesson(correctFirstTry: Int, tasks: Int): Int {
        val perfect = tasks > 0 && correctFirstTry == tasks
        return 20 + 5 * correctFirstTry + if (perfect) 20 else 0
    }

    /** Test (hikoya savollari, talaffuz): har bir toʻgʻri javob + yakunlash. */
    fun quiz(correct: Int, total: Int): Int = 15 + 4 * correct + if (total > 0 && correct == total) 20 else 0

    const val LOCK_BONUS = 15

    /** n-darajaga yetish uchun jami XP: 0, 100, 300, 600, 1000, ... */
    fun forLevel(level: Int): Int = 50 * (level - 1) * level

    fun level(totalXp: Int): Int {
        var n = 1
        while (forLevel(n + 1) <= totalXp) n++
        return n
    }

    /** Joriy darajadagi progress (0..1). */
    fun progress(totalXp: Int): Float {
        val n = level(totalXp)
        val from = forLevel(n)
        val to = forLevel(n + 1)
        return (totalXp - from).toFloat() / (to - from)
    }

    fun rank(level: Int): String = when {
        level < 3 -> "Yangi boshlovchi"
        level < 6 -> "Izlanuvchi"
        level < 10 -> "Faol oʻquvchi"
        level < 15 -> "Bilimdon"
        level < 20 -> "Ustoz"
        level < 30 -> "Ekspert"
        else -> "Afsona"
    }
}

/** Nishonlarni tekshirish uchun hisoblagichlar. */
data class GameSnapshot(
    val totalXp: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lessons: Int = 0,
    val perfectLessons: Int = 0,
    val wordsLearned: Int = 0,
    val wordsMastered: Int = 0,
    val readings: Int = 0,
    val listenings: Int = 0,
    val perfectQuizzes: Int = 0,
    val writings: Int = 0,
    val speakings: Int = 0,
    val locks: Int = 0,
    val goalDays: Int = 0,
    val games: Int = 0,
    val bestCombo: Int = 0,
    val stories: Int = 0,
    val pron: Int = 0,
    val quests: Int = 0,
    val certs: Int = 0,
    val duels: Int = 0,
)

data class Achievement(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val target: Int,
    val value: (GameSnapshot) -> Int,
) {
    fun unlocked(s: GameSnapshot): Boolean = value(s) >= target
    fun progress(s: GameSnapshot): Float = (value(s).toFloat() / target).coerceIn(0f, 1f)
}

object Achievements {
    val all: List<Achievement> = listOf(
        Achievement("first_lesson", "🌱", "Birinchi qadam", "Birinchi darsni tugating", 1) { it.lessons },
        Achievement("lessons_10", "📘", "Oʻn dars", "10 ta darsni tugating", 10) { it.lessons },
        Achievement("lessons_50", "📚", "Kitobxon", "50 ta darsni tugating", 50) { it.lessons },
        Achievement("lessons_200", "🏛️", "Akademik", "200 ta darsni tugating", 200) { it.lessons },
        Achievement("perfect_1", "🎯", "Mergan", "Darsni bitta ham xatosiz tugating", 1) { it.perfectLessons },
        Achievement("perfect_20", "💎", "Benuqson", "20 ta darsni xatosiz tugating", 20) { it.perfectLessons },
        Achievement("streak_3", "🔥", "Uchqun", "3 kunlik seriya", 3) { it.bestStreak },
        Achievement("streak_7", "🔥", "Bir hafta", "7 kunlik seriya", 7) { it.bestStreak },
        Achievement("streak_30", "🌋", "Bir oy olovda", "30 kunlik seriya", 30) { it.bestStreak },
        Achievement("streak_100", "☄️", "Yuz kun", "100 kunlik seriya", 100) { it.bestStreak },
        Achievement("words_50", "🔤", "Soʻz yigʻuvchi", "50 ta soʻz oʻrganing", 50) { it.wordsLearned },
        Achievement("words_300", "🗂️", "Lugʻat boyligi", "300 ta soʻz oʻrganing", 300) { it.wordsLearned },
        Achievement("words_1000", "🧠", "Ming soʻz", "1000 ta soʻz oʻrganing", 1000) { it.wordsLearned },
        Achievement("mastered_100", "⭐", "Mustahkam xotira", "100 ta soʻzni mustahkamlang (21+ kun)", 100) { it.wordsMastered },
        Achievement("quiz_perfect", "🏆", "Toʻliq ball", "Hikoya savollariga 100% toʻgʻri javob bering", 1) { it.perfectQuizzes },
        Achievement("quests_10", "✅", "Vazifachi", "10 ta kunlik vazifani bajaring", 10) { it.quests },
        Achievement("quests_100", "🏅", "Har kuni ishda", "100 ta kunlik vazifani bajaring", 100) { it.quests },
        Achievement("cert_1", "🎓", "Birinchi sertifikat", "Daraja yakuniy imtihonidan oʻting", 1) { it.certs },
        Achievement("cert_6", "👑", "C2 yoʻli", "6 ta darajaning hammasidan sertifikat oling", 6) { it.certs },
        Achievement("duel_10", "⚔️", "Duelchi", "10 ta duel oʻynang", 10) { it.duels },
        Achievement("locks_10", "🔒", "Intizom", "Qulf darsini 10 marta bajaring", 10) { it.locks },
        Achievement("locks_100", "🛡️", "Temir iroda", "Qulf darsini 100 marta bajaring", 100) { it.locks },
        Achievement("story_1", "📚", "Hikoyaxon", "Birinchi hikoyani oʻqib, savollarga javob bering", 1) { it.stories },
        Achievement("stories_10", "📖", "Kitob suyar", "10 ta hikoyani oʻqing", 10) { it.stories },
        Achievement("pron_10", "🗣️", "Talaffuz ustasi", "10 ta talaffuz mashgʻulotini bajaring", 10) { it.pron },
        Achievement("games_1", "🎮", "Oʻyinchi", "Birinchi mini oʻyinni oʻynang", 1) { it.games },
        Achievement("games_25", "🕹️", "Oʻyin ishqibozi", "25 ta mini oʻyin oʻynang", 25) { it.games },
        Achievement("combo_15", "⚡", "Kombo ustasi", "Mini oʻyinda ketma-ket 15 ta toʻgʻri javob", 15) { it.bestCombo },
        Achievement("goal_7", "📅", "Maqsadga sodiq", "Kunlik maqsadni 7 kun bajaring", 7) { it.goalDays },
        Achievement("level_5", "🥉", "5-daraja", "5-darajaga yeting", Xp.forLevel(5)) { it.totalXp },
        Achievement("level_10", "🥈", "10-daraja", "10-darajaga yeting", Xp.forLevel(10)) { it.totalXp },
        Achievement("level_20", "🥇", "20-daraja", "20-darajaga yeting", Xp.forLevel(20)) { it.totalXp },
    )

    /** [before] holatida yoʻq, [after] holatida ochilgan nishonlar. */
    fun newlyUnlocked(before: Set<String>, after: GameSnapshot): List<Achievement> =
        all.filter { it.id !in before && it.unlocked(after) }
}

/** Mukofot: berilgan XP, yangi daraja (agar oshgan boʻlsa), yangi nishonlar, kunlik maqsad bajarildimi. */
data class Reward(
    val xp: Int,
    val totalXp: Int,
    val newLevel: Int?,
    val badges: List<Achievement>,
    val goalReachedNow: Boolean,
    val quests: List<Quest> = emptyList(),
)
