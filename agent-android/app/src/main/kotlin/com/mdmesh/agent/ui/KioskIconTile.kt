package com.mdmesh.agent.ui

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A kiosk grid icon as a sticker-like tile: a rounded square with a dark outline and a white rim, a gradient between
 * two pastels, the app's symbol in white with a dark outline, and a small heart. The symbol is a drawn glyph for the
 * everyday apps ([KioskGlyphs]), else the app's themed-icon symbol (Android 13+), else its whole icon, smaller. It
 * draws in any bounds, so one tile serves every icon size; [KioskAppLoader] makes it once per app, off the main thread.
 */
class KioskIconTile private constructor(
    val tint: Tint,
    val kind: Kind,
    /** What the tile shows; the icon cache counts its bytes. */
    internal val content: Drawable,
    /** For a [Kind.SYMBOL]: the same symbol in the outline colour, drawn around it. */
    private val outline: Drawable?,
    private val density: Float,
) : Drawable() {

    /** The tile's colours (`0xAARRGGBB`): its gradient, top left to bottom right, and its heart. */
    enum class Tint(val start: Int, val end: Int, val heart: Int) {
        PINK(0xFFFAD3E3.toInt(), 0xFFE9CDF1.toInt(), 0xFFE2558F.toInt()),
        MINT(0xFFCDEFE2.toInt(), 0xFFC9E0F3.toInt(), 0xFF4F86DB.toInt()),
        LILAC(0xFFDDD2F6.toInt(), 0xFFF4CDE4.toInt(), 0xFFE2558F.toInt()),
        PEACH(0xFFFCE1D2.toInt(), 0xFFF5CDE1.toInt(), 0xFFE2558F.toInt()),
        SKY(0xFFD1E5F8.toInt(), 0xFFD6EFE2.toInt(), 0xFF4F86DB.toInt()),
    }

    /** What the tile shows: a drawn glyph, the app's themed-icon symbol, or its whole icon. */
    enum class Kind { GLYPH, SYMBOL, ICON }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = stroke(RIM, RIM_DP)
    private val edgePaint = stroke(INK, EDGE_DP)
    private val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint.heart }
    private val heartEdgePaint = stroke(RIM, HEART_EDGE_DP)
    private val tile = RectF()
    private val rim = RectF()
    private val edge = RectF()
    private val clip = Path()
    private val heart = Path()
    private var radius = 0f
    private var outlinePx = 0f

    init {
        if (kind == Kind.SYMBOL) {
            content.setTint(RIM)
            outline?.setTint(INK)
        }
    }

    private fun stroke(colour: Int, widthDp: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = widthDp * density
        color = colour
    }

    override fun onBoundsChange(bounds: Rect) {
        val side = minOf(bounds.width(), bounds.height()).toFloat()
        tile.set(0f, 0f, side, side)
        tile.offset(bounds.exactCenterX() - side / 2, bounds.exactCenterY() - side / 2)
        radius = side * RADIUS
        val e = edgePaint.strokeWidth
        edge.set(tile)
        edge.inset(e / 2, e / 2)
        rim.set(tile)
        rim.inset(e + rimPaint.strokeWidth / 2, e + rimPaint.strokeWidth / 2)
        fillPaint.shader =
            LinearGradient(tile.left, tile.top, tile.right, tile.bottom, tint.start, tint.end, Shader.TileMode.CLAMP)
        clip.reset()
        clip.addRoundRect(tile, radius, radius, Path.Direction.CW)
        val scale = when (kind) {
            Kind.GLYPH -> GLYPH_SCALE
            Kind.SYMBOL -> SYMBOL_SCALE // its layer is 108 units with the symbol in the middle 48
            Kind.ICON -> ICON_SCALE
        }
        val inner = (side * scale / 2).roundToInt()
        val x = bounds.exactCenterX().roundToInt()
        val y = bounds.exactCenterY().roundToInt()
        content.setBounds(x - inner, y - inner, x + inner, y + inner)
        outline?.bounds = content.bounds
        outlinePx = side * OUTLINE
        heart.set(HEART)
        heart.transform(
            Matrix().apply {
                setScale(side * HEART_SIZE, side * HEART_SIZE)
                postTranslate(tile.left + side * HEART_X, tile.top + side * HEART_Y)
            },
        )
    }

    override fun draw(canvas: Canvas) {
        canvas.drawRoundRect(tile, radius, radius, fillPaint)
        canvas.save()
        canvas.clipPath(clip)
        outline?.let { drawAround(canvas, it) }
        content.draw(canvas)
        canvas.drawPath(heart, heartPaint)
        canvas.drawPath(heart, heartEdgePaint)
        canvas.restore()
        val e = edgePaint.strokeWidth
        val rimRadius = radius - e - rimPaint.strokeWidth / 2
        canvas.drawRoundRect(rim, rimRadius, rimRadius, rimPaint)
        canvas.drawRoundRect(edge, radius - e / 2, radius - e / 2, edgePaint)
    }

    /** [outline] moved a little in eight directions: a dark line around the white symbol drawn over it. */
    private fun drawAround(canvas: Canvas, outline: Drawable) {
        for (i in 0 until DIRECTIONS) {
            val a = i * Math.PI * 2 / DIRECTIONS
            canvas.save()
            canvas.translate((cos(a) * outlinePx).toFloat(), (sin(a) * outlinePx).toFloat())
            outline.draw(canvas)
            canvas.restore()
        }
    }

    // No size of its own: the icon's view sets the bounds to its own size, never a scale that would thicken the lines.
    override fun getIntrinsicWidth(): Int = -1

    override fun getIntrinsicHeight(): Int = -1

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    /** A copy per grid cell ([KioskViews.bindAppCell]); none when the content can't be copied. */
    override fun getConstantState(): ConstantState? {
        val c = content.constantState
        val o = outline?.constantState
        return if (c == null || (outline != null && o == null)) null else State(tint, kind, c, o, density)
    }

    private class State(
        val tint: Tint,
        val kind: Kind,
        val content: ConstantState,
        val outline: ConstantState?,
        val density: Float,
    ) : ConstantState() {
        override fun newDrawable(): Drawable = newDrawable(null)
        override fun newDrawable(res: Resources?): Drawable = KioskIconTile(
            tint, kind, content.newDrawable(res).mutate(), outline?.newDrawable(res)?.mutate(), density,
        )
        override fun getChangingConfigurations(): Int = content.changingConfigurations
    }

    companion object {
        /** [pkg]'s [icon] on its tile, or [icon] itself if the tile can't be made: an app never loses its icon. */
        fun of(pkg: String, icon: Drawable, res: Resources): Drawable = runCatching {
            val density = res.displayMetrics.density
            val glyph = KioskGlyphs.byPackage[pkg]
            val symbol = symbolOf(icon)?.constantState
            when {
                glyph != null -> KioskIconTile(
                    glyph.tint, Kind.GLYPH, checkNotNull(ResourcesCompat.getDrawable(res, glyph.drawable, null)),
                    null, density,
                )
                symbol != null -> KioskIconTile(
                    tintFor(pkg), Kind.SYMBOL, symbol.newDrawable(res).mutate(), symbol.newDrawable(res).mutate(),
                    density,
                )
                else -> KioskIconTile(tintFor(pkg), Kind.ICON, icon, null, density)
            }
        }.getOrDefault(icon)

        /** A tint of its own for an app without a glyph: the same on every device and every start. */
        fun tintFor(pkg: String): Tint = Tint.entries[Math.floorMod(pkg.hashCode(), Tint.entries.size)]

        /** The themed-icon symbol (the adaptive icon's monochrome layer), Android 13+. */
        private fun symbolOf(icon: Drawable): Drawable? = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> null
            else -> (icon as? AdaptiveIconDrawable)?.monochrome
        }

        /** The glyphs' and the tile's outline. */
        const val INK = 0xFF3B3442.toInt()
        private const val RIM = 0xFFFFFFFF.toInt()

        /** A heart in a unit square. */
        private val HEART = Path().apply {
            moveTo(0.5f, 0.92f)
            cubicTo(0.12f, 0.64f, 0f, 0.44f, 0f, 0.29f)
            cubicTo(0f, 0.12f, 0.13f, 0f, 0.28f, 0f)
            cubicTo(0.38f, 0f, 0.46f, 0.05f, 0.5f, 0.14f)
            cubicTo(0.54f, 0.05f, 0.62f, 0f, 0.72f, 0f)
            cubicTo(0.87f, 0f, 1f, 0.12f, 1f, 0.29f)
            cubicTo(1f, 0.44f, 0.88f, 0.64f, 0.5f, 0.92f)
            close()
        }

        private const val RADIUS = 0.3f
        private const val GLYPH_SCALE = 0.62f
        private const val SYMBOL_SCALE = 1.15f
        private const val ICON_SCALE = 0.62f
        private const val OUTLINE = 0.018f
        private const val DIRECTIONS = 8
        private const val EDGE_DP = 1.2f
        private const val RIM_DP = 2f
        private const val HEART_EDGE_DP = 1f
        private const val HEART_SIZE = 0.17f
        private const val HEART_X = 0.68f
        private const val HEART_Y = 0.6f
    }
}
