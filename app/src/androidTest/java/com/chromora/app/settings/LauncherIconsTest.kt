package com.chromora.app.settings

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherIconsTest {
    @Test fun restoresDefaultForMissingSelectionAndMissingLauncher() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        @Suppress("DEPRECATION")
        val components = pm.queryIntentActivities(intent, PackageManager.MATCH_DISABLED_COMPONENTS)
            .map { ComponentName(context.packageName, it.activityInfo.name) }
            .filter { it.className.startsWith("${context.packageName}.LauncherIcon") }
        val original = components.associateWith(pm::getComponentEnabledSetting)
        val default = ComponentName(context, "${context.packageName}.LauncherIconDefault")
        val icons = LauncherIcons(context)
        try {
            assertEquals(0, icons.sync(999))
            assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, pm.getComponentEnabledSetting(default))
            components.forEach { pm.setComponentEnabledSetting(it, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP) }
            @Suppress("DEPRECATION")
            assertTrue(pm.queryIntentActivities(intent, 0).isEmpty())
            icons.ensureLauncherExists()
            assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, pm.getComponentEnabledSetting(default))
        } finally {
            original.forEach { (component, state) ->
                pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
