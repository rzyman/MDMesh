/*
 * Copyright (C) 2026 the MDMesh contributors. Licensed under the Apache License, Version 2.0.
 */

package com.hmdm.task;

import com.google.inject.Inject;
import com.hmdm.persistence.AgentCommandDAO;
import com.hmdm.rest.resource.support.AppUsageDays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.ZoneOffset;

/** Deletes the app foreground times of days the server no longer keeps ({@link AppUsageDays#DAYS_KEPT}). */
public class AppUsageRetentionTask implements Runnable {

    private static final Logger logger = LoggerFactory.getLogger(AppUsageRetentionTask.class);

    private final AgentCommandDAO commandDAO;

    @Inject
    public AppUsageRetentionTask(AgentCommandDAO commandDAO) {
        this.commandDAO = commandDAO;
    }

    @Override
    public void run() {
        try {
            int deleted = commandDAO.deleteAppUsageBefore(AppUsageDays.oldestKept(LocalDate.now(ZoneOffset.UTC)));
            if (deleted > 0) {
                logger.info("Deleted {} app usage rows older than {} days", deleted, AppUsageDays.DAYS_KEPT);
            }
        } catch (RuntimeException e) {
            // A repeating task that throws is never run again: log it and try on the next day.
            logger.warn("Could not delete old app usage rows", e);
        }
    }
}
