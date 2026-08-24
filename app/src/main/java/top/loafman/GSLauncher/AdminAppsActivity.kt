package top.loafman.GSLauncher

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.GridView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import top.loafman.GSLauncher.apps.AppAdapter
import top.loafman.GSLauncher.apps.AppLoader

class AdminAppsActivity : AppCompatActivity() {

    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()
        setContentView(R.layout.activity_admin_apps)

        adapter = AppAdapter(this)
        findViewById<GridView>(R.id.adminAppsGrid).apply {
            adapter = this@AdminAppsActivity.adapter
            setOnItemClickListener { _, _, position, _ ->
                launchApp(this@AdminAppsActivity.adapter.getItem(position).packageName)
            }
        }
        findViewById<Button>(R.id.btnBackToAdmin).setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        adapter.submit(AppLoader.loadAll(this))
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun launchApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(this, R.string.app_not_found, Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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
            context.startActivity(Intent(context, AdminAppsActivity::class.java))
        }
    }
}
