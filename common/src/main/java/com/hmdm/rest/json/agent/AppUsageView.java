/*
 * Copyright (C) 2026 the MDMesh contributors. Licensed under the Apache License, Version 2.0.
 */

package com.hmdm.rest.json.agent;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/** A device's app foreground times over its last days, for the console. */
@Getter
@Setter
public class AppUsageView {

    /** The agent advertises it can read the phone's usage data ({@code device.appUsage}). */
    private boolean reported;

    /** The last day the device reported ({@code YYYY-MM-DD}, its own calendar), where the range ends; null if none. */
    private String lastDay;

    /** How many days, ending with {@link #lastDay}, the totals cover. */
    private int days;

    /** Each app's total over those days, most used first. */
    private List<App> apps;

    @Getter
    @Setter
    public static class App {
        private String packageName;
        private long foregroundSeconds;

        public App() {
        }
    }
}
