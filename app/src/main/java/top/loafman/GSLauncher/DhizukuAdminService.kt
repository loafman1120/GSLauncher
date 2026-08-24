package top.loafman.GSLauncher

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.provider.Settings

/**
 * 运行在 Dhizuku（DeviceOwner）进程内的 UserService。
 * 由 Dhizuku 的 IUserServiceManager 反射实例化（构造器必须接收 Context），
 * 因此这里的 DevicePolicyManager 调用以 Owner 身份执行。
 */
class DhizukuAdminService(private val context: Context) : IAdminService.Stub() {

    override fun enableAccessibility(ownerComponent: String?, serviceComponent: String?): Boolean {
        if (ownerComponent.isNullOrEmpty() || serviceComponent.isNullOrEmpty()) return false
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val owner = ComponentName.unflattenFromString(ownerComponent) ?: return false
            dpm.setSecureSetting(
                owner,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                serviceComponent
            )
            dpm.setSecureSetting(owner, Settings.Secure.ACCESSIBILITY_ENABLED, "1")
            true
        } catch (e: Exception) {
            false
        }
    }
}
