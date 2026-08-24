package top.loafman.GSLauncher

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import top.loafman.GSLauncher.apps.AppLoader

/**
 * 第四层：无障碍守护（看门狗）。
 *
 * 职责：
 * 1. 拦截"逃逸"——检测到非授权的可启动应用抢占前台时，执行 GLOBAL_ACTION_HOME
 *    把桌面（本应用，即 HOME）拉回最前；从桌面点开的那个应用会被临时放行。
 * 2. 通知面板/快捷设置下拉时自动收起。
 *
 * 关键约束：
 * - 灭屏/锁屏（!isInteractive）阶段一律不动作，避免误关 PIN 弹窗/管理页/解锁界面；
 * - systemui 事件只认"通知面板/快捷设置"窗口，其它（keyguard、音量条等）全部忽略；
 * - 只对 LAUNCHER 类别应用生效，输入法、系统对话框不受影响。
 */
class KioskAccessibilityService : AccessibilityService() {

    private var launchablePackages: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        refreshLaunchables()
    }

    private fun refreshLaunchables() {
        launchablePackages = packageManager
            .queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
            )
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        if (!Prefs.guardEnabled(this)) return
        if (e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!power.isInteractive) return // 灭屏/锁屏阶段不动作

        val pkg = e.packageName?.toString() ?: return
        when {
            // 智牛英语是此设备的唯一业务应用，始终允许它留在前台。
            pkg != packageName &&
                pkg != AppLoader.ZHINIU_ENGLISH_PACKAGE &&
                pkg != Prefs.lastLaunched(this) &&
                pkg in launchablePackages -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
                refreshLaunchables() // 顺带刷新，覆盖新装应用
            }
        }
    }

    override fun onInterrupt() {
        // 无需处理
    }

}
