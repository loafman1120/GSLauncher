package top.loafman.GSLauncher

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * 第三层：设备管理员接收器。
 * 激活为 DeviceOwner 后可使用 LockTask（任务锁定）实现"完全不可退出"。
 *
 * 用 ADB 激活（设备必须无账号、未配置过 DeviceOwner）：
 *   adb shell dpm set-device-owner top.loafman.GSLauncher/.KioskAdminReceiver
 */
class KioskAdminReceiver : DeviceAdminReceiver() {

    companion object {
        fun component(context: Context): ComponentName =
            ComponentName(context, KioskAdminReceiver::class.java)
    }

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
    }
}
