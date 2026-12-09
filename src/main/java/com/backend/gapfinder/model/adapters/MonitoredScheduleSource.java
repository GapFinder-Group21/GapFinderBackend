package com.backend.gapfinder.model.adapters;

import com.backend.gapfinder.model.enums.CalendarImportOutcomeEnum;
import com.backend.gapfinder.model.exceptions.NotFoundException;
import com.backend.gapfinder.model.services.CalendarImportAttemptService;
import com.google.api.client.http.HttpResponseException;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.io.IOException;

// Decorator pattern - Decorator (Nicolás Godoy, BQ 18 INDIVIDUAL TYPE 1).
// It has the same interface as the object it wraps (ScheduleSource), gives the real work to it and adds one
// responsibility: it records how every Google Calendar import ended. @Primary makes Spring give this object to
// GoogleScheduleImportService (the client), so neither the client nor the adapter changes
@Slf4j
@Primary
@Component
public class MonitoredScheduleSource implements ScheduleSource {

    // Wrapped component: the Google adapter. The field is the interface, so any ScheduleSource could be wrapped
    private final ScheduleSource wrapped;
    private final CalendarImportAttemptService attemptService;

    // The constructor asks for the concrete adapter: with two ScheduleSource beans, this tells Spring which one
    // is wrapped, and there is no cycle (the decorator does not ask for a ScheduleSource)
    public MonitoredScheduleSource(GoogleCalendarScheduleAdapter wrapped,
                                   CalendarImportAttemptService attemptService) {
        this.wrapped = wrapped;
        this.attemptService = attemptService;
    }

    // Same behavior as the wrapped adapter (same result, same exception), plus the record of the outcome
    @Override
    public AdaptedSchedule fetchClassBlocks(Long userId) {
        AdaptedSchedule schedule;
        try {
            schedule = wrapped.fetchClassBlocks(userId);
        } catch (RuntimeException e) {
            record(userId, classify(e), httpStatusOf(e), describe(e));
            // The client receives the same error, so the HTTP answer of the import does not change
            throw e;
        }
        record(userId, CalendarImportOutcomeEnum.SUCCESS, null, null);
        return schedule;
    }

    // Recording is extra work: if it fails, the import must go on, so the error is only logged
    private void record(Long userId, CalendarImportOutcomeEnum outcome, Integer httpStatus, String detail) {
        try {
            attemptService.recordServerAttempt(userId, outcome, httpStatus, detail);
        } catch (RuntimeException e) {
            log.warn("No se pudo registrar la importación de Google Calendar del usuario {}: {}", userId, e.toString());
        }
    }

    // Kind of failure, from the exception and its causes (the adapter wraps Google's errors as the cause):
    // no credential → NOT_CONNECTED; Google answered 400/401/403 (expired or revoked token) → AUTH_EXPIRED;
    // another Google answer → GOOGLE_ERROR; no answer from Google (IOException) → GOOGLE_UNREACHABLE
    static CalendarImportOutcomeEnum classify(RuntimeException error) {
        if (error instanceof NotFoundException) {
            return CalendarImportOutcomeEnum.NOT_CONNECTED;
        }
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            // HttpResponseException is also an IOException, so it is checked first
            if (cause instanceof HttpResponseException http) {
                int code = http.getStatusCode();
                return code == 400 || code == 401 || code == 403
                        ? CalendarImportOutcomeEnum.AUTH_EXPIRED
                        : CalendarImportOutcomeEnum.GOOGLE_ERROR;
            }
            if (cause instanceof IOException) {
                return CalendarImportOutcomeEnum.GOOGLE_UNREACHABLE;
            }
        }
        return CalendarImportOutcomeEnum.GOOGLE_ERROR;
    }

    // HTTP code that Google answered, if any
    static Integer httpStatusOf(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof HttpResponseException http) {
                return http.getStatusCode();
            }
        }
        return null;
    }

    // Class and message of the deepest cause, the most useful part for a developer
    static String describe(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage();
        return root.getClass().getSimpleName() + (message != null ? ": " + message : "");
    }
}
