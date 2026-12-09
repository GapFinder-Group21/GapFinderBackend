package com.backend.gapfinder.view.dto;

// DTO with the Google Calendar imports that ended with one outcome (BQ 18)
public record CalendarImportOutcomeDTO(

    // Name of the outcome: SUCCESS, NOT_CONNECTED, AUTH_EXPIRED, GOOGLE_UNREACHABLE, GOOGLE_ERROR, APP_NETWORK or APP_TIMEOUT
    String outcome,

    // Imports with this outcome in the period
    long attempts,

    // Share of all the imports of the period, from 0 to 100
    double percent,

    // Whether this outcome is a failure (false only for SUCCESS)
    boolean failure,

    // Whether this is the most common failure (the answer of the question)
    boolean topFailure
) {}
