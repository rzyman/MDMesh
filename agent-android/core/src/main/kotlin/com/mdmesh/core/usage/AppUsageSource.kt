package com.mdmesh.core.usage

import com.mdmesh.proto.AppUsageDayDto

/** The phone's app foreground times, as far as the agent may read them. Keeps :core sync Android-free. */
interface AppUsageSource {

    /** The phone gave the agent usage access (Settings > Usage access, or `appops set … GET_USAGE_STATS allow`). */
    fun usageAccessGranted(): Boolean

    /**
     * Each app's foreground time per day, the last [DAYS_REPORTED] days of the phone's calendar, today included; the
     * agent's own screens left out. Empty without usage access.
     */
    fun foregroundTimeLastWeek(): List<AppUsageDayDto>

    companion object {
        /** Today and the six days before it: what a check-in sends and the phone's list shows. */
        const val DAYS_REPORTED = 7

        /** A phone that never shares its usage: what tests and non-Android callers get. */
        val NONE: AppUsageSource = object : AppUsageSource {
            override fun usageAccessGranted() = false
            override fun foregroundTimeLastWeek() = emptyList<AppUsageDayDto>()
        }
    }
}
