package com.mdmesh.core.usage

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** What the counting needs from one `UsageEvents.Event`. */
data class UsageEvent(
    val timeMs: Long,
    val kind: Kind,
    val packageName: String? = null,
    val className: String? = null,
) {
    enum class Kind {
        /** An activity came to the foreground (`ACTIVITY_RESUMED`, `MOVE_TO_FOREGROUND` before API 29). */
        RESUMED,

        /** An activity left the foreground (`ACTIVITY_PAUSED`, `MOVE_TO_BACKGROUND` before API 29). */
        PAUSED,

        /** The screen went off, the lock screen came up, or the phone shut down: nothing is in use from here. */
        NOTHING_IN_USE,
    }
}

/**
 * Foreground time per package and day, counted from activity events: an activity counts from its RESUMED to its PAUSED,
 * or to the next activity's RESUMED, or to [UsageEvent.Kind.NOTHING_IN_USE]. Activities are told apart by class too,
 * so moving between two screens of one app, whose PAUSED may come after the next RESUMED, keeps counting.
 */
object ForegroundTime {

    /**
     * Milliseconds per day of [zone]'s calendar and package, within [from]..[until]. An activity still open at
     * [until] counts up to it; one whose first event is its PAUSED was in front when the window began, and counts from
     * [from]. A session across midnight is split between the two days.
     */
    fun perDay(
        events: List<UsageEvent>,
        from: Long,
        until: Long,
        zone: ZoneId,
    ): Map<LocalDate, Map<String, Long>> {
        val totals = DayTotals(from, until, zone)
        val credit = totals::add
        var inFront: InFront? = null
        var anyForegroundEventSeen = false
        for (e in events.sortedBy { it.timeMs }) {
            val packageName = e.packageName
            when (e.kind) {
                UsageEvent.Kind.RESUMED -> {
                    inFront?.let { credit(it.packageName, it.since, e.timeMs) }
                    inFront = packageName?.let { InFront(it, e.className, e.timeMs) }
                }
                UsageEvent.Kind.PAUSED -> {
                    val front = inFront
                    if (front != null && front.isActivityOf(e)) {
                        credit(front.packageName, front.since, e.timeMs)
                        inFront = null
                    } else if (!anyForegroundEventSeen && packageName != null) {
                        credit(packageName, from, e.timeMs)
                    }
                }
                UsageEvent.Kind.NOTHING_IN_USE -> {
                    inFront?.let { credit(it.packageName, it.since, e.timeMs) }
                    inFront = null
                }
            }
            anyForegroundEventSeen = true
        }
        inFront?.let { credit(it.packageName, it.since, until) }
        return totals.byDay
    }

    /** Time per day and package, kept within from..until and split at each midnight of [zone]. */
    private class DayTotals(private val from: Long, private val until: Long, private val zone: ZoneId) {
        val byDay = sortedMapOf<LocalDate, MutableMap<String, Long>>()

        fun add(packageName: String, start: Long, end: Long) {
            var s = maxOf(start, from)
            val e = minOf(end, until)
            while (s < e) {
                val day = Instant.ofEpochMilli(s).atZone(zone).toLocalDate()
                val dayEnd = minOf(e, day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
                byDay.getOrPut(day) { mutableMapOf() }.merge(packageName, dayEnd - s, Long::plus)
                s = dayEnd
            }
        }
    }

    private data class InFront(val packageName: String, val className: String?, val since: Long) {
        fun isActivityOf(e: UsageEvent) = packageName == e.packageName && className == e.className
    }
}
