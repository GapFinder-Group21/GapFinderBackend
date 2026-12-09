package com.backend.gapfinder.view.dto;

import java.util.List;

// DTO with the answer of BQ 19: which reminder time gets more gap reminders opened
public record GapReminderOpenRateDTO(

    // Reminders shown in the period
    long shown,

    // Reminders opened in the period
    long opened,

    // Opened over shown for all the timings, from 0 to 100
    double openRatePercent,

    // Timing with the highest open rate among the ones with at least 5 reminders (null if none has 5)
    String bestTiming,

    // Open rate of USER minus open rate of DEFAULT, in percentage points: how much the personal time helps.
    // Null if one of the two has less than 5 reminders
    Double userVsDefaultPoints,

    // The four timings in a fixed order (USER, GLOBAL, DEFAULT, START), the ones without reminders too
    List<GapReminderTimingDTO> timings
) {}
