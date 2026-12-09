package com.backend.gapfinder.model.enums;

// BQ 18 INDIVIDUAL TYPE 1: how a Google Calendar import ended.
// The first five are seen by the server (MonitoredScheduleSource); the last two are reported by the app,
// because the request never reached the server or got no answer
public enum CalendarImportOutcomeEnum {

    // Google answered and the schedule was read
    SUCCESS(false),

    // The student never connected a Google account (no credential saved)
    NOT_CONNECTED(true),

    // Google rejected the saved token: it expired or the student removed the permission
    AUTH_EXPIRED(true),

    // The server could not reach Google (network error or timeout between the server and Google)
    GOOGLE_UNREACHABLE(true),

    // Google answered with another error (5xx, quota, bad request)
    GOOGLE_ERROR(true),

    // Reported by the app: the phone had no connection, so the request never reached the server
    APP_NETWORK(true),

    // Reported by the app: the request left the phone but the answer did not arrive in time
    APP_TIMEOUT(true);

    private final boolean failure;

    CalendarImportOutcomeEnum(boolean failure) {
        this.failure = failure;
    }

    // Whether this outcome is a failed import
    public boolean isFailure() {
        return failure;
    }
}
