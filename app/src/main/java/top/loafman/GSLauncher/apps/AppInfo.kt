package top.loafman.GSLauncher.apps

import android.content.pm.ApplicationInfo

/**
 * 一个可启动的应用条目
 */
data class AppInfo(
    val label: String,
    val packageName: String,
    private val appInfo: ApplicationInfo
) {
    /** 图标按需加载并缓存 */
    var icon: android.graphics.drawable.Drawable? = null

    fun loadIcon(pm: android.content.pm.PackageManager): android.graphics.drawable.Drawable {
        if (icon == null) {
            icon = appInfo.loadIcon(pm)
        }
        return icon!!
    }
}
