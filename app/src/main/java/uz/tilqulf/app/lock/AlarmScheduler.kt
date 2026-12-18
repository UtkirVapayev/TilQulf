package uz.tilqulf.app.lock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import uz.tilqulf.app.core.TimeUtil
import uz.tilqulf.app.data.AppSettings
import java.time.LocalDateTime
import java.time.ZoneId

object AlarmScheduler {
    const val ACTION_LOCK = "uz.tilqulf.app.ACTION_LOCK"
    const val ACTION_RETRY = "uz.tilqulf.app.ACTION_RETRY"
    private const val RETRY_CODE = 777_777

    private fun intent(ctx: Context, action: String) = Intent(ctx, AlarmReceiver::class.java).setAction(action)

    private fun codeFor(time: String) = time.hashCode()

    /** Barcha eski signallarni bekor qilib, sozlamalardagi vaqtlar uchun keyingi signallarni qoʻyadi. */
    fun scheduleAll(ctx: Context) {
        ReminderReceiver.schedule(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val settings = AppSettings(ctx)
        for (code in settings.scheduledCodes) {
            val c = code.toIntOrNull() ?: continue
            PendingIntent.getBroadcast(
                ctx, c, intent(ctx, ACTION_LOCK), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )?.let { am.cancel(it); it.cancel() }
        }
        if (!settings.lockEnabled) {
            settings.scheduledCodes = emptySet()
            return
        }
        val now = LocalDateTime.now()
        val codes = mutableSetOf<String>()
        for (t in settings.times) {
            val time = TimeUtil.parseHhMm(t) ?: continue
            val at = TimeUtil.nextOccurrence(time, now).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val pi = PendingIntent.getBroadcast(
                ctx, codeFor(t), intent(ctx, ACTION_LOCK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            setExact(am, at, pi)
            codes += codeFor(t).toString()
        }
        settings.scheduledCodes = codes
    }

    /** Masalan telefon qoʻngʻirogʻi paytida: bir necha daqiqadan soʻng qayta urinish. */
    fun scheduleRetry(ctx: Context, minutes: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            ctx, RETRY_CODE, intent(ctx, ACTION_RETRY),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        setExact(am, System.currentTimeMillis() + minutes * 60_000L, pi)
    }

    fun canScheduleExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun setExact(am: AlarmManager, at: Long, pi: PendingIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }
}
