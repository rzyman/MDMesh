package com.mdmesh.core.usage

import com.mdmesh.core.usage.UsageEvent.Kind.NOTHING_IN_USE
import com.mdmesh.core.usage.UsageEvent.Kind.PAUSED
import com.mdmesh.core.usage.UsageEvent.Kind.RESUMED
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ForegroundTimeTest {

    private val zone = ZoneId.of("Europe/Warsaw")
    private val day = LocalDate.of(2026, 12, 16)
    private val midnight = day.atStartOfDay(zone).toInstant().toEpochMilli()
    private val min = 60_000L

    /** [minutes] after midnight of [day]. */
    private fun at(minutes: Long) = midnight + minutes * min

    private fun resumed(minutes: Long, pkg: String, cls: String = "$pkg.Main") =
        UsageEvent(at(minutes), RESUMED, pkg, cls)

    private fun paused(minutes: Long, pkg: String, cls: String = "$pkg.Main") =
        UsageEvent(at(minutes), PAUSED, pkg, cls)
    private fun nothingInUse(minutes: Long) = UsageEvent(at(minutes), NOTHING_IN_USE)

    /** Minutes per package on [day], counted over the whole day up to [until]. */
    private fun minutesOn(events: List<UsageEvent>, until: Long = at(24 * 60), from: Long = midnight) =
        ForegroundTime.perDay(events, from, until, zone)[day].orEmpty().mapValues { it.value / min }

    @Test
    fun `an app counts from coming to the front to leaving it`() {
        val events = listOf(resumed(60, "com.whatsapp"), paused(75, "com.whatsapp"), resumed(80, "org.mozilla.firefox"),
            paused(82, "org.mozilla.firefox"), resumed(90, "com.whatsapp"), paused(95, "com.whatsapp"))
        assertEquals(mapOf("com.whatsapp" to 20L, "org.mozilla.firefox" to 2L), minutesOn(events))
    }

    @Test
    fun `the screen going off or locking stops the count without a pause`() {
        val events = listOf(resumed(60, "com.whatsapp"), nothingInUse(70), paused(130, "com.whatsapp"),
            resumed(131, "com.whatsapp"), paused(133, "com.whatsapp"))
        assertEquals(mapOf("com.whatsapp" to 12L), minutesOn(events))
    }

    @Test
    fun `moving between two screens of one app keeps counting whatever order their events come in`() {
        val events = listOf(resumed(60, "com.whatsapp", "Chats"), resumed(70, "com.whatsapp", "Chat"),
            paused(70, "com.whatsapp", "Chats"), paused(90, "com.whatsapp", "Chat"))
        assertEquals(mapOf("com.whatsapp" to 30L), minutesOn(events))
    }

    @Test
    fun `an app in front when the window began counts from its start, one still in front up to now`() {
        val events = listOf(paused(15, "com.whatsapp"), resumed(100, "org.mozilla.firefox"))
        assertEquals(mapOf("com.whatsapp" to 15L, "org.mozilla.firefox" to 20L), minutesOn(events, until = at(120)))
    }

    @Test
    fun `a session across midnight is split between the two days`() {
        val events = listOf(resumed(-30, "com.whatsapp"), paused(10, "com.whatsapp"))
        val perDay = ForegroundTime.perDay(events, at(-24 * 60), at(24 * 60), zone)
        assertEquals(30L, perDay.getValue(day.minusDays(1)).getValue("com.whatsapp") / min)
        assertEquals(10L, perDay.getValue(day).getValue("com.whatsapp") / min)
    }

    @Test
    fun `a pause of an app not in front counts nothing once anything has happened`() {
        val events = listOf(resumed(60, "com.whatsapp"), paused(65, "org.mozilla.firefox"), paused(70, "com.whatsapp"))
        assertEquals(mapOf("com.whatsapp" to 10L), minutesOn(events))
    }
}
