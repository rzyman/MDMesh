package com.mdmesh.agent

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.mdmesh.agent.ui.RingerMode

/**
 * Sets the phone's ringer from the kiosk grid. Silent needs Do Not Disturb access, which Android gives the Device
 * Owner; a mode the device refuses (no access, no vibrator) is skipped, so a tap always moves somewhere.
 */
class KioskRinger(context: Context) {

    private val audio = context.getSystemService(AudioManager::class.java)

    fun current(): RingerMode = RingerMode.of(audio.ringerMode)

    /** Moves to the next mode the device takes; returns the mode now set. */
    fun advance(): RingerMode {
        var next = current().next()
        repeat(RingerMode.entries.size - 1) {
            if (set(next)) return next
            next = next.next()
        }
        return current()
    }

    private fun set(mode: RingerMode): Boolean =
        runCatching { audio.ringerMode = mode.audio }
            .onFailure { Log.w(TAG, "ringer mode $mode refused", it) }
            .isSuccess && current() == mode

    private companion object {
        const val TAG = "KioskRinger"
    }
}
