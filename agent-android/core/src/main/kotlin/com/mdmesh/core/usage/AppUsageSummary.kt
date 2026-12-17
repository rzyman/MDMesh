package com.mdmesh.core.usage

import com.mdmesh.proto.AppUsageDayDto

/** One app on the phone's App usage list: its time today and over the whole week. */
data class AppUsageLine(val packageName: String, val todaySeconds: Long, val weekSeconds: Long)

object AppUsageSummary {

    /**
     * Each app of [week] with its time on [today] (`YYYY-MM-DD`) and in all of [week]: the most used today first, then
     * by the week, then by package, so the order is the same on every visit.
     */
    fun perApp(week: List<AppUsageDayDto>, today: String): List<AppUsageLine> =
        week.groupBy { it.packageName }.map { (packageName, days) ->
            AppUsageLine(
                packageName = packageName,
                todaySeconds = days.filter { it.day == today }.sumOf { it.foregroundSeconds },
                weekSeconds = days.sumOf { it.foregroundSeconds },
            )
        }.sortedWith(
            compareByDescending<AppUsageLine> { it.todaySeconds }
                .thenByDescending { it.weekSeconds }
                .thenBy { it.packageName },
        )
}
