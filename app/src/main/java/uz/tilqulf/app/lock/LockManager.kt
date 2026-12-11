package uz.tilqulf.app.lock

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import uz.tilqulf.app.R
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.ui.LockActivity
import java.time.LocalDate

/** Qulf holatini boshqaradi. Holat SharedPreferences'da saqlanadi, shuning uchun qayta yuklashdan keyin ham saqlanadi. */
object LockManager {
    const val CHANNEL_ID = "lock_channel"
    private const val NOTIF_ID = 1001

    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("lock", Context.MODE_PRIVATE)

    fun isLocked(ctx: Context): Boolean {
        val s = sp(ctx)
        if (!s.getBoolean("locked", false)) return false
        val max = AppSettings(ctx).maxLockMinutes
        val started = s.getLong("started_at", 0L)
        if (max > 0 && System.currentTimeMillis() - started > max * 60_000L) {
            unlock(ctx, completed = false)
            return false
        }
        return true
    }

    /** Avtomatik ochilishgacha qolgan vaqt (ms) yoki null (cheklovsiz). */
    fun autoUnlockAt(ctx: Context): Long? {
        val max = AppSettings(ctx).maxLockMinutes
        if (max <= 0) return null
        return sp(ctx).getLong("started_at", 0L) + max * 60_000L
    }

    fun lock(ctx: Context) {
        sp(ctx).edit().putBoolean("locked", true).putLong("started_at", System.currentTimeMillis()).apply()
        showLockNotification(ctx)
        launchLockScreen(ctx, wake = true)
    }

    fun unlock(ctx: Context, completed: Boolean) {
        val e = sp(ctx).edit().putBoolean("locked", false)
        if (completed) e.putLong("last_completed", System.currentTimeMillis())
        e.apply()
        NotificationManagerCompat.from(ctx).cancel(NOTIF_ID)
    }

    /** Ixtiyoriy mashq tugaganda: navbatdagi qulfni oʻtkazib yuborish uchun belgilaydi. */
    fun markCompleted(ctx: Context) {
        sp(ctx).edit().putLong("last_completed", System.currentTimeMillis()).apply()
    }

    fun recentlyCompleted(ctx: Context, minutes: Int): Boolean {
        if (minutes <= 0) return false
        val last = sp(ctx).getLong("last_completed", 0L)
        return System.currentTimeMillis() - last < minutes * 60_000L
    }

    /** PIN oʻrnatilmagan boʻlsa: kuniga 1 marta favqulodda ochish. */
    fun emergencyAvailableToday(ctx: Context): Boolean =
        sp(ctx).getLong("emergency_day", Long.MIN_VALUE) != LocalDate.now().toEpochDay()

    fun useEmergency(ctx: Context) {
        sp(ctx).edit().putLong("emergency_day", LocalDate.now().toEpochDay()).apply()
        unlock(ctx, completed = false)
    }

    /**
     * Qulf ekranini ochadi. [wake] = true faqat rejalashtirilgan qulf vaqtida: ekranni yoqadi.
     * Boshqa hollarda (masalan, boshqa ilovadan qaytarish) ekran yoqilmaydi — quvvat tugmasi ishlaydi.
     */
    fun launchLockScreen(ctx: Context, wake: Boolean = false) {
        val i = Intent(ctx, LockActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(LockActivity.EXTRA_WAKE, wake)
        try {
            ctx.startActivity(i)
        } catch (_: Exception) {
            // Fon cheklovlari: toʻliq ekranli bildirishnoma zaxira yoʻl sifatida ishlaydi.
        }
    }

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(
                CHANNEL_ID, ctx.getString(R.string.channel_lock), NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = ctx.getString(R.string.channel_lock_desc) }
            nm.createNotificationChannel(ch)
        }
    }

    @SuppressLint("MissingPermission")
    private fun showLockNotification(ctx: Context) {
        ensureChannel(ctx)
        val pi = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_lock)
            .setContentTitle(ctx.getString(R.string.notif_title))
            .setContentText(ctx.getString(R.string.notif_text))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(NOTIF_ID, n)
        } catch (_: SecurityException) {
        }
    }
}
