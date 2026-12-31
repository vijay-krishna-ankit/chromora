package com.chromora.app

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import com.chromora.app.settings.SettingsRepository

/** Runs in a separate process so the old image cache is closed before the app reopens. */
class RestartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val oldPid = intent.getIntExtra(EXTRA_OLD_PID, -1)
        if (oldPid <= 0 || oldPid == Process.myPid()) { finish(); return }
        Process.killProcess(oldPid)
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val handler = Handler(Looper.getMainLooper())
        val deadline = android.os.SystemClock.uptimeMillis() + 3000L
        fun reopenWhenStopped() {
            val stillRunning = activityManager.runningAppProcesses?.any { it.pid == oldPid } == true
            if (stillRunning && android.os.SystemClock.uptimeMillis() < deadline) {
                handler.postDelayed({ reopenWhenStopped() }, 50L)
            } else {
                val selectedIcon = SettingsRepository.appIconChoices.filter { it != 0 }.firstOrNull { icon ->
                    packageManager.getComponentEnabledSetting(ComponentName(this, "$packageName.LauncherIcon$icon")) ==
                        android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                }
                val selectedAlias = selectedIcon?.let { "LauncherIcon$it" } ?: "LauncherIconDefault"
                startActivity(Intent().setComponent(ComponentName(this, "$packageName.$selectedAlias"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                finish()
            }
        }
        reopenWhenStopped()
    }

    companion object { const val EXTRA_OLD_PID = "old_pid" }
}
