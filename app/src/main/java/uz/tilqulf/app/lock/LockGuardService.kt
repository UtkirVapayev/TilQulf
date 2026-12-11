package uz.tilqulf.app.lock

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.os.PowerManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager

/**
 * Qulf faol boʻlganda foydalanuvchi boshqa ilovaga (bosh ekran, sozlamalar, ...) oʻtsa,
 * darhol dars ekraniga qaytaradi. Favqulodda qoʻngʻiroq uchun telefon ilovalari ruxsat etilgan.
 */
class LockGuardService : AccessibilityService() {
    private var lastLaunch = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg in allowedPackages()) return
        if (!LockManager.isLocked(this)) return
        // Ekran oʻchirilgan yoki tizim qulf ekrani koʻrsatilgan boʻlsa — aralashmaymiz,
        // aks holda quvvat tugmasi bosilganda ekran qayta yonib ketadi.
        if (getSystemService(PowerManager::class.java)?.isInteractive == false) return
        if (getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunch < 400) return
        lastLaunch = now
        LockManager.launchLockScreen(this)
    }

    override fun onInterrupt() {}

    private fun allowedPackages(): Set<String> {
        val set = mutableSetOf(
            "com.android.systemui",
            "com.android.keyguard",
            "com.miui.aod",
            "com.samsung.android.app.aodservice",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.android.emergency",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
        )
        try {
            getSystemService(TelecomManager::class.java)?.defaultDialerPackage?.let { set += it }
        } catch (_: Exception) {
        }
        // Klaviaturalar: matn kiritish paytida qulf ekrani qayta ochilmasligi kerak.
        getSystemService(InputMethodManager::class.java)?.enabledInputMethodList?.forEach { set += it.packageName }
        return set
    }

    companion object {
        fun isEnabled(ctx: Context): Boolean {
            val enabled = Settings.Secure.getString(
                ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val me = ComponentName(ctx, LockGuardService::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
