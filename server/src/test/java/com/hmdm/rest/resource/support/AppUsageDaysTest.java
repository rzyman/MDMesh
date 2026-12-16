/*
 * Copyright (C) 2026 the MDMesh contributors. Licensed under the Apache License, Version 2.0.
 */
package com.hmdm.rest.resource.support;

import com.hmdm.persistence.domain.DeviceAppUsage;
import com.hmdm.rest.json.agent.AgentAppUsageDay;
import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AppUsageDaysTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    public static AgentAppUsageDay usage(String day, String packageName, Long seconds) {
        AgentAppUsageDay u = new AgentAppUsageDay();
        u.setDay(day);
        u.setPackageName(packageName);
        u.setForegroundSeconds(seconds);
        return u;
    }

    private static boolean storable(AgentAppUsageDay u) {
        return AppUsageDays.storable(u, TODAY);
    }

    @Test
    public void keepsNinetyDaysEndingToday() {
        assertEquals(LocalDate.of(2026, 9, 18), AppUsageDays.oldestKept(TODAY));
        assertTrue(storable(usage("2026-09-18", "com.whatsapp", 60L)));
        assertFalse(storable(usage("2026-09-17", "com.whatsapp", 60L)));
    }

    @Test
    public void takesTomorrowFromADeviceAheadOfUtcButNotLater() {
        assertTrue(storable(usage("2026-12-17", "com.whatsapp", 60L)));
        assertFalse(storable(usage("2026-12-18", "com.whatsapp", 60L)));
    }

    @Test
    public void refusesWhatTheTableCanNotMeanOrHold() {
        for (AgentAppUsageDay u : Arrays.asList(null,
                usage(null, "com.whatsapp", 60L),
                usage("16.12.2026", "com.whatsapp", 60L),
                usage("2026-02-30", "com.whatsapp", 60L),
                usage(TODAY.toString(), null, 60L),
                usage(TODAY.toString(), "whatsapp", 60L),
                usage(TODAY.toString(), "com.whats app", 60L),
                usage(TODAY.toString(), "com.a\0b", 60L),
                usage(TODAY.toString(), "com." + new String(new char[252]).replace('\0', 'a'), 60L),
                usage(TODAY.toString(), "com.whatsapp", null),
                usage(TODAY.toString(), "com.whatsapp", -1L),
                usage(TODAY.toString(), "com.whatsapp", 86_401L))) {
            assertFalse(String.valueOf(u == null ? null : u.getDay() + " " + u.getPackageName() + " "
                    + u.getForegroundSeconds()), storable(u));
        }
        assertTrue(storable(usage(TODAY.toString(), "com.whatsapp", 0L)));
        assertTrue(storable(usage(TODAY.toString(), "com.google.android.apps.maps_1", 86_400L)));
    }

    @Test
    public void storesADayAndPackageReportedTwiceOnceWithTheLargerTime() {
        List<DeviceAppUsage> rows = AppUsageDays.rows("dev-1", Arrays.asList(
                usage("2026-12-16", "com.whatsapp", 60L),
                usage("2026-12-15", "com.whatsapp", 10L),
                usage("2026-12-16", "com.whatsapp", 90L),
                usage("2026-12-16", "com.whatsapp", 30L),
                usage("2026-12-16", "bad", 999L)), TODAY);
        assertEquals(2, rows.size());
        assertEquals(LocalDate.of(2026, 12, 16), rows.get(0).getDay());
        assertEquals(90, rows.get(0).getForegroundSeconds());
        assertEquals("dev-1", rows.get(0).getDeviceNumber());
        assertEquals(10, rows.get(1).getForegroundSeconds());
    }

    @Test
    public void showsTheLastWeekUnlessAskedForOneToNinetyDays() {
        assertEquals(7, AppUsageDays.daysShown(null));
        assertEquals(1, AppUsageDays.daysShown(0));
        assertEquals(1, AppUsageDays.daysShown(-5));
        assertEquals(30, AppUsageDays.daysShown(30));
        assertEquals(90, AppUsageDays.daysShown(365));
    }

    @Test
    public void considersOnlyTheFirstRowsOfAnOversizedReport() {
        List<AgentAppUsageDay> reported = new ArrayList<>();
        for (int i = 0; i < AppUsageDays.MAX_ROWS_PER_CHECKIN + 5; i++) {
            reported.add(usage(TODAY.toString(), "com.app" + i, 1L));
        }
        reported.set(AppUsageDays.MAX_ROWS_PER_CHECKIN + 1, usage(TODAY.toString(), "bad", 1L));
        assertEquals(AppUsageDays.MAX_ROWS_PER_CHECKIN, AppUsageDays.rows("dev-1", reported, TODAY).size());
        assertEquals(0, AppUsageDays.refused(reported, TODAY));
        assertEquals(Collections.emptyList(), AppUsageDays.rows("dev-1", Collections.emptyList(), TODAY));
    }
}
