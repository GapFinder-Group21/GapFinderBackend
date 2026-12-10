package com.backend.gapfinder.model.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.gapfinder.model.exceptions.NotFoundException;
import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.models.WalkPaceModel;
import com.backend.gapfinder.model.repositories.WalkPaceRepository;
import com.backend.gapfinder.model.repositories.projections.WalkPaceRangeProjection;
import com.backend.gapfinder.model.repositories.projections.WalkPaceSummaryProjection;
import com.backend.gapfinder.view.dto.WalkPaceStatsDTO;
import com.backend.gapfinder.view.dto.requests.WalkPaceRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// BQ 21: the walks the app measured and the answer of the question
class WalkPaceServiceTest {

    private WalkPaceRepository walkRepository;
    private WalkPaceService service;

    @BeforeEach
    void setUp() {
        walkRepository = mock(WalkPaceRepository.class);
        UserService userService = mock(UserService.class);
        UserModel user = new UserModel();
        user.setId(7L);
        when(userService.getById(7L)).thenReturn(user);
        service = new WalkPaceService(walkRepository, userService);
    }

    private static WalkPaceRequest walk(Double meters, Double seconds, Double usedPace, LocalDateTime occurredAt) {
        WalkPaceRequest request = new WalkPaceRequest();
        request.setMeters(meters);
        request.setSeconds(seconds);
        request.setUsedPaceMps(usedPace);
        request.setOccurredAt(occurredAt);
        return request;
    }

    private static WalkPaceSummaryProjection summary(Long walks, Long students, Double average,
                                                      Double defaultError, Double learnedError) {
        WalkPaceSummaryProjection row = mock(WalkPaceSummaryProjection.class);
        when(row.getWalks()).thenReturn(walks);
        when(row.getStudents()).thenReturn(students);
        when(row.getAveragePace()).thenReturn(average);
        when(row.getDefaultError()).thenReturn(defaultError);
        when(row.getLearnedError()).thenReturn(learnedError);
        return row;
    }

    private static WalkPaceRangeProjection range(String key, Long walks) {
        WalkPaceRangeProjection row = mock(WalkPaceRangeProjection.class);
        when(row.getPaceRange()).thenReturn(key);
        when(row.getWalks()).thenReturn(walks);
        return row;
    }

    @Test
    void aNewWalkIsSavedWithItsPaceAndThePhoneTime() {
        LocalDateTime when = LocalDateTime.now().minusMinutes(20);
        when(walkRepository.findByUserIdAndClientId(7L, "abc")).thenReturn(Optional.empty());

        assertTrue(service.register(7L, "abc", walk(150.0, 100.0, 1.2, when)));

        ArgumentCaptor<WalkPaceModel> saved = ArgumentCaptor.forClass(WalkPaceModel.class);
        verify(walkRepository).saveAndFlush(saved.capture());
        assertEquals(1.5, saved.getValue().getPaceMps(), 0.0001);
        assertEquals(1.2, saved.getValue().getUsedPaceMps(), 0.0001);
        assertEquals(when, saved.getValue().getOccurredAt());
        assertEquals("abc", saved.getValue().getClientId());
    }

    @Test
    void theSameWalkTwiceIsSavedOnce() {
        when(walkRepository.findByUserIdAndClientId(7L, "abc")).thenReturn(Optional.of(new WalkPaceModel()));

        assertFalse(service.register(7L, "abc", walk(150.0, 100.0, 1.2, null)));
        verify(walkRepository, never()).saveAndFlush(any());
    }

    @Test
    void walksThatAreNotBelievableAreABadRequest() {
        // Missing data
        assertThrows(IllegalArgumentException.class, () -> service.register(7L, "a", walk(null, 100.0, 1.2, null)));
        assertThrows(IllegalArgumentException.class, () -> service.register(7L, "a", walk(150.0, 100.0, null, null)));
        // Too short
        assertThrows(IllegalArgumentException.class, () -> service.register(7L, "a", walk(10.0, 30.0, 1.2, null)));
        assertThrows(IllegalArgumentException.class, () -> service.register(7L, "a", walk(150.0, 10.0, 1.2, null)));
        // Running (3.0 m/s) or standing still (0.2 m/s)
        assertThrows(IllegalArgumentException.class, () -> service.register(7L, "a", walk(300.0, 100.0, 1.2, null)));
        assertThrows(IllegalArgumentException.class, () -> service.register(7L, "a", walk(30.0, 150.0, 1.2, null)));
        // The pace the app used is out of range
        assertThrows(IllegalArgumentException.class, () -> service.register(7L, "a", walk(150.0, 100.0, 4.0, null)));
        // Client id missing or too long
        assertThrows(IllegalArgumentException.class, () -> service.register(7L, " ", walk(150.0, 100.0, 1.2, null)));
        assertThrows(IllegalArgumentException.class,
                () -> service.register(7L, "x".repeat(65), walk(150.0, 100.0, 1.2, null)));
        verify(walkRepository, never()).saveAndFlush(any());
    }

    @Test
    void aTimeInTheFutureOrTooOldIsReplacedByTheServerTime() {
        LocalDateTime now = LocalDateTime.now();
        assertEquals(now, WalkPaceService.resolveOccurredAt(now.plusHours(3), now));
        assertEquals(now, WalkPaceService.resolveOccurredAt(now.minusDays(30), now));
        assertEquals(now.minusHours(1), WalkPaceService.resolveOccurredAt(now.minusHours(1), now));
    }

    @Test
    void theAnswerComparesTheAveragePaceWithTheFixedOneAndKeepsTheRangesInOrder() {
        WalkPaceSummaryProjection totals = summary(10L, 4L, 1.5, 30.0, 12.0);
        // FAST and SLOW have walks, RELAXED and BRISK do not appear in the query result
        List<WalkPaceRangeProjection> rows = List.of(range("FAST", 6L), range("SLOW", 4L));
        when(walkRepository.summarize(any(), anyDouble())).thenReturn(totals);
        when(walkRepository.countByRange(any())).thenReturn(rows);

        WalkPaceStatsDTO stats = service.getWalkPace(null);

        assertEquals(10, stats.walks());
        assertEquals(4, stats.students());
        assertEquals(1.5, stats.averagePaceMps(), 0.0001);
        assertEquals(1.2, stats.defaultPaceMps(), 0.0001);
        // 1.5 m/s is 25 percent faster than 1.2 m/s
        assertEquals(25.0, stats.differencePercent(), 0.0001);
        assertEquals(30.0, stats.defaultErrorPercent(), 0.0001);
        assertEquals(12.0, stats.learnedErrorPercent(), 0.0001);

        assertEquals(List.of("SLOW", "RELAXED", "BRISK", "FAST"),
                stats.ranges().stream().map(r -> r.range()).toList());
        assertEquals(List.of(4L, 0L, 0L, 6L), stats.ranges().stream().map(r -> r.walks()).toList());
        assertEquals(60.0, stats.ranges().get(3).percent(), 0.0001);
    }

    @Test
    void withoutWalksTheAnswerIsNotFound() {
        WalkPaceSummaryProjection totals = summary(0L, 0L, null, null, null);
        when(walkRepository.summarize(any(), anyDouble())).thenReturn(totals);

        assertThrows(NotFoundException.class, () -> service.getWalkPace(null));
    }
}
