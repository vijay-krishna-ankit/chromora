package com.chromora.app.settings

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal fun availableLauncherIcon(selected: Int, available: Set<Int>): Int =
    selected.takeIf { it in available } ?: 0

internal class LauncherIcons(private val context: Context) {
    private val packageManager = context.packageManager
    private fun component(icon: Int) = ComponentName(context, "${context.packageName}.LauncherIcon${if (icon == 0) "Default" else icon}")

    fun ensureLauncherExists() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        @Suppress("DEPRECATION")
        if (packageManager.queryIntentActivities(intent, 0).isEmpty()) {
            packageManager.setComponentEnabledSetting(component(0), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        }
    }

    fun sync(selected: Int): Int {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        @Suppress("DEPRECATION")
        val components = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DISABLED_COMPONENTS)
            .map { ComponentName(context.packageName, it.activityInfo.name) }
            .filter { it.className.startsWith("${context.packageName}.LauncherIcon") }
            .distinct()
        val available = SettingsRepository.appIconChoices.filter { component(it) in components }.toSet()
        check(0 in available) { "Default launcher icon is missing" }
        val chosen = availableLauncherIcon(selected, available)
        val selectedComponent = component(chosen)
        val aliases = components
            .map { it to if (it == selectedComponent) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.setComponentEnabledSettings(aliases.map { (component, state) ->
                PackageManager.ComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            })
        } else {
            // Keep a launchable entry point throughout the non-atomic update.
            packageManager.setComponentEnabledSetting(selectedComponent, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            aliases.filter { it.first != selectedComponent }.forEach { (component, state) ->
                packageManager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            }
        }
        return chosen
    }
}

class PackageUpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val icons = LauncherIcons(context.applicationContext)
        try {
            icons.ensureLauncherExists()
        } catch (e: Exception) {
            Log.e("LauncherIcons", "Could not restore a launcher icon after update", e)
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SettingsRepository(context.applicationContext)
                val selected = repo.settings.first().selectedAppIcon
                val chosen = icons.sync(selected)
                if (chosen != selected || chosen == 0) repo.setSelectedAppIcon(chosen)
            } catch (e: Exception) {
                Log.e("LauncherIcons", "Could not reconcile launcher icon after update", e)
            } finally {
                pending.finish()
            }
        }
    }
}
