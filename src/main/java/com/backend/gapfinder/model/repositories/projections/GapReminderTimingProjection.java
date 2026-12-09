package com.backend.gapfinder.model.repositories.projections;

// Projection with the gap reminders of one timing (BQ 19)
public interface GapReminderTimingProjection {

    // 'USER', 'GLOBAL', 'DEFAULT' or 'START'
    String getTiming();

    // Reminders shown in the period
    Long getShown();

    // Reminders that the student tapped
    Long getOpened();

    // Median minutes from the notification until the tap (null if none was opened)
    Double getMedianMinutesToOpen();
}
