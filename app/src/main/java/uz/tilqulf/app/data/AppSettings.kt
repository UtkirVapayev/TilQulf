package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.TimeUtil
import uz.tilqulf.app.core.Topics

class AppSettings(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Qulf vaqtlari, "HH:mm" koʻrinishida. */
    var times: List<String>
        get() = (sp.getStringSet("times", setOf("08:00", "20:00")) ?: emptySet())
            .filter { TimeUtil.parseHhMm(it) != null }.sorted()
        set(v) { sp.edit().putStringSet("times", v.toSet()).apply() }

    var lockEnabled: Boolean
        get() = sp.getBoolean("lock_enabled", false)
        set(v) { sp.edit().putBoolean("lock_enabled", v).apply() }

    var newWordsPerSession: Int
        get() = sp.getInt("new_words", 5)
        set(v) { sp.edit().putInt("new_words", v.coerceIn(1, 15)).apply() }

    /** Shu muddatdan keyin qulf avtomatik ochiladi (xavfsizlik). 0 = cheklovsiz. */
    var maxLockMinutes: Int
        get() = sp.getInt("max_lock_minutes", 60)
        set(v) { sp.edit().putInt("max_lock_minutes", v).apply() }

    /** Agar foydalanuvchi shuncha daqiqa ichida darsni tugatgan boʻlsa, qulf oʻtkazib yuboriladi. */
    var skipIfRecentMinutes: Int
        get() = sp.getInt("skip_recent", 30)
        set(v) { sp.edit().putInt("skip_recent", v).apply() }

    /** Ota-ona / nazoratchi PIN kodi (favqulodda ochish uchun). Boʻsh = PINsiz rejim. */
    var pin: String
        get() = sp.getString("pin", "") ?: ""
        set(v) { sp.edit().putString("pin", v).apply() }

    /** Yangi soʻzlar olinadigan mavzular. */
    var topics: Set<String>
        get() = (sp.getStringSet("topics", null) ?: Topics.keys).filter { it in Topics.keys }.toSet()
            .ifEmpty { Topics.keys }
        set(v) { sp.edit().putStringSet("topics", v).apply() }

    /** Qulf ochilishidan oldin darsdan keyin bitta hikoya (oʻqish + savollar) ham talab qilinadi. */
    var storyInLock: Boolean
        get() = sp.getBoolean("story_in_lock", false)
        set(v) { sp.edit().putBoolean("story_in_lock", v).apply() }

    /** Qulf ekranida dars oʻrniga mini oʻyin tanlash imkoni (150+ ball toʻplash kerak). */
    var gameInLock: Boolean
        get() = sp.getBoolean("game_in_lock", true)
        set(v) { sp.edit().putBoolean("game_in_lock", v).apply() }

    /** Ketma-ket oʻyin bilan ochishlar chegarasi (0 — cheklanmagan). */
    var gameStreakLimit: Int
        get() = sp.getInt("game_streak_limit", uz.tilqulf.app.core.LockGame.DEFAULT_STREAK_LIMIT)
        set(v) { sp.edit().putInt("game_streak_limit", v).apply() }

    /** Oxirgi qulflarda ketma-ket necha marta oʻyin bilan ochilgan. */
    var gameStreak: Int
        get() = sp.getInt("game_streak", 0)
        set(v) { sp.edit().putInt("game_streak", v).apply() }

    /** Qulf ochilishidan oldin shadowing (5 ta gapni ovoz chiqarib takrorlash) ham talab qilinadi. */
    var shadowInLock: Boolean
        get() = sp.getBoolean("shadow_in_lock", false)
        set(v) { sp.edit().putBoolean("shadow_in_lock", v).apply() }

    /** Qulf ochilishidan oldin diktant (5 ta gapni eshitib yozish) ham talab qilinadi. */
    var dictationInLock: Boolean
        get() = sp.getBoolean("dictation_in_lock", false)
        set(v) { sp.edit().putBoolean("dictation_in_lock", v).apply() }

    /** Qulf ochilishidan oldin bitta grammatika mavzusi (takrorlash yoki yangi) ham talab qilinadi. */
    var grammarInLock: Boolean
        get() = sp.getBoolean("grammar_in_lock", false)
        set(v) { sp.edit().putBoolean("grammar_in_lock", v).apply() }

    /** Qulf ochilishidan oldin bitta talaffuz mashqi (minimal juftlar eshitish testi) ham talab qilinadi. */
    var pronInLock: Boolean
        get() = sp.getBoolean("pron_in_lock", false)
        set(v) { sp.edit().putBoolean("pron_in_lock", v).apply() }

    /**
     * Qulf paytida Android'ning “Ilovani mahkamlash” (screen pinning) funksiyasidan foydalanish.
     * Maxsus ruxsat talab qilmaydi; Android har safar tasdiq soʻraydi.
     */
    var pinScreen: Boolean
        get() = sp.getBoolean("pin_screen", false)
        set(v) { sp.edit().putBoolean("pin_screen", v).apply() }

    /** Mavzu: 0 — telefon bilan bir xil, 1 — yorugʻ, 2 — qorongʻi. */
    var themeMode: Int
        get() = sp.getInt("theme", 0)
        set(v) { sp.edit().putInt("theme", v).apply() }

    /** Talaffuz (TTS) tezligi: 0.7 sekin … 1.1 tez. */
    var speechRate: Float
        get() = sp.getFloat("speech_rate", 0.95f)
        set(v) { sp.edit().putFloat("speech_rate", v).apply() }

    /** Talaffuz aksenti: "US" yoki "GB". */
    var accent: String
        get() = sp.getString("accent", "US") ?: "US"
        set(v) { sp.edit().putString("accent", v).apply() }

    /** Kunlik eslatma: belgilangan vaqtgacha mashq qilinmagan boʻlsa bildirishnoma. */
    var reminderEnabled: Boolean
        get() = sp.getBoolean("reminder", true)
        set(v) { sp.edit().putBoolean("reminder", v).apply() }

    var reminderTime: String
        get() = sp.getString("reminder_time", "20:00") ?: "20:00"
        set(v) { sp.edit().putString("reminder_time", v).apply() }

    /** Birinchi ochilishdagi sozlash yoʻriqnomasi tugatilganmi. */
    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) { sp.edit().putBoolean("onboarded", v).apply() }

    /** Foydalanuvchi ismi (sertifikat va duel uchun). */
    var userName: String
        get() = sp.getString("user_name", "") ?: ""
        set(v) { sp.edit().putString("user_name", v.take(30)).apply() }

    /** Eski versiyalardagi IELTS AI kalitlarini telefondan oʻchiradi (endi ishlatilmaydi). */
    fun purgeLegacy() {
        if (sp.contains("ai_key") || sp.contains("gemini_key")) {
            sp.edit().remove("ai_key").remove("gemini_key").remove("gemini_model").remove("ai_provider")
                .remove("reading_in_lock").remove("listening_in_lock").apply()
        }
    }

    var scheduledCodes: Set<String>
        get() = sp.getStringSet("scheduled_codes", emptySet()) ?: emptySet()
        set(v) { sp.edit().putStringSet("scheduled_codes", v).apply() }
}
