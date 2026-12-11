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

    /** Qulf ochilishidan oldin bitta talaffuz mashqi (minimal juftlar eshitish testi) ham talab qilinadi. */
    var pronInLock: Boolean
        get() = sp.getBoolean("pron_in_lock", false)
        set(v) { sp.edit().putBoolean("pron_in_lock", v).apply() }

    /** Writing/Speaking baholash uchun Claude API kaliti (faqat shu telefonda saqlanadi). */
    var apiKey: String
        get() = sp.getString("ai_key", "") ?: ""
        set(v) { sp.edit().putString("ai_key", v.trim()).apply() }

    /** Gemini (Google AI Studio) kaliti — faqat shu telefonda saqlanadi. */
    var geminiKey: String
        get() = sp.getString("gemini_key", "") ?: ""
        set(v) { sp.edit().putString("gemini_key", v.trim()).apply() }

    /** Gemini modeli (“Tekshirish” tugmasi mos modelni avtomatik tanlaydi). */
    var geminiModel: String
        get() = sp.getString("gemini_model", null) ?: uz.tilqulf.app.ai.GeminiProtocol.DEFAULT_MODEL
        set(v) { sp.edit().putString("gemini_model", v.trim()).apply() }

    /** Baholash provayderi. Tanlanmagan boʻlsa: Claude kaliti bor boʻlsa — Claude, aks holda Gemini. */
    var aiProvider: uz.tilqulf.app.ai.AiProvider
        get() = sp.getString("ai_provider", null)?.let { uz.tilqulf.app.ai.AiProvider.byId(it) }
            ?: if (apiKey.isNotBlank()) uz.tilqulf.app.ai.AiProvider.CLAUDE else uz.tilqulf.app.ai.AiProvider.GEMINI
        set(v) { sp.edit().putString("ai_provider", v.id).apply() }

    var scheduledCodes: Set<String>
        get() = sp.getStringSet("scheduled_codes", emptySet()) ?: emptySet()
        set(v) { sp.edit().putStringSet("scheduled_codes", v).apply() }
}
