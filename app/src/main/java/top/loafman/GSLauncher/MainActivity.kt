package top.loafman.GSLauncher

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.PointF
import android.graphics.RectF
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import top.loafman.GSLauncher.apps.AppLoader

class MainActivity : AppCompatActivity() {

    private lateinit var artwork: ImageView

    // 点击区域使用原图坐标，ImageView 缩放后仍能精确对应画面。
    private val learningRegion = RectF(121f, 363f, 1_955f, 1_155f)
    private val settingsRegion = RectF(1_611f, 0f, 2_132f, 263f)
    private val hiddenAdminRegion = RectF(140f, 65f, 1_024f, 335f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.navigationBarColor = Color.BLACK
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        hideSystemBars()
        setContentView(R.layout.activity_main)

        artwork = findViewById(R.id.homeArtwork)
        configureArtworkGestures()

        if (KioskManager.isDeviceOwner(this)) {
            KioskManager.enableAccessibility(this)
            KioskManager.applyLockTaskPolicy(this)
            startLockTask()
        }
        Prefs.setGuardEnabled(this, true)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun configureArtworkGestures() {
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                val point = imagePoint(e.x, e.y) ?: return true
                when {
                    learningRegion.contains(point.x, point.y) -> launchLearningApp()
                    settingsRegion.contains(point.x, point.y) -> openWifiSettings()
                }
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                val point = imagePoint(e.x, e.y) ?: return
                if (hiddenAdminRegion.contains(point.x, point.y)) showPinDialog()
            }
        })

        artwork.setOnTouchListener { _, event -> detector.onTouchEvent(event) }
    }

    private fun imagePoint(viewX: Float, viewY: Float): PointF? {
        if (artwork.drawable == null) return null
        val inverse = Matrix()
        if (!artwork.imageMatrix.invert(inverse)) return null
        val values = floatArrayOf(viewX, viewY)
        inverse.mapPoints(values)
        return PointF(values[0], values[1])
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        Prefs.setLastLaunched(this, null)
        if (Prefs.pinLockEnabled(this)) reapplyLockTask()
    }

    private fun reapplyLockTask() {
        if (KioskManager.isDeviceOwner(this)) return
        try {
            val manager = getSystemService(android.app.ActivityManager::class.java)
            if (manager.lockTaskModeState == android.app.ActivityManager.LOCK_TASK_MODE_NONE) {
                startLockTask()
            }
        } catch (_: Exception) {
        }
    }

    private fun launchLearningApp() {
        val packageName = AppLoader.ZHINIU_ENGLISH_PACKAGE
        try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            if (intent == null) {
                Toast.makeText(this, R.string.app_not_found, Toast.LENGTH_SHORT).show()
                return
            }
            Prefs.setLastLaunched(this, packageName)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.app_not_found, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openWifiSettings() {
        Prefs.setLastLaunched(this, "com.android.settings")
        try {
            startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "无法打开", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
            show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    @Deprecated("Deprecated in Java")
    @SuppressLint("MissingSuperCall")
    override fun onBackPressed() = Unit

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_APP_SWITCH) return true
        return super.onKeyDown(keyCode, event)
    }

    private fun showPinDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = getString(R.string.pin_hint)
        }
        val pad = (16 * resources.displayMetrics.density).toInt()
        val wrap = FrameLayout(this).apply {
            setPadding(pad, pad / 2, pad, 0)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.admin_title)
            .setView(wrap)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                if (input.text.toString() == Prefs.pin(this)) {
                    AdminActivity.start(this)
                } else {
                    Toast.makeText(this, R.string.pin_wrong, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
