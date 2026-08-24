package top.loafman.GSLauncher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * 智牛英语学习机的 HOME 仅提供智牛英语入口。
 */
object AppLoader {

    const val ZHINIU_ENGLISH_PACKAGE = "com.gszx.smartword.phone"

    fun load(context: Context): List<AppInfo> {
        return loadLaunchableApps(context)
            .filter { it.packageName == ZHINIU_ENGLISH_PACKAGE }
    }

    fun loadAll(context: Context): List<AppInfo> =
        loadLaunchableApps(context).sortedBy { it.label.lowercase() }

    private fun loadLaunchableApps(context: Context): List<AppInfo> {
        val pm: PackageManager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val selfPackage = context.packageName

        return pm.queryIntentActivities(intent, 0)
            .asSequence()
            .filter { it.activityInfo?.applicationInfo != null }
            .map { resolveInfo ->
                AppInfo(
                    label = resolveInfo.loadLabel(pm).toString(),
                    packageName = resolveInfo.activityInfo.packageName,
                    appInfo = resolveInfo.activityInfo.applicationInfo
                )
            }
            .filter { it.packageName != selfPackage }
            .toList()
    }
}
