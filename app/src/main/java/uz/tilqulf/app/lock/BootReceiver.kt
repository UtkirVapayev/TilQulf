package uz.tilqulf.app.lock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Qayta yuklash, yangilanish yoki vaqt oʻzgarganda signallarni tiklaydi va faol qulfni qayta koʻrsatadi. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        AlarmScheduler.scheduleAll(ctx)
        if (LockManager.isLocked(ctx)) LockManager.launchLockScreen(ctx)
    }
}
