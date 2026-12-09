package com.backend.gapfinder.view.dto.requests;

import java.time.LocalDateTime;

import lombok.Data;

// Body of POST /calendar-import-failures (BQ 18 INDIVIDUAL TYPE 1). It is the report the Kotlin app already sends
// (CalendarImportReport) when the Google Calendar import fails on the phone
@Data
public class CalendarImportFailureRequest {

    // Student who tried the import (must be the user of the token)
    private Long userId;

    // What the phone saw: NETWORK, TIMEOUT, AUTH, CLIENT_ERROR, SERVER_ERROR or UNKNOWN.
    // A String and not an enum, so a wrong value is a clear 400 and not a JSON error
    private String errorType;

    // HTTP code the phone received, if it received an answer
    private Integer httpStatus;

    // Short detail of the error
    private String detail;

    // When the import failed (local date time of the phone)
    private LocalDateTime occurredAt;
}
