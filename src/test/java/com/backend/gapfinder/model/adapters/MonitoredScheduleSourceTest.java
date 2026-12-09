package com.backend.gapfinder.model.adapters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.gapfinder.model.enums.CalendarImportOutcomeEnum;
import com.backend.gapfinder.model.exceptions.NotFoundException;
import com.backend.gapfinder.model.exceptions.ScheduleSourceUnavailableException;
import com.backend.gapfinder.model.services.CalendarImportAttemptService;
import com.google.api.client.http.HttpHeaders;
import com.google.api.client.http.HttpResponseException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.SocketTimeoutException;
import java.util.List;

// BQ 18: the decorator records every import and does not change what the import returns or throws
class MonitoredScheduleSourceTest {

    private GoogleCalendarScheduleAdapter adapter;
    private CalendarImportAttemptService attemptService;
    private MonitoredScheduleSource source;

    @BeforeEach
    void setUp() {
        adapter = mock(GoogleCalendarScheduleAdapter.class);
        attemptService = mock(CalendarImportAttemptService.class);
        source = new MonitoredScheduleSource(adapter, attemptService);
    }

    private static HttpResponseException googleAnswer(int code) {
        return new HttpResponseException.Builder(code, "Google said " + code, new HttpHeaders()).build();
    }

    @Test
    void aSuccessfulImportIsRecordedAndTheScheduleIsReturned() {
        AdaptedSchedule schedule = new AdaptedSchedule(List.of(), 2);
        when(adapter.fetchClassBlocks(1L)).thenReturn(schedule);

        assertSame(schedule, source.fetchClassBlocks(1L));
        verify(attemptService).recordServerAttempt(eq(1L), eq(CalendarImportOutcomeEnum.SUCCESS), isNull(), isNull());
    }

    @Test
    void aStudentWithoutGoogleIsNotConnectedAndGetsTheSameError() {
        NotFoundException error = new NotFoundException("El usuario 1 no ha conectado su cuenta de Google");
        when(adapter.fetchClassBlocks(1L)).thenThrow(error);

        NotFoundException thrown = assertThrows(NotFoundException.class, () -> source.fetchClassBlocks(1L));

        assertSame(error, thrown);
        verify(attemptService).recordServerAttempt(eq(1L), eq(CalendarImportOutcomeEnum.NOT_CONNECTED), isNull(), any());
    }

    @Test
    void googleRejectingTheTokenIsAuthExpired() {
        when(adapter.fetchClassBlocks(1L))
                .thenThrow(new ScheduleSourceUnavailableException("No se pudo", googleAnswer(401)));

        assertThrows(ScheduleSourceUnavailableException.class, () -> source.fetchClassBlocks(1L));
        verify(attemptService).recordServerAttempt(eq(1L), eq(CalendarImportOutcomeEnum.AUTH_EXPIRED), eq(401), any());
    }

    @Test
    void anotherGoogleAnswerIsGoogleErrorWithItsCode() {
        when(adapter.fetchClassBlocks(1L))
                .thenThrow(new ScheduleSourceUnavailableException("No se pudo", googleAnswer(503)));

        assertThrows(ScheduleSourceUnavailableException.class, () -> source.fetchClassBlocks(1L));
        verify(attemptService).recordServerAttempt(eq(1L), eq(CalendarImportOutcomeEnum.GOOGLE_ERROR), eq(503), any());
    }

    @Test
    void noAnswerFromGoogleIsGoogleUnreachable() {
        when(adapter.fetchClassBlocks(1L))
                .thenThrow(new ScheduleSourceUnavailableException("No se pudo", new SocketTimeoutException("Read timed out")));

        assertThrows(ScheduleSourceUnavailableException.class, () -> source.fetchClassBlocks(1L));
        verify(attemptService).recordServerAttempt(
                eq(1L), eq(CalendarImportOutcomeEnum.GOOGLE_UNREACHABLE), isNull(), eq("SocketTimeoutException: Read timed out"));
    }

    @Test
    void aProblemWhileRecordingDoesNotBreakTheImport() {
        AdaptedSchedule schedule = new AdaptedSchedule(List.of(), 0);
        when(adapter.fetchClassBlocks(1L)).thenReturn(schedule);
        when(attemptService.recordServerAttempt(anyLong(), any(), any(), any())).thenThrow(new RuntimeException("db down"));

        assertSame(schedule, source.fetchClassBlocks(1L));
    }

    @Test
    void theClassificationLooksAtTheCauses() {
        assertEquals(CalendarImportOutcomeEnum.AUTH_EXPIRED,
                MonitoredScheduleSource.classify(new ScheduleSourceUnavailableException("x", googleAnswer(400))));
        assertEquals(CalendarImportOutcomeEnum.GOOGLE_ERROR,
                MonitoredScheduleSource.classify(new IllegalStateException("unexpected")));
    }
}
