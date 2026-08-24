package top.loafman.GSLauncher

import android.content.Context

/** 轻量配置存储：管理员 PIN、守护开关、放行包名 */
object Prefs {
    private const val FILE = "kiosk"
    const val DEFAULT_PIN = "123456"

    private fun sp(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun pin(context: Context): String =
        sp(context).getString("admin_pin", DEFAULT_PIN) ?: DEFAULT_PIN

    fun setPin(context: Context, value: String) =
        sp(context).edit().putString("admin_pin", value).apply()

    /** 无障碍守护总开关（默认开；服务实际生效还需系统里开启无障碍） */
    fun guardEnabled(context: Context): Boolean = sp(context).getBoolean("guard_on", true)

    fun setGuardEnabled(context: Context, value: Boolean) =
        sp(context).edit().putBoolean("guard_on", value).apply()

    /** 当前允许在前台的业务应用（从桌面网格点启动的哪一个），回桌面时清空 */
    fun lastLaunched(context: Context): String? =
        sp(context).getString("last_launched", null)

    fun setLastLaunched(context: Context, pkg: String?) =
        sp(context).edit().putString("last_launched", pkg).apply()

    /** 屏幕固定（LockTask 锁定）持久开关：灭屏退出固定后，回桌面自动重新上锁 */
    fun pinLockEnabled(context: Context): Boolean = sp(context).getBoolean("pin_lock", false)

    fun setPinLockEnabled(context: Context, value: Boolean) =
        sp(context).edit().putBoolean("pin_lock", value).apply()

    /** 首次启动是否已自动尝试过 Dhizuku 开无障碍 */
    fun dhizukuTried(context: Context): Boolean = sp(context).getBoolean("dhizuku_tried", false)

    fun setDhizukuTried(context: Context, value: Boolean) =
        sp(context).edit().putBoolean("dhizuku_tried", value).apply()
}
