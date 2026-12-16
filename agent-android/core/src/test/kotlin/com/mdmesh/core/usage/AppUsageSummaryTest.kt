package com.mdmesh.core.usage

import com.mdmesh.proto.AppUsageDayDto
import org.junit.Assert.assertEquals
import org.junit.Test

class AppUsageSummaryTest {

    @Test
    fun `adds up today and the week per app, most used today first`() {
        val week = listOf(
            AppUsageDayDto("2026-12-15", "com.whatsapp", 3_600),
            AppUsageDayDto("2026-12-16", "com.whatsapp", 600),
            AppUsageDayDto("2026-12-16", "org.mozilla.firefox", 1_200),
            AppUsageDayDto("2026-12-14", "com.android.camera2", 7_200),
            AppUsageDayDto("2026-12-13", "com.android.chrome", 7_200),
        )

        assertEquals(
            listOf(
                AppUsageLine("org.mozilla.firefox", 1_200, 1_200),
                AppUsageLine("com.whatsapp", 600, 4_200),
                AppUsageLine("com.android.camera2", 0, 7_200),
                AppUsageLine("com.android.chrome", 0, 7_200),
            ),
            AppUsageSummary.perApp(week, today = "2026-12-16"),
        )
    }
}
