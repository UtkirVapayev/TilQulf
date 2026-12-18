package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.Achievements
import uz.tilqulf.app.core.GameSnapshot
import uz.tilqulf.app.core.Quest
import uz.tilqulf.app.core.Quests
import uz.tilqulf.app.core.Reward
import uz.tilqulf.app.core.Xp
import java.time.LocalDate

/** XP, kunlik maqsad, hisoblagichlar va ochilgan nishonlar. */
class GameStore(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("game", Context.MODE_PRIVATE)

    init {
        // Eski versiyadan oʻtganlar uchun: oldingi darslar soni hisobga olinadi.
        if (!sp.contains("lessons")) sp.edit().putInt("lessons", Stats(app).sessions).apply()
    }

    val totalXp: Int get() = sp.getInt("xp", 0)

    var dailyGoal: Int
        get() = sp.getInt("goal", 50)
        set(v) { sp.edit().putInt("goal", v).apply() }

    val todayXp: Int
        get() = if (sp.getLong("xp_day", -1) == LocalDate.now().toEpochDay()) sp.getInt("xp_today", 0) else 0

    /** Kunlik XP tarixi (epochDay → XP), soʻnggi 60 kun. */
    fun dailyXp(): Map<Long, Int> = (sp.getString("xp_log", "") ?: "").split(',').mapNotNull {
        val p = it.split(':')
        val d = p.getOrNull(0)?.toLongOrNull()
        val x = p.getOrNull(1)?.toIntOrNull()
        if (d != null && x != null) d to x else null
    }.toMap()

    private fun encodeLog(log: Map<Long, Int>, today: Long): String =
        log.filterKeys { it > today - 60 }.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

    /** Bugungi hisoblagichlar (darslar, oʻyinlar, XP, ...) — kunlik vazifalar uchun. */
    fun daily(): Map<String, Int> {
        if (sp.getLong("d_day", -1) != LocalDate.now().toEpochDay()) return emptyMap()
        return (sp.getString("d_counts", "") ?: "").split(',').mapNotNull {
            val p = it.split(':')
            val v = p.getOrNull(1)?.toIntOrNull()
            if (p.size == 2 && v != null) p[0] to v else null
        }.toMap()
    }

    /** Bugungi vazifalar va bajarilganlari. */
    fun todayQuests(): List<Quest> = Quests.forDay(LocalDate.now().toEpochDay())

    val questsDone: Int get() = sp.getInt("quests", 0)

    val unlocked: Set<String> get() = sp.getStringSet("badges", emptySet()) ?: emptySet()

    fun snapshot(): GameSnapshot {
        val summary = WordRepository(app).summary()
        val streak = Stats(app).streak
        return GameSnapshot(
            totalXp = totalXp,
            streak = streak,
            bestStreak = maxOf(sp.getInt("best_streak", 0), streak),
            lessons = sp.getInt("lessons", 0),
            perfectLessons = sp.getInt("perfect", 0),
            wordsLearned = summary.learned,
            wordsMastered = summary.mastered,
            readings = sp.getInt("readings", 0),
            listenings = sp.getInt("listenings", 0),
            perfectQuizzes = sp.getInt("perfect_quiz", 0),
            writings = sp.getInt("writings", 0),
            speakings = sp.getInt("speakings", 0),
            locks = sp.getInt("locks", 0),
            goalDays = sp.getInt("goal_days", 0),
            games = sp.getInt("games", 0),
            bestCombo = sp.getInt("best_combo", 0),
            stories = sp.getInt("stories", 0),
            pron = sp.getInt("pron", 0),
            quests = sp.getInt("quests", 0),
            certs = sp.getInt("certs", 0),
            duels = sp.getInt("duels", 0),
        )
    }

    /**
     * XP beradi va hisoblagichlarni oshiradi ([counters]: kalit → qoʻshiladigan qiymat).
     * Yangi daraja, yangi nishonlar va kunlik maqsad bajarilganini qaytaradi.
     */
    @Synchronized
    fun award(xp: Int, counters: Map<String, Int> = emptyMap(), maxima: Map<String, Int> = emptyMap()): Reward {
        val beforeXp = totalXp
        val beforeToday = todayXp
        val goal = dailyGoal
        val after = beforeXp + xp
        val afterToday = beforeToday + xp
        val goalNow = beforeToday < goal && afterToday >= goal
        val day = LocalDate.now().toEpochDay()
        val e = sp.edit()
            .putString("xp_log", encodeLog(dailyXp() + (day to (dailyXp()[day] ?: 0) + xp), day))
            .putInt("xp", after)
            .putInt("xp_today", afterToday)
            .putLong("xp_day", LocalDate.now().toEpochDay())
        for ((k, v) in counters) e.putInt(k, sp.getInt(k, 0) + v)
        for ((k, v) in maxima) e.putInt(k, maxOf(sp.getInt(k, 0), v))
        if (goalNow) e.putInt("goal_days", sp.getInt("goal_days", 0) + 1)
        // Kunlik hisoblagichlar va vazifalar: yangi bajarilgan vazifa uchun bonus XP.
        val dailyBefore = daily()
        val dailyAfter = dailyBefore.toMutableMap()
        for ((k, v) in counters) if (v > 0) dailyAfter[k] = (dailyAfter[k] ?: 0) + v
        dailyAfter[Quests.XP_COUNTER] = (dailyAfter[Quests.XP_COUNTER] ?: 0) + xp
        val doneQuests = Quests.newlyDone(todayQuests(), dailyBefore, dailyAfter)
        val bonus = doneQuests.sumOf { it.xp }
        e.putLong("d_day", day)
            .putString("d_counts", dailyAfter.entries.joinToString(",") { "${it.key}:${it.value}" })
        if (bonus > 0) {
            e.putInt("xp", after + bonus)
                .putInt("xp_today", afterToday + bonus)
                .putString("xp_log", encodeLog(dailyXp() + (day to (dailyXp()[day] ?: 0) + xp + bonus), day))
                .putInt("quests", sp.getInt("quests", 0) + doneQuests.size)
        }
        e.commit()

        val snap = snapshot()
        val before = unlocked
        val newBadges = Achievements.newlyUnlocked(before, snap)
        sp.edit()
            .putInt("best_streak", snap.bestStreak)
            .putStringSet("badges", before + newBadges.map { it.id })
            .apply()
        val lvBefore = Xp.level(beforeXp)
        uz.tilqulf.app.ui.WordWidget.refresh(app)
        val lvAfter = Xp.level(after + bonus)
        return Reward(xp + bonus, after + bonus, if (lvAfter > lvBefore) lvAfter else null, newBadges, goalNow, doneQuests)
    }
}
