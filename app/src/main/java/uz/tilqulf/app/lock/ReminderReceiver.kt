package uz.tilqulf.app.lock

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import uz.tilqulf.app.R
import uz.tilqulf.app.core.TimeUtil
import uz.tilqulf.app.data.AppSettings
import uz.tilqulf.app.data.Stats
import uz.tilqulf.app.ui.MainActivity
import java.time.LocalDateTime
import java.time.ZoneId

/** Kunlik eslatma: belgilangan vaqtgacha bugun mashq qilinmagan boʻlsa — seriya uzilmasin deb bildirishnoma. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val settings = AppSettings(ctx)
        if (settings.reminderEnabled && !Stats(ctx).doneToday) show(ctx, Stats(ctx).streak)
        schedule(ctx)
    }

    companion object {
        private const val CHANNEL_ID = "reminder_channel"
        private const val CODE = 424_242
        private const val NOTIF_ID = 4242

        private fun pending(ctx: Context) = PendingIntent.getBroadcast(
            ctx, CODE, Intent(ctx, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /** Keyingi eslatmani qoʻyadi (oʻchirilgan boʻlsa bekor qiladi). Aniq vaqt shart emas — batareyani tejaydi. */
        fun schedule(ctx: Context) {
            val am = ctx.getSystemService(AlarmManager::class.java)
            val pi = pending(ctx)
            am.cancel(pi)
            val settings = AppSettings(ctx)
            if (!settings.reminderEnabled) return
            val t = TimeUtil.parseHhMm(settings.reminderTime) ?: return
            val at = TimeUtil.nextOccurrence(t, LocalDateTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }

        @SuppressLint("MissingPermission")
        private fun show(ctx: Context, streak: Int) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Kunlik eslatma", NotificationManager.IMPORTANCE_DEFAULT)
                        .apply { description = "Bugun mashq qilinmagan boʻlsa eslatadi" },
                )
            }
            val open = PendingIntent.getActivity(
                ctx, 1, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val text = if (streak > 0) "🔥 $streak kunlik seriyangiz uzilmasin — 5 daqiqalik dars yetarli." else "Bugun hali mashq qilmadingiz — 5 daqiqa ajrating."
            val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_lock)
                .setContentTitle("NowEnglish: bugungi dars")
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            try {
                NotificationManagerCompat.from(ctx).notify(NOTIF_ID, n)
            } catch (_: SecurityException) {
            }
        }
    }
}
