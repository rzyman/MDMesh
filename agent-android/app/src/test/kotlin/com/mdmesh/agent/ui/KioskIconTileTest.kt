package com.mdmesh.agent.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KioskIconTileTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val plain get() = BitmapDrawable(
        app.resources,
        Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) },
    )
    private val withSymbol get() =
        AdaptiveIconDrawable(ColorDrawable(Color.BLUE), ColorDrawable(Color.WHITE), ColorDrawable(Color.BLACK))

    private fun tile(pkg: String, icon: android.graphics.drawable.Drawable) =
        KioskIconTile.of(pkg, icon, app.resources) as KioskIconTile

    @Test fun `the outline stands out at 3 to 1 on every tint`() {
        for (tint in KioskIconTile.Tint.entries) {
            assertTrue("$tint start", Contrast.ratio(KioskIconTile.INK, tint.start) >= Contrast.UI_MIN)
            assertTrue("$tint end", Contrast.ratio(KioskIconTile.INK, tint.end) >= Contrast.UI_MIN)
        }
    }

    @Test fun `every drawn glyph loads`() {
        for ((pkg, glyph) in KioskGlyphs.byPackage) {
            assertNotNull(pkg, ResourcesCompat.getDrawable(app.resources, glyph.drawable, null))
        }
    }

    @Test fun `an everyday app gets its drawn glyph and its tint, even with a themed symbol`() {
        val t = tile("com.samsung.android.dialer", withSymbol)
        assertEquals(KioskIconTile.Kind.GLYPH, t.kind)
        assertEquals(KioskGlyphs.byPackage.getValue("com.samsung.android.dialer").tint, t.tint)
    }

    @Test fun `another app with a themed symbol shows the symbol`() {
        assertEquals(KioskIconTile.Kind.SYMBOL, tile("com.example", withSymbol).kind)
    }

    @Test fun `any other icon is shown whole`() {
        val adaptive = AdaptiveIconDrawable(ColorDrawable(Color.BLUE), ColorDrawable(Color.WHITE))
        for (icon in listOf(adaptive, plain)) assertEquals(KioskIconTile.Kind.ICON, tile("com.example", icon).kind)
    }

    @Test fun `apps without a glyph keep their tint and don't all share one`() {
        val packages = (1..20).map { "com.example.app$it" }
        assertEquals(packages.map(KioskIconTile::tintFor), packages.map(KioskIconTile::tintFor))
        assertTrue(packages.map(KioskIconTile::tintFor).toSet().size > 1)
    }

    @Test fun `each grid cell gets its own copy of the tile`() {
        for ((pkg, icon) in listOf("com.samsung.android.dialer" to plain, "com.example" to withSymbol)) {
            val t = tile(pkg, icon)
            val copy = t.constantState!!.newDrawable(app.resources) as KioskIconTile
            assertNotSame(t, copy)
            assertEquals(t.tint, copy.tint)
            assertEquals(t.kind, copy.kind)
        }
    }

    @Test fun `a tile draws at any size`() {
        for (t in listOf(tile("com.sec.android.gallery3d", plain), tile("com.example", withSymbol), tile("x", plain))) {
            for (side in listOf(56, 96, 0)) {
                t.setBounds(0, 0, side, side)
                t.draw(Canvas(Bitmap.createBitmap(maxOf(side, 1), maxOf(side, 1), Bitmap.Config.ARGB_8888)))
            }
        }
    }

    private companion object {
        const val ICON_PX = 48
    }
}
