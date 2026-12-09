package com.backend.gapfinder.model.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.backend.gapfinder.model.exceptions.NotFoundException;
import com.backend.gapfinder.model.repositories.CalendarImportAttemptRepository;
import com.backend.gapfinder.model.repositories.projections.CalendarImportOutcomeCountProjection;
import com.backend.gapfinder.view.dto.CalendarImportFailureStatsDTO;
import com.backend.gapfinder.view.dto.CalendarImportOutcomeDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

// BQ 18: failure rate of the Google Calendar import and its most common failure
class CalendarImportAttemptServiceFailuresTest {

    private CalendarImportAttemptRepository attemptRepository;
    private CalendarImportAttemptService service;

    @BeforeEach
    void setUp() {
        attemptRepository = mock(CalendarImportAttemptRepository.class);
        service = new CalendarImportAttemptService(attemptRepository, mock(UserService.class));
    }

    private static CalendarImportOutcomeCountProjection row(String outcome, long attempts) {
        CalendarImportOutcomeCountProjection row = mock(CalendarImportOutcomeCountProjection.class);
        when(row.getOutcome()).thenReturn(outcome);
        when(row.getAttempts()).thenReturn(attempts);
        return row;
    }

    // The rows are built before the stubbing, because a mock cannot be stubbed inside another stubbing
    private void queryReturns(List<CalendarImportOutcomeCountProjection> rows) {
        when(attemptRepository.countByOutcome(any())).thenReturn(rows);
    }

    @Test
    void returnsTheFailureRateAndTheMostCommonFailure() {
        List<CalendarImportOutcomeCountProjection> rows = List.of(row("SUCCESS", 12), row("AUTH_EXPIRED", 5),
                row("APP_NETWORK", 2), row("GOOGLE_ERROR", 1));
        queryReturns(rows);

        CalendarImportFailureStatsDTO result = service.getImportFailures(LocalDateTime.now().minusDays(7));

        assertEquals(20, result.attempts());
        assertEquals(8, result.failures());
        assertEquals(40.0, result.failurePercent(), 0.001);
        assertEquals("AUTH_EXPIRED", result.topFailure());
        assertEquals(62.5, result.topFailureSharePercent(), 0.001); // 5 of 8 failures
        assertEquals(2, result.reportedByApp());
    }

    @Test
    void returnsTheSevenOutcomesInAFixedOrderIncludingTheEmptyOnes() {
        List<CalendarImportOutcomeCountProjection> rows = List.of(row("GOOGLE_UNREACHABLE", 1), row("SUCCESS", 3));
        queryReturns(rows);

        List<CalendarImportOutcomeDTO> outcomes = service.getImportFailures(null).outcomes();

        assertEquals(List.of("SUCCESS", "NOT_CONNECTED", "AUTH_EXPIRED", "GOOGLE_UNREACHABLE", "GOOGLE_ERROR",
                "APP_NETWORK", "APP_TIMEOUT"), outcomes.stream().map(CalendarImportOutcomeDTO::outcome).toList());
        assertEquals(0, outcomes.get(1).attempts());
        assertFalse(outcomes.get(0).failure());
        assertTrue(outcomes.get(3).topFailure());
        assertEquals(25.0, outcomes.get(3).percent(), 0.001);
    }

    @Test
    void withOnlySuccessesThereIsNoTopFailure() {
        List<CalendarImportOutcomeCountProjection> rows = List.of(row("SUCCESS", 4));
        queryReturns(rows);

        CalendarImportFailureStatsDTO result = service.getImportFailures(null);

        assertNull(result.topFailure());
        assertEquals(0.0, result.failurePercent(), 0.001);
    }

    @Test
    void aTieKeepsTheFirstFailureOfTheEnum() {
        List<CalendarImportOutcomeCountProjection> rows = List.of(row("APP_TIMEOUT", 2), row("NOT_CONNECTED", 2));
        queryReturns(rows);

        assertEquals("NOT_CONNECTED", service.getImportFailures(null).topFailure());
    }

    @Test
    void withoutImportsItIsNotFound() {
        queryReturns(List.of());
        assertThrows(NotFoundException.class, () -> service.getImportFailures(null));
    }
}
