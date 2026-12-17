package com.mdmesh.agent.stress

import android.app.AppOpsManager
import android.os.Process
import com.mdmesh.agent.AppUsageActivity
import com.mdmesh.agent.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** The grid's App usage button: there while the phone gives the agent usage access, and opening the list. */
class KioskAppUsageButtonTest : KioskHarness() {

    private fun usageAccess(mode: Int) {
        val appOps = app.getSystemService(AppOpsManager::class.java)
        shadowOf(appOps).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, mode)
    }

    private fun button() = byDescription(decor, s(R.string.kiosk_app_usage))

    @Test fun opensTheListInTheKiosksColours() {
        usageAccess(AppOpsManager.MODE_ALLOWED)
        launch(grid)
        drainStarts()

        val button = button()
        assertNotNull("App usage button", button)
        button!!.performClick()

        val opened = drainStarts().single()
        assertEquals(AppUsageActivity::class.java.name, opened.component?.className)
        assertEquals(true, opened.hasExtra("background"))
    }

    @Test fun noButtonWithoutUsageAccess() {
        usageAccess(AppOpsManager.MODE_IGNORED)
        launch(grid)
        assertNull(button())
    }

    @Test fun appearsWhenAccessIsGrantedWhileTheLauncherWasCovered() {
        usageAccess(AppOpsManager.MODE_IGNORED)
        launch(grid)
        coverAndReturn { usageAccess(AppOpsManager.MODE_ALLOWED) }
        assertNotNull(button())
    }
}
