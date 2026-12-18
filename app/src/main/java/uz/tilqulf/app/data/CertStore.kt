package uz.tilqulf.app.data

import android.content.Context
import uz.tilqulf.app.core.Certificate
import uz.tilqulf.app.core.Course

/** Daraja sertifikatlari (har darajada eng yaxshi natija saqlanadi). */
class CertStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("certs", Context.MODE_PRIVATE)

    fun get(level: String): Certificate? = Certificate.decode(sp.getString(level, null))

    fun all(): List<Certificate> = Course.levels.mapNotNull { get(it.code) }

    /** true — yangi yoki yaxshilangan sertifikat saqlandi. */
    fun save(c: Certificate): Boolean {
        val old = get(c.level)
        if (old != null && old.percent >= c.percent) return false
        sp.edit().putString(c.level, c.encode()).apply()
        return true
    }
}
