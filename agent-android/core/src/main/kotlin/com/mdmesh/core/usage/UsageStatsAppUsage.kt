package com.mdmesh.core.usage

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import com.mdmesh.proto.AppUsageDayDto
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads foreground times from the phone's own usage log ([UsageStatsManager.queryEvents]), which Android keeps for
 * about a week or more. Usage access is a special access, not a runtime permission, so the agent doesn't grant it to
 * itself: the user turns it on in Settings, or an admin over adb.
 */
@Singleton
class UsageStatsAppUsage internal constructor(
    private val context: Context,
    private val now: () -> Long,
    private val zone: () -> ZoneId,
) : AppUsageSource {

    @Inject
    constructor(@ApplicationContext context: Context) : this(context, System::currentTimeMillis, ZoneId::systemDefault)

    override fun usageAccessGranted(): Boolean = runCatching {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        // MODE_DEFAULT leaves it to the permission, which some builds grant with the app op.
        if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }.getOrDefault(false)

    override fun foregroundTimeLastWeek(): List<AppUsageDayDto> {
        val usm = context.getSystemService(UsageStatsManager::class.java)?.takeIf { usageAccessGranted() }
            ?: return emptyList()
        val until = now()
        val zone = zone()
        val from = Instant.ofEpochMilli(until).atZone(zone).toLocalDate()
            .minusDays(AppUsageSource.DAYS_REPORTED - 1L).atStartOfDay(zone).toInstant().toEpochMilli()
        val events = runCatching { usm.queryEvents(from, until).toUsageEvents() }.getOrDefault(emptyList())
        return ForegroundTime.perDay(events, from, until, zone).flatMap { (day, byPackage) ->
            byPackage.filterKeys { it != context.packageName }.map { (packageName, ms) ->
                AppUsageDayDto(day.toString(), packageName, ms / MS_PER_SECOND)
            }
        }.filter { it.foregroundSeconds > 0 }
    }

    private fun UsageEvents.toUsageEvents(): List<UsageEvent> {
        val out = mutableListOf<UsageEvent>()
        val event = UsageEvents.Event()
        while (getNextEvent(event)) {
            val kind = kindOf(event.eventType) ?: continue
            out += UsageEvent(event.timeStamp, kind, event.packageName, event.className)
        }
        return out
    }

    // The newer names have the same values as the ones before them; the screen and lock events start at API 28 and a
    // phone below it never sends them.
    @SuppressLint("InlinedApi")
    @Suppress("DEPRECATION")
    private fun kindOf(type: Int): UsageEvent.Kind? = when (type) {
        UsageEvents.Event.MOVE_TO_FOREGROUND -> UsageEvent.Kind.RESUMED
        UsageEvents.Event.MOVE_TO_BACKGROUND -> UsageEvent.Kind.PAUSED
        UsageEvents.Event.SCREEN_NON_INTERACTIVE,
        UsageEvents.Event.KEYGUARD_SHOWN,
        UsageEvents.Event.DEVICE_SHUTDOWN -> UsageEvent.Kind.NOTHING_IN_USE
        else -> null
    }

    private companion object {
        const val MS_PER_SECOND = 1000L
    }
}
