package com.mdmesh.proto

import kotlinx.serialization.Serializable

/**
 * One app's foreground time on one day of the device's own calendar (protocol 1.13): the check-in's `appUsage` lists
 * the last seven days, each a running total sent again on every check-in until the day is over.
 */
@Serializable
data class AppUsageDayDto(
    /** `YYYY-MM-DD`, the device's local calendar. */
    val day: String,
    val packageName: String,
    /** Time in the foreground with the screen on and unlocked. */
    val foregroundSeconds: Long,
)

/** The `device` capability key advertised while the agent can read the phone's usage data. */
const val APP_USAGE_CAPABILITY: String = "appUsage"
