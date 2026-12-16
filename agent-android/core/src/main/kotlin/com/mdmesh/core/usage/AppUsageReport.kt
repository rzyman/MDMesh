package com.mdmesh.core.usage

import android.os.SystemClock
import com.mdmesh.proto.AppUsageDayDto
import javax.inject.Inject

/**
 * What a check-in sends of the phone's app usage: the whole last week, at most every [RESEND_AFTER_MS]. A phone in
 * front checks in every few seconds, and the week is read from the usage log and sent in full each time.
 */
class AppUsageReport internal constructor(
    private val source: AppUsageSource,
    private val elapsedMs: () -> Long,
) {
    @Inject
    constructor(source: AppUsageSource) : this(source, SystemClock::elapsedRealtime)

    private var deliveredAt: Long? = null

    /** The week for this check-in, or null: no usage access, nothing used, or one was delivered too recently. */
    fun weekDueForCheckIn(): List<AppUsageDayDto>? {
        val last = deliveredAt
        if (last != null && elapsedMs() - last < RESEND_AFTER_MS) return null
        return source.foregroundTimeLastWeek().takeIf { it.isNotEmpty() }
    }

    /** The server took the check-in that carried [weekDueForCheckIn]'s week. */
    fun markDelivered() {
        deliveredAt = elapsedMs()
    }

    companion object {
        const val RESEND_AFTER_MS: Long = 15 * 60 * 1000L

        /** For callers without usage data: never sends any. */
        fun none(): AppUsageReport = AppUsageReport(AppUsageSource.NONE) { 0L }
    }
}
