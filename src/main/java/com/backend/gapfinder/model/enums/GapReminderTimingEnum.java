package com.backend.gapfinder.model.enums;

// BQ 19 INDIVIDUAL TYPE 3: where the time of a gap reminder came from
public enum GapReminderTimingEnum {

    // The student's own habit: the minutes they usually take to open the app after a gap starts (BQ 3 with
    // enough openings of that student)
    USER,

    // The average of all the students (the student does not have enough openings yet)
    GLOBAL,

    // The fixed default of BQ 3 (nobody has data yet)
    DEFAULT,

    // The student chose to be reminded right when the gap starts
    START
}
