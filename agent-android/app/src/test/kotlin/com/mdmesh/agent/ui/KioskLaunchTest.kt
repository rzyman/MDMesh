package com.mdmesh.agent.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.mdmesh.agent.addLeanbackEntry
import com.mdmesh.agent.installTestPackage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class KioskLaunchTest {

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test fun `an app with a launcher entry opens from the kiosk`() {
        installTestPackage(app, "com.example.app")
        assertTrue(KioskLaunch.opensFromKiosk(app.packageManager, "com.example.app"))
    }

    @Test fun `an app with only a Leanback entry opens from the kiosk`() {
        installTestPackage(app, "com.example.tv", launchable = false)
        addLeanbackEntry(app, "com.example.tv")
        assertTrue(KioskLaunch.opensFromKiosk(app.packageManager, "com.example.tv"))
    }

    @Test fun `a helper app with neither entry does not open from the kiosk`() {
        installTestPackage(app, "com.example.helper", launchable = false)
        assertFalse(KioskLaunch.opensFromKiosk(app.packageManager, "com.example.helper"))
    }

    @Test fun `a missing app does not open from the kiosk`() {
        assertFalse(KioskLaunch.opensFromKiosk(app.packageManager, "com.example.missing"))
    }
}
