package com.mdmesh.agent.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.mdmesh.agent.installTestPackage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class KioskAppLoaderTest {

    @Test fun `the grid leaves out apps the kiosk can't open and keeps the configured order`() {
        val app: Application = ApplicationProvider.getApplicationContext()
        installTestPackage(app, "com.example.music")
        installTestPackage(app, "com.example.helper", launchable = false)
        installTestPackage(app, "com.example.camera")
        val packages = listOf("com.example.music", "com.example.helper", "com.example.missing", "com.example.camera")
        val shown = runBlocking { KioskAppLoader(app).load(packages) }.map { it.packageName }
        assertEquals(listOf("com.example.music", "com.example.camera"), shown)
    }

    @Test fun `the grid shows each app's icon on a tile`() {
        val app: Application = ApplicationProvider.getApplicationContext()
        installTestPackage(app, "com.example.music")
        val loaded = runBlocking { KioskAppLoader(app).load(listOf("com.example.music")) }.single()
        assertTrue(loaded.icon is KioskIconTile)
    }

    @Test fun `the icon cache key changes with the app's update and the display density`() {
        val base = KioskAppLoader.iconKey("com.example", updated = 1L, densityDpi = 420)
        assertNotEquals(base, KioskAppLoader.iconKey("com.example", updated = 2L, densityDpi = 420))
        assertNotEquals(base, KioskAppLoader.iconKey("com.example", updated = 1L, densityDpi = 480))
        assertNotEquals(base, KioskAppLoader.iconKey("com.other", updated = 1L, densityDpi = 420))
    }

    @Test fun `a package change reloads the grid only when it shows that package`() {
        val grid = KioskScreen.Grid(KioskPalette.DEFAULT, KioskExit.NONE, IconSize.SMALL, listOf("a", "b"), null)
        assertTrue(KioskAppLoader.affects(grid, "a"))
        assertTrue(!KioskAppLoader.affects(grid, "c"))
        assertTrue(!KioskAppLoader.affects(KioskScreen.Idle, "a"))
        assertTrue(!KioskAppLoader.affects(KioskScreen.Hold(KioskPalette.DEFAULT, KioskExit.NONE), "a"))
    }

    @Test fun `the cache is bounded in bytes`() {
        assertTrue(KioskAppLoader.cacheBytes(memoryClassMb = 64) in 1..(64 * 1024 * 1024 / 8))
        assertTrue(KioskAppLoader.cacheBytes(memoryClassMb = 512) <= 16 * 1024 * 1024)
    }
}
