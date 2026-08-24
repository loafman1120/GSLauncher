package top.loafman.GSLauncher

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import top.loafman.GSLauncher.apps.AppLoader

/**
 * 第三层：Kiosk 策略管理。
 *
 * 前提：本应用通过 `dpm set-device-owner` 被设置为 DeviceOwner。
 * 之后 LockTask 将变成"完全固定"模式：状态栏、最近任务、返回退出全部被系统级禁用，
 * 只有白名单应用可以启动，比普通 startLockTask()（长按返回+最近任务可解）强得多。
 */
object KioskManager {

    private fun dpm(context: Context): DevicePolicyManager =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    fun adminComponent(context: Context): ComponentName =
        KioskAdminReceiver.component(context)

    /** 本应用是否为 DeviceOwner（决定能否启用强 Kiosk） */
    fun isDeviceOwner(context: Context): Boolean =
        dpm(context).isDeviceOwnerApp(context.packageName)

    /**
     * 应用 LockTask 策略：
     * 1. 将本应用自身加入 LockTask 白名单；
     * 2. 关闭 LockTask 模式下的系统退出手段（状态栏、全局动作等）。
     * 如需把被管控的"业务应用"也加入白名单，把包名追加进数组即可。
     */
    fun applyLockTaskPolicy(
        context: Context,
        extraAllowedPackages: Array<String> = arrayOf(
            AppLoader.ZHINIU_ENGLISH_PACKAGE,
            "com.android.settings"
        )
    ) {
        if (!isDeviceOwner(context)) return
        val dpm = dpm(context)
        val admin = adminComponent(context)

        val allowed = arrayOf(context.packageName) + extraAllowedPackages
        dpm.setLockTaskPackages(admin, allowed)
        dpm.setStatusBarDisabled(admin, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // 保留顶部系统信息、通知栏/快捷设置、HOME 与电源全局操作；最近任务保持禁用。
            dpm.setLockTaskFeatures(
                admin,
                DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO or
                    DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS or
                    DevicePolicyManager.LOCK_TASK_FEATURE_HOME or
                    DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS
            )
        }
    }

    /** 退出 Kiosk（调试用）：解除固定并清除策略 */
    fun releaseKiosk(context: Context) {
        if (!isDeviceOwner(context)) return
        val dpm = dpm(context)
        val admin = adminComponent(context)
        dpm.setLockTaskPackages(admin, arrayOf())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // LOCK_TASK_FEATURE_ALL 属 TestApi，这里用全部公开特性按位或还原
            dpm.setLockTaskFeatures(
                admin,
                DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO or
                    DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS or
                    DevicePolicyManager.LOCK_TASK_FEATURE_HOME or
                    DevicePolicyManager.LOCK_TASK_FEATURE_OVERVIEW or
                    DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS or
                    DevicePolicyManager.LOCK_TASK_FEATURE_KEYGUARD
            )
        }
    }

    /**
     * DeviceOwner 直接代开无障碍守护服务（免手动去设置里开）。
     * 非 DeviceOwner 返回 false，需要用户手动开启或 adb 命令。
     */
    fun enableAccessibility(context: Context): Boolean {
        if (!isDeviceOwner(context)) return false
        return try {
            val dpm = dpm(context)
            val admin = adminComponent(context)
            val cn = ComponentName(context, KioskAccessibilityService::class.java).flattenToString()
            dpm.setSecureSetting(admin, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, cn)
            dpm.setSecureSetting(admin, Settings.Secure.ACCESSIBILITY_ENABLED, "1")
            true
        } catch (e: Exception) {
            false
        }
    }

}
