package com.backend.gapfinder.view.dto.requests;

import java.time.LocalDateTime;

import lombok.Data;

// Body of PUT /gap-reminders/user/{userId}/{clientId} (BQ 19 INDIVIDUAL TYPE 3).
// The app sends the whole reminder every time (when it is shown and again when it is opened), so sending it
// twice gives the same result
@Data
public class GapReminderReportRequest {

    // Start of the gap (local date time of the phone)
    private LocalDateTime gapStart;

    // Minutes after the gap start at which the reminder was planned (0 to 180)
    private Integer offsetMinutes;

    // "USER", "GLOBAL", "DEFAULT" or "START". A String and not the enum, so a wrong value is a clear 400
    private String timing;

    // When the phone showed the notification
    private LocalDateTime shownAt;

    // When the student tapped it (null if not yet)
    private LocalDateTime openedAt;
}
