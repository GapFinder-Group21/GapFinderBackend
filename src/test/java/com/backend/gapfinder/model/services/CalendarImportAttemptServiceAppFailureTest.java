package com.backend.gapfinder.model.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.gapfinder.model.enums.CalendarImportOutcomeEnum;
import com.backend.gapfinder.model.models.CalendarImportAttemptModel;
import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.repositories.CalendarImportAttemptRepository;
import com.backend.gapfinder.view.dto.requests.CalendarImportFailureRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

// BQ 18: the app reports only add the imports that never reached the server
class CalendarImportAttemptServiceAppFailureTest {

    private CalendarImportAttemptRepository attemptRepository;
    private CalendarImportAttemptService service;

    @BeforeEach
    void setUp() {
        attemptRepository = mock(CalendarImportAttemptRepository.class);
        UserService userService = mock(UserService.class);
        UserModel user = new UserModel();
        user.setId(7L);
        when(userService.getById(7L)).thenReturn(user);
        service = new CalendarImportAttemptService(attemptRepository, userService);
    }

    private static CalendarImportFailureRequest report(String errorType, LocalDateTime occurredAt) {
        CalendarImportFailureRequest request = new CalendarImportFailureRequest();
        request.setUserId(7L);
        request.setErrorType(errorType);
        request.setDetail("Unable to resolve host");
        request.setOccurredAt(occurredAt);
        return request;
    }

    @Test
    void aFailureWithoutConnectionIsSavedAsAnAppReport() {
        LocalDateTime when = LocalDateTime.now().minusMinutes(20);

        assertTrue(service.registerAppFailure(7L, report("network", when)));

        ArgumentCaptor<CalendarImportAttemptModel> saved = ArgumentCaptor.forClass(CalendarImportAttemptModel.class);
        verify(attemptRepository).save(saved.capture());
        assertEquals(CalendarImportOutcomeEnum.APP_NETWORK, saved.getValue().getOutcome());
        assertTrue(saved.getValue().isReportedByApp());
        assertEquals(when, saved.getValue().getOccurredAt());
    }

    @Test
    void aFailureThatGotAnAnswerIsNotSavedTwice() {
        assertFalse(service.registerAppFailure(7L, report("SERVER_ERROR", null)));
        verify(attemptRepository, never()).save(any());
    }

    @Test
    void anUnknownErrorTypeIsABadRequest() {
        assertThrows(IllegalArgumentException.class, () -> service.registerAppFailure(7L, report("OOPS", null)));
    }

    @Test
    void aTimeInTheFutureIsReplacedByTheServerTime() {
        LocalDateTime now = LocalDateTime.now();
        assertEquals(now, CalendarImportAttemptService.resolveOccurredAt(now.plusHours(3), now));
        assertEquals(now, CalendarImportAttemptService.resolveOccurredAt(now.minusDays(30), now));
    }
}
