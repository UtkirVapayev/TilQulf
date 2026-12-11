package uz.tilqulf.app

import android.app.Application
import uz.tilqulf.app.lock.AlarmScheduler
import uz.tilqulf.app.lock.LockManager

class TilQulfApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LockManager.ensureChannel(this)
        AlarmScheduler.scheduleAll(this)
    }
}
