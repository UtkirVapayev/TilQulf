package uz.tilqulf.app.lock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import uz.tilqulf.app.data.AppSettings

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val action = intent.action
        if (action != AlarmScheduler.ACTION_LOCK && action != AlarmScheduler.ACTION_RETRY) return
        // Ertangi signalni darhol qayta rejalashtiramiz.
        if (action == AlarmScheduler.ACTION_LOCK) AlarmScheduler.scheduleAll(ctx)

        val settings = AppSettings(ctx)
        if (!settings.lockEnabled) return
        if (LockManager.recentlyCompleted(ctx, settings.skipIfRecentMinutes)) return
        if (isInCall(ctx)) {
            AlarmScheduler.scheduleRetry(ctx, 5)
            return
        }
        LockManager.lock(ctx)
    }

    private fun isInCall(ctx: Context): Boolean {
        val mode = ctx.getSystemService(AudioManager::class.java).mode
        return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    }
}
