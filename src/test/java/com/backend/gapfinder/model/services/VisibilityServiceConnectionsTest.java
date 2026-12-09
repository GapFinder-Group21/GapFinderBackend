package com.backend.gapfinder.model.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.backend.gapfinder.model.exceptions.NotFoundException;
import com.backend.gapfinder.model.repositories.VisibilityChangeRepository;
import com.backend.gapfinder.model.repositories.VisibilitySettingRepository;
import com.backend.gapfinder.model.repositories.projections.VisibilityConnectionsProjection;
import com.backend.gapfinder.model.repositories.projections.VisibilityStudentsProjection;
import com.backend.gapfinder.view.dto.VisibilityConnectionsDTO;
import com.backend.gapfinder.view.dto.VisibilityOptionStatsDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

// BQ 20: acceptance rate of the match requests per visibility of the student who received them
class VisibilityServiceConnectionsTest {

    private VisibilityChangeRepository changeRepository;
    private VisibilityService service;

    @BeforeEach
    void setUp() {
        changeRepository = mock(VisibilityChangeRepository.class);
        service = new VisibilityService(mock(VisibilitySettingRepository.class), changeRepository, mock(UserService.class));
    }

    private static VisibilityConnectionsProjection requests(String visibility, long answered, long accepted) {
        VisibilityConnectionsProjection row = mock(VisibilityConnectionsProjection.class);
        when(row.getVisibility()).thenReturn(visibility);
        when(row.getAnswered()).thenReturn(answered);
        when(row.getAccepted()).thenReturn(accepted);
        return row;
    }

    private static VisibilityStudentsProjection students(String visibility, long count) {
        VisibilityStudentsProjection row = mock(VisibilityStudentsProjection.class);
        when(row.getVisibility()).thenReturn(visibility);
        when(row.getStudents()).thenReturn(count);
        return row;
    }

    // The rows are built before the stubbing, because a mock cannot be stubbed inside another stubbing
    private void queriesReturn(List<VisibilityConnectionsProjection> answered, List<VisibilityStudentsProjection> people) {
        when(changeRepository.countAnsweredRequestsByVisibility(any())).thenReturn(answered);
        when(changeRepository.countStudentsByVisibility()).thenReturn(people);
    }

    @Test
    void returnsTheAcceptanceOfEachOptionAndTheBestOne() {
        List<VisibilityConnectionsProjection> answered = List.of(requests("EVERYONE", 40, 30), requests("CAREER", 10, 9),
                requests("FRIENDS", 3, 3));
        List<VisibilityStudentsProjection> people = List.of(students("EVERYONE", 60), students("CAREER", 25),
                students("FRIENDS", 15));
        queriesReturn(answered, people);

        VisibilityConnectionsDTO result = service.getConnectionsByVisibility(null);

        assertEquals(53, result.answered());
        assertEquals(42, result.accepted());
        // FRIENDS accepted 3 of 3 but has less than 5 answers, so CAREER (90 %) beats EVERYONE (75 %)
        assertEquals("CAREER", result.bestVisibility());
        VisibilityOptionStatsDTO career = result.options().get(1);
        assertEquals(90.0, career.acceptanceRatePercent(), 0.001);
        assertEquals(25.0, career.studentsPercent(), 0.001);
        assertTrue(career.best());
    }

    @Test
    void returnsTheThreeOptionsInAFixedOrderIncludingTheEmptyOnes() {
        List<VisibilityConnectionsProjection> answered = List.of(requests("EVERYONE", 2, 1));
        List<VisibilityStudentsProjection> people = List.of(students("EVERYONE", 10));
        queriesReturn(answered, people);

        VisibilityConnectionsDTO result = service.getConnectionsByVisibility(null);

        assertEquals(List.of("EVERYONE", "CAREER", "FRIENDS"),
                result.options().stream().map(VisibilityOptionStatsDTO::visibility).toList());
        assertEquals(0, result.options().get(2).answered());
        assertNull(result.bestVisibility()); // nobody has 5 answered requests
    }

    @Test
    void withoutAnsweredRequestsItIsNotFound() {
        queriesReturn(List.of(), List.of(students("EVERYONE", 10)));
        assertThrows(NotFoundException.class, () -> service.getConnectionsByVisibility(null));
    }
}
