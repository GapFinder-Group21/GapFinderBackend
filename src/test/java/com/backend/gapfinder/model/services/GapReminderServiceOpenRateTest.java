package com.backend.gapfinder.model.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.backend.gapfinder.model.exceptions.NotFoundException;
import com.backend.gapfinder.model.repositories.GapReminderRepository;
import com.backend.gapfinder.model.repositories.projections.GapReminderTimingProjection;
import com.backend.gapfinder.view.dto.GapReminderOpenRateDTO;
import com.backend.gapfinder.view.dto.GapReminderTimingDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

// BQ 19: open rate of the gap reminders per timing
class GapReminderServiceOpenRateTest {

    private GapReminderRepository reminderRepository;
    private GapReminderService service;

    @BeforeEach
    void setUp() {
        reminderRepository = mock(GapReminderRepository.class);
        service = new GapReminderService(reminderRepository, mock(UserService.class));
    }

    private static GapReminderTimingProjection row(String timing, long shown, long opened, Double median) {
        GapReminderTimingProjection row = mock(GapReminderTimingProjection.class);
        when(row.getTiming()).thenReturn(timing);
        when(row.getShown()).thenReturn(shown);
        when(row.getOpened()).thenReturn(opened);
        when(row.getMedianMinutesToOpen()).thenReturn(median);
        return row;
    }

    // The rows are built before the stubbing, because a mock cannot be stubbed inside another stubbing
    private void queryReturns(List<GapReminderTimingProjection> rows) {
        when(reminderRepository.summarizeByTiming(any())).thenReturn(rows);
    }

    @Test
    void returnsTheOpenRateOfEachTimingAndTheBestOne() {
        List<GapReminderTimingProjection> rows = List.of(row("USER", 20, 11, 2.5), row("DEFAULT", 10, 3, 6.0),
                row("START", 4, 4, 1.0));
        queryReturns(rows);

        GapReminderOpenRateDTO result = service.getOpenRateByTiming(null);

        assertEquals(34, result.shown());
        assertEquals(18, result.opened());
        // START opened 4 of 4, but it has less than 5 reminders, so USER (55 %) is the best
        assertEquals("USER", result.bestTiming());
        assertEquals(25.0, result.userVsDefaultPoints(), 0.001); // 55 % - 30 %
    }

    @Test
    void returnsTheFourTimingsInAFixedOrderIncludingTheEmptyOnes() {
        List<GapReminderTimingProjection> rows = List.of(row("START", 6, 3, 4.0), row("GLOBAL", 5, 1, null));
        queryReturns(rows);

        List<GapReminderTimingDTO> timings = service.getOpenRateByTiming(null).timings();

        assertEquals(List.of("USER", "GLOBAL", "DEFAULT", "START"),
                timings.stream().map(GapReminderTimingDTO::timing).toList());
        assertEquals(0, timings.get(0).shown());
        assertEquals(20.0, timings.get(1).openRatePercent(), 0.001);
        assertTrue(timings.get(3).best());
    }

    @Test
    void withoutEnoughRemindersOfUserOrDefaultThereIsNoComparison() {
        List<GapReminderTimingProjection> rows = List.of(row("USER", 8, 4, 3.0), row("DEFAULT", 2, 1, 5.0));
        queryReturns(rows);

        assertNull(service.getOpenRateByTiming(null).userVsDefaultPoints());
    }

    @Test
    void withoutRemindersItIsNotFound() {
        queryReturns(List.of());
        assertThrows(NotFoundException.class, () -> service.getOpenRateByTiming(null));
    }
}
