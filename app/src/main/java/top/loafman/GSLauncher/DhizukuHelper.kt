package top.loafman.GSLauncher

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import com.rosan.dhizuku.api.Dhizuku
import com.rosan.dhizuku.api.DhizukuRequestPermissionListener
import com.rosan.dhizuku.api.DhizukuUserServiceArgs

/**
 * 通过 Dhizuku（DeviceOwner）获取系统能力的桥接层。
 *
 * 链路：Dhizuku.init → 权限确认/请求 → bindUserService 把 DhizukuAdminService
 * 加载进 Dhizuku 进程 → 以 Owner 身份 setSecureSetting 开启无障碍。
 *
 * 官方 JitPack 构件不可用（上游构建失败），本工程内嵌了官方 MIT 源码
 * （com.rosan.dhizuku 包），故无需外部依赖。
 */
object DhizukuHelper {

    const val PACKAGE = "com.rosan.dhizuku"
    const val API_PERMISSION = "com.rosan.dhizuku.permission.API"

    private val mainHandler = Handler(Looper.getMainLooper())

    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(PACKAGE, 0)
        true
    } catch (_: Exception) {
        false
    }

    fun init(context: Context): Boolean = try {
        Dhizuku.init(context)
    } catch (_: Exception) {
        false
    }

    fun hasPermission(): Boolean = try {
        Dhizuku.isPermissionGranted()
    } catch (_: Exception) {
        false
    }

    /** 请求 Dhizuku 授权（拉起其授权页），result 回调在主线程 */
    fun requestPermission(onResult: (Boolean) -> Unit) {
        try {
            Dhizuku.requestPermission(object : DhizukuRequestPermissionListener() {
                override fun onRequestPermission(result: Int) {
                    mainHandler.post {
                        onResult(result == PackageManager.PERMISSION_GRANTED)
                    }
                }
            })
        } catch (_: Exception) {
            mainHandler.post { onResult(false) }
        }
    }

    /**
     * 完整链路：初始化 → 权限（无则先请求，回调再走绑定）→ 绑定 UserService → 开无障碍。
     * 无论哪一步失败都会回调 false。
     */
    fun enableAccessibility(context: Context, onResult: (Boolean) -> Unit) {
        val ctx = context.applicationContext
        if (!isInstalled(ctx) || !init(ctx)) {
            mainHandler.post { onResult(false) }
            return
        }
        if (!hasPermission()) {
            requestPermission { granted ->
                if (granted) bindAndEnable(ctx, onResult) else mainHandler.post { onResult(false) }
            }
            return
        }
        bindAndEnable(ctx, onResult)
    }

    private fun bindAndEnable(context: Context, onResult: (Boolean) -> Unit) {
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val ok = service?.let { binder ->
                    try {
                        IAdminService.Stub.asInterface(binder).enableAccessibility(
                            Dhizuku.getOwnerComponent().flattenToString(),
                            ComponentName(
                                context,
                                KioskAccessibilityService::class.java
                            ).flattenToString()
                        )
                    } catch (_: Exception) {
                        false
                    }
                } ?: false
                try {
                    context.unbindService(this)
                } catch (_: Exception) {
                }
                mainHandler.post { onResult(ok) }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
            }
        }
        try {
            Dhizuku.bindUserService(
                DhizukuUserServiceArgs(
                    ComponentName(context, DhizukuAdminService::class.java)
                ),
                connection
            )
        } catch (_: Exception) {
            mainHandler.post { onResult(false) }
        }
    }
}
