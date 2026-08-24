package top.loafman.GSLauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * 管理员通道：由桌面时钟连点 5 次 + PIN 进入。
 * 提供解除/恢复锁定、临时进入系统设置、修改 PIN 等运维出口。
 */
class AdminActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()
        setContentView(R.layout.activity_admin)

        statusText = findViewById(R.id.statusText)
        renderStatus()

        // 解除固定 + 关闭无障碍守护（管理员维护模式）
        findViewById<Button>(R.id.btnRelease).setOnClickListener {
            Prefs.setPinLockEnabled(this, false)
            try {
                stopLockTask()
            } catch (_: Exception) {
            }
            Prefs.setGuardEnabled(this, false)
            Toast.makeText(this, "已解除固定，守护关闭", Toast.LENGTH_SHORT).show()
            renderStatus()
        }

        // 恢复锁定 + 重开守护
        findViewById<Button>(R.id.btnResume).setOnClickListener {
            Prefs.setPinLockEnabled(this, true)
            Prefs.setGuardEnabled(this, true)
            if (KioskManager.isDeviceOwner(this)) {
                KioskManager.enableAccessibility(this)
                KioskManager.applyLockTaskPolicy(this)
            }
            try {
                startLockTask() // 非 Owner 也进入屏幕固定（灭屏后可自动补锁）
            } catch (_: Exception) {
            }
            Toast.makeText(this, "已恢复锁定守护", Toast.LENGTH_SHORT).show()
            renderStatus()
        }

        findViewById<Button>(R.id.btnAllApps).setOnClickListener {
            Prefs.setPinLockEnabled(this, false)
            Prefs.setGuardEnabled(this, false)
            try {
                stopLockTask()
            } catch (_: Exception) {
            }
            AdminAppsActivity.start(this)
        }

        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            openExternal(Settings.ACTION_SETTINGS)
        }
        findViewById<Button>(R.id.btnHomeSettings).setOnClickListener {
            openExternal(Settings.ACTION_HOME_SETTINGS)
        }

        findViewById<Button>(R.id.btnChangePin).setOnClickListener { showChangePinDialog() }
        findViewById<Button>(R.id.btnClose).setOnClickListener { finish() }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun renderStatus() {
        val owner = KioskManager.isDeviceOwner(this)
        statusText.text = buildString {
            append("DeviceOwner：").append(if (owner) "已激活" else "未激活").append('\n')
            append("无障碍服务：").append(if (isAccessibilityOn()) "运行中" else "未开启").append('\n')
            append("逃逸守护：").append(if (Prefs.guardEnabled(this@AdminActivity)) "开启" else "关闭")
        }
    }

    /** 打开系统界面前临时放行 com.android.settings，避免被守护弹回 */
    private fun openExternal(action: String) {
        Prefs.setLastLaunched(this, "com.android.settings")
        try {
            startActivity(Intent(action))
        } catch (_: Exception) {
            Toast.makeText(this, "无法打开", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showChangePinDialog() {
        val pad = (20 * resources.displayMetrics.density).toInt()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }
        val etNew = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = getString(R.string.pin_new_hint)
        }
        val etConfirm = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = getString(R.string.pin_confirm_hint)
        }
        box.addView(etNew)
        box.addView(etConfirm)

        AlertDialog.Builder(this)
            .setTitle(R.string.change_pin_title)
            .setView(box)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val a = etNew.text.toString()
                val b = etConfirm.text.toString()
                when {
                    a.length < 4 -> Toast.makeText(this, R.string.pin_too_short, Toast.LENGTH_SHORT).show()
                    a != b -> Toast.makeText(this, R.string.pin_mismatch, Toast.LENGTH_SHORT).show()
                    else -> {
                        Prefs.setPin(this, a)
                        Toast.makeText(this, R.string.pin_updated, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun isAccessibilityOn(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val cn = ComponentName(this, KioskAccessibilityService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(cn, ignoreCase = true) }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, AdminActivity::class.java))
        }
    }
}
