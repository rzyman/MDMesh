/*
 * Copyright (C) 2026 the MDMesh contributors. Licensed under the Apache License, Version 2.0.
 */

package com.hmdm.rest.resource.support;

import com.hmdm.persistence.domain.DeviceAppUsage;
import com.hmdm.rest.json.agent.AgentAppUsageDay;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Which of a check-in's reported foreground times the server stores, and for how long. */
public final class AppUsageDays {

    /** A day's times are kept for that day and the 89 before it. */
    public static final int DAYS_KEPT = 90;

    /** The agent can read the phone's usage data, so its check-ins carry {@code appUsage}. */
    public static final String CAPABILITY = "device.appUsage";

    /** The console's range when it names none: the device's last week. */
    public static final int DEFAULT_DAYS_SHOWN = 7;

    /** Seven days of a phone's apps fit many times over; past this the rest of the request is left out. */
    public static final int MAX_ROWS_PER_CHECKIN = 2000;

    private static final int SECONDS_PER_DAY = 86_400;

    /** An Android package name: two or more Java-identifier-like segments. 255 is Android's own limit. */
    private static final Pattern PACKAGE_NAME = Pattern.compile("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$");
    private static final int MAX_PACKAGE_NAME_CHARS = 255;

    private AppUsageDays() {
    }

    /** The oldest day still kept on {@code today} (the server's UTC date). */
    public static LocalDate oldestKept(LocalDate today) {
        return today.minusDays(DAYS_KEPT - 1);
    }

    /** The range the console asked for, within the days kept; {@link #DEFAULT_DAYS_SHOWN} when it named none. */
    public static int daysShown(Integer requested) {
        return requested == null ? DEFAULT_DAYS_SHOWN : Math.max(1, Math.min(requested, DAYS_KEPT));
    }

    /**
     * The rows to store from the first {@link #MAX_ROWS_PER_CHECKIN} reported, those {@link #storable} allows; a
     * (day, package) reported twice is stored once, with the larger time.
     */
    public static List<DeviceAppUsage> rows(String deviceNumber, List<AgentAppUsageDay> reported, LocalDate today) {
        Map<String, DeviceAppUsage> byDayAndPackage = new LinkedHashMap<>();
        for (AgentAppUsageDay r : considered(reported)) {
            if (!storable(r, today)) {
                continue;
            }
            DeviceAppUsage row = new DeviceAppUsage(deviceNumber, LocalDate.parse(r.getDay()), r.getPackageName(),
                    r.getForegroundSeconds().intValue());
            byDayAndPackage.merge(row.getDay() + "/" + row.getPackageName(), row,
                    (kept, again) -> kept.getForegroundSeconds() >= again.getForegroundSeconds() ? kept : again);
        }
        return new ArrayList<>(byDayAndPackage.values());
    }

    /** How many of the first {@link #MAX_ROWS_PER_CHECKIN} reported {@link #storable} refuses. */
    public static int refused(List<AgentAppUsageDay> reported, LocalDate today) {
        return (int) considered(reported).stream().filter(r -> !storable(r, today)).count();
    }

    /**
     * A plain package name, a time within one day, and a day the server keeps that has begun somewhere on Earth: the
     * device's calendar is its own, up to 14 hours ahead of UTC.
     */
    static boolean storable(AgentAppUsageDay r, LocalDate today) {
        if (r == null || r.getForegroundSeconds() == null || r.getForegroundSeconds() < 0
                || r.getForegroundSeconds() > SECONDS_PER_DAY || !plainPackageName(r.getPackageName())) {
            return false;
        }
        LocalDate day = dayOrNull(r.getDay());
        return day != null && !day.isBefore(oldestKept(today)) && !day.isAfter(today.plusDays(1));
    }

    private static List<AgentAppUsageDay> considered(List<AgentAppUsageDay> reported) {
        return reported.size() > MAX_ROWS_PER_CHECKIN ? reported.subList(0, MAX_ROWS_PER_CHECKIN) : reported;
    }

    private static boolean plainPackageName(String name) {
        return name != null && name.length() <= MAX_PACKAGE_NAME_CHARS && PACKAGE_NAME.matcher(name).matches();
    }

    private static LocalDate dayOrNull(String day) {
        try {
            return day == null ? null : LocalDate.parse(day);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
