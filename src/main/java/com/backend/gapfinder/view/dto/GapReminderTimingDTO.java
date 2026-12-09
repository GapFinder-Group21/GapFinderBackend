package com.backend.gapfinder.view.dto;

// DTO with the gap reminders of one timing (BQ 19)
public record GapReminderTimingDTO(

    // USER (the student's habit), GLOBAL (average of all), DEFAULT (fixed) or START (when the gap starts)
    String timing,

    // Reminders shown in the period
    long shown,

    // Reminders that the student tapped
    long opened,

    // Opened over shown, from 0 to 100 (0 if none was shown)
    double openRatePercent,

    // Median minutes from the notification until the tap (null if none was opened)
    Double medianMinutesToOpen,

    // Whether this timing has the highest open rate among the ones with enough reminders
    boolean best
) {}
