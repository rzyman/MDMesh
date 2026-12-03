package com.mdmesh.agent.stress

import android.media.AudioManager
import com.mdmesh.agent.R
import com.mdmesh.proto.KioskFeaturesDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** The grid's ringer switch: sound → vibrate → silent → sound, following changes made elsewhere. */
class KioskRingerSwitchTest : KioskHarness() {

    private val audio get() = app.getSystemService(AudioManager::class.java)

    private fun switch(label: Int) = byDescription(decor, s(label))

    @Test fun tapsMoveThroughSoundVibrateSilent() {
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        launch(grid)
        val steps = listOf(
            R.string.kiosk_ringer_sound to AudioManager.RINGER_MODE_VIBRATE,
            R.string.kiosk_ringer_vibrate to AudioManager.RINGER_MODE_SILENT,
            R.string.kiosk_ringer_silent to AudioManager.RINGER_MODE_NORMAL,
        )
        for ((shown, after) in steps) {
            val button = found(switch(shown))
            button.performClick()
            settle()
            assertEquals(after, audio.ringerMode)
        }
        found(switch(R.string.kiosk_ringer_sound))
    }

    @Test fun followsARingerChangedWhileTheLauncherWasCovered() {
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        launch(grid)
        coverAndReturn { audio.ringerMode = AudioManager.RINGER_MODE_SILENT }
        found(switch(R.string.kiosk_ringer_silent))
    }

    @Test fun noSwitchWhileTheKioskLocksTheVolume() {
        launch(grid.copy(features = KioskFeaturesDto(lockVolume = true)))
        val labels = listOf(R.string.kiosk_ringer_sound, R.string.kiosk_ringer_vibrate, R.string.kiosk_ringer_silent)
        for (label in labels) assertNull(switch(label))
    }

    private fun <T> found(v: T?): T = v.also { assertNotNull("ringer switch", it) }!!
}
