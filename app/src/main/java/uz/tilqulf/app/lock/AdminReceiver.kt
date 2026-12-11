package uz.tilqulf.app.lock

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import uz.tilqulf.app.R

/**
 * Qurilma administratori: ilovani oʻchirib tashlashdan himoya qiladi.
 * Agar `adb shell dpm set-device-owner uz.tilqulf.app/.lock.AdminReceiver` bajarilsa,
 * toʻliq kiosk (Lock Task) rejimi yoqiladi — eng qatʼiy qulf.
 */
class AdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        context.getString(R.string.admin_disable_warning)

    companion object {
        fun component(ctx: Context) = ComponentName(ctx, AdminReceiver::class.java)

        fun isAdmin(ctx: Context): Boolean =
            ctx.getSystemService(DevicePolicyManager::class.java).isAdminActive(component(ctx))

        fun isDeviceOwner(ctx: Context): Boolean =
            ctx.getSystemService(DevicePolicyManager::class.java).isDeviceOwnerApp(ctx.packageName)
    }
}
