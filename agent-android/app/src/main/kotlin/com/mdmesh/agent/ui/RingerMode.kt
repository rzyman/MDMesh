package com.mdmesh.agent.ui

import android.media.AudioManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.mdmesh.agent.R

/** The kiosk's ringer switch, in the order a tap moves through: sound, vibrate, silent, then sound again. */
enum class RingerMode(val audio: Int, @DrawableRes val icon: Int, @StringRes val label: Int) {
    SOUND(AudioManager.RINGER_MODE_NORMAL, R.drawable.ic_v2_bell, R.string.kiosk_ringer_sound),
    VIBRATE(AudioManager.RINGER_MODE_VIBRATE, R.drawable.ic_v2_vibrate, R.string.kiosk_ringer_vibrate),
    SILENT(AudioManager.RINGER_MODE_SILENT, R.drawable.ic_v2_bell_off, R.string.kiosk_ringer_silent),
    ;

    fun next(): RingerMode = entries[(ordinal + 1) % entries.size]

    companion object {
        /** An [AudioManager] ringer mode; anything unknown reads as sound. */
        fun of(audio: Int): RingerMode = entries.firstOrNull { it.audio == audio } ?: SOUND
    }
}
