/*
 * Copyright (C) 2026 the MDMesh contributors. Licensed under the Apache License, Version 2.0.
 */

package com.hmdm.persistence.domain;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * One app's foreground time on one of the device's calendar days (table {@code device_app_usage}), as the agent last
 * reported it.
 */
public class DeviceAppUsage implements Serializable {

    private static final long serialVersionUID = 1L;

    private String deviceNumber;
    private LocalDate day;
    private String packageName;
    private int foregroundSeconds;

    public DeviceAppUsage() {
    }

    public DeviceAppUsage(String deviceNumber, LocalDate day, String packageName, int foregroundSeconds) {
        this.deviceNumber = deviceNumber;
        this.day = day;
        this.packageName = packageName;
        this.foregroundSeconds = foregroundSeconds;
    }

    public String getDeviceNumber() {
        return deviceNumber;
    }

    public void setDeviceNumber(String deviceNumber) {
        this.deviceNumber = deviceNumber;
    }

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public int getForegroundSeconds() {
        return foregroundSeconds;
    }

    public void setForegroundSeconds(int foregroundSeconds) {
        this.foregroundSeconds = foregroundSeconds;
    }
}
