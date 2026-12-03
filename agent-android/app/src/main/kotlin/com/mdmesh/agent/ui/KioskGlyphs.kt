package com.mdmesh.agent.ui

import androidx.annotation.DrawableRes
import com.mdmesh.agent.R

/**
 * The kiosk tile's own drawn glyphs ([KioskIconTile]) for the everyday apps, by package: Samsung's, Google's and
 * AOSP's, Spotify and WhatsApp. The only place that knows which apps have one; other apps get their themed-icon
 * symbol or their icon.
 */
object KioskGlyphs {

    /** A drawn glyph and the tile colours it goes on. */
    data class Glyph(@DrawableRes val drawable: Int, val tint: KioskIconTile.Tint)

    private val contacts = Glyph(R.drawable.kiosk_glyph_contacts, KioskIconTile.Tint.PINK)
    private val phone = Glyph(R.drawable.kiosk_glyph_phone, KioskIconTile.Tint.MINT)
    private val messages = Glyph(R.drawable.kiosk_glyph_messages, KioskIconTile.Tint.PEACH)
    private val camera = Glyph(R.drawable.kiosk_glyph_camera, KioskIconTile.Tint.LILAC)
    private val gallery = Glyph(R.drawable.kiosk_glyph_gallery, KioskIconTile.Tint.SKY)
    private val music = Glyph(R.drawable.kiosk_glyph_music, KioskIconTile.Tint.MINT)
    private val chatCall = Glyph(R.drawable.kiosk_glyph_chat_call, KioskIconTile.Tint.MINT)
    private val mail = Glyph(R.drawable.kiosk_glyph_mail, KioskIconTile.Tint.SKY)
    private val clock = Glyph(R.drawable.kiosk_glyph_clock, KioskIconTile.Tint.LILAC)
    private val calendar = Glyph(R.drawable.kiosk_glyph_calendar, KioskIconTile.Tint.PINK)
    private val calculator = Glyph(R.drawable.kiosk_glyph_calculator, KioskIconTile.Tint.PEACH)

    val byPackage: Map<String, Glyph> = mapOf(
        "com.samsung.android.app.contacts" to contacts,
        "com.google.android.contacts" to contacts,
        "com.android.contacts" to contacts,
        "com.samsung.android.dialer" to phone,
        "com.google.android.dialer" to phone,
        "com.android.dialer" to phone,
        "com.samsung.android.messaging" to messages,
        "com.google.android.apps.messaging" to messages,
        "com.android.messaging" to messages,
        "com.sec.android.app.camera" to camera,
        "com.google.android.GoogleCamera" to camera,
        "com.android.camera2" to camera,
        "com.sec.android.gallery3d" to gallery,
        "com.google.android.apps.photos" to gallery,
        "com.android.gallery3d" to gallery,
        "com.spotify.music" to music,
        "com.whatsapp" to chatCall,
        "com.samsung.android.email.provider" to mail,
        "com.google.android.gm" to mail,
        "com.android.email" to mail,
        "com.sec.android.app.clockpackage" to clock,
        "com.google.android.deskclock" to clock,
        "com.android.deskclock" to clock,
        "com.samsung.android.calendar" to calendar,
        "com.google.android.calendar" to calendar,
        "com.android.calendar" to calendar,
        "com.sec.android.app.popupcalculator" to calculator,
        "com.google.android.calculator" to calculator,
        "com.android.calculator2" to calculator,
    )
}
