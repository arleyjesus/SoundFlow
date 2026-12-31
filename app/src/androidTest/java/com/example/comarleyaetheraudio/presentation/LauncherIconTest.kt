package com.example.comarleyaetheraudio.presentation

import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import com.example.comarleyaetheraudio.presentation.settings.LauncherIcon
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherIconTest {
    @Test fun exactlyOneLaunchTargetAfterEverySwitch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val initial = LauncherIcon.current(context)
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        try {
            LauncherIcon.entries.forEach { icon ->
                icon.select(context)
                assertEquals(icon, LauncherIcon.current(context))
                val target = context.packageManager.queryIntentActivities(intent, 0).single().activityInfo
                assertEquals(context.packageName + ".launcher." + icon.name, target.name)
                assertEquals(context.packageName + ".MainActivity", target.targetActivity)
            }
        } finally { initial.select(context) }
    }
}
