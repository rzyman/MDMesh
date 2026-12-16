/*
 * Copyright (C) 2026 the MDMesh contributors. Licensed under the Apache License, Version 2.0.
 */

package com.hmdm.rest.json.agent;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>One app's foreground time on one day, as the device counts it (protocol 1.13): the check-in's {@code appUsage}
 * lists the last seven days of the device's own calendar, each a running total the device resends until the day is
 * over.</p>
 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class AgentAppUsageDay {

    /** The device's local calendar day, {@code YYYY-MM-DD}. */
    private String day;

    private String packageName;

    /** Time on screen in the foreground, with the screen on and unlocked. */
    private Long foregroundSeconds;

    public AgentAppUsageDay() {
    }
}
