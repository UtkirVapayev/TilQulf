package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.Backup
import uz.tilqulf.app.lock.AlarmScheduler
import uz.tilqulf.app.ui.WordWidget
import java.io.InputStream
import java.io.OutputStream

/** Progressni faylga saqlash, fayldan tiklash va nolga tushirish. Qulf holati (“lock”) hech qachon tegilmaydi. */
object BackupStore {
    /** Progress fayllari (sozlamalarsiz). */
    val PROGRESS = listOf("course", "diagnostic", "game", "grammar", "minigames", "progress", "pron", "stats", "stories", "certs", "duel")
    private val ALL = PROGRESS + "settings"

    private fun prefs(ctx: Context, name: String) = ctx.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun export(ctx: Context, out: OutputStream) {
        val data = ALL.associateWith { prefs(ctx, it).all }
        out.bufferedWriter().use { it.write(Backup.encode(data)) }
    }

    /** true — tiklandi. Fayl notoʻgʻri boʻlsa hech narsa oʻzgarmaydi. */
    fun import(ctx: Context, input: InputStream): Boolean {
        val data = Backup.decode(input.bufferedReader().use { it.readText() }) ?: return false
        if (data.keys.none { it in ALL }) return false
        for (name in ALL) {
            val map = data[name] ?: continue
            val e = prefs(ctx, name).edit().clear()
            for ((k, v) in map) {
                @Suppress("UNCHECKED_CAST")
                when (v) {
                    is String -> e.putString(k, v)
                    is Int -> e.putInt(k, v)
                    is Long -> e.putLong(k, v)
                    is Float -> e.putFloat(k, v)
                    is Boolean -> e.putBoolean(k, v)
                    is Set<*> -> e.putStringSet(k, v as Set<String>)
                }
            }
            e.commit()
        }
        AlarmScheduler.scheduleAll(ctx)
        WordWidget.refresh(ctx)
        return true
    }

    /** Barcha oʻqish natijalarini oʻchiradi (sozlamalar va qulf jadvali qoladi). */
    fun resetProgress(ctx: Context) {
        for (name in PROGRESS) prefs(ctx, name).edit().clear().commit()
        WordWidget.refresh(ctx)
    }
}
