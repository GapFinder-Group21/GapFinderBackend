package com.backend.gapfinder.model.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.gapfinder.model.models.GapModel;
import com.backend.gapfinder.model.models.MatchModel;
import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.repositories.GapRepository;
import com.backend.gapfinder.model.repositories.MatchRepository;
import com.backend.gapfinder.model.strategies.EffortStrategy;
import com.backend.gapfinder.model.strategies.OverlapStrategy;
import com.backend.gapfinder.model.strategies.SameCareerStrategy;
import com.backend.gapfinder.model.strategies.SharedInterestStrategy;
import com.backend.gapfinder.view.dto.responses.MatchCandidateResponseDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.List;

// Sprint 4: the candidates and the match requests respect the visibility of each student
class MatchServiceVisibilityTest {

    private MatchRepository matchRepository;
    private GapRepository gapRepository;
    private GapService gapService;
    private OverlapStrategy overlapStrategy;
    private MatchService service;
    private LocalDateTime start;

    @BeforeEach
    void setUp() {
        matchRepository = mock(MatchRepository.class);
        gapRepository = mock(GapRepository.class);
        gapService = mock(GapService.class);
        overlapStrategy = mock(OverlapStrategy.class);
        // The constructor of MatchService does not change with the visibility (9 arguments)
        service = new MatchService(matchRepository, gapRepository, gapService,
                overlapStrategy, mock(SameCareerStrategy.class), mock(SharedInterestStrategy.class),
                mock(EffortStrategy.class), mock(ModelMapper.class), mock(ApplicationEventPublisher.class));

        start = LocalDateTime.now().plusDays(1);
        when(gapService.getById(10L)).thenReturn(gap(10L, 1L));
        when(gapService.getById(20L)).thenReturn(gap(20L, 2L));
        when(matchRepository.save(any(MatchModel.class))).thenAnswer(call -> call.getArgument(0));
        when(overlapStrategy.calculateScore(any(), any())).thenReturn(60.0);
    }

    private GapModel gap(Long gapId, Long userId) {
        UserModel user = new UserModel();
        user.setId(userId);
        GapModel gap = new GapModel();
        gap.setId(gapId);
        gap.setUser(user);
        gap.setStartTime(start);
        gap.setEndTime(start.plusHours(2));
        return gap;
    }

    @Test
    void aStudentHiddenFromMeIsNotACandidate() {
        GapModel visible = gap(20L, 2L);
        GapModel hidden = gap(30L, 3L);
        when(gapRepository.findOverlappingGapsExcludingUser(eq(1L), any(), any(), any()))
                .thenReturn(List.of(visible, hidden));
        when(gapRepository.findOwnersHiddenFrom(1L, List.of(2L, 3L))).thenReturn(List.of(3L));

        List<MatchCandidateResponseDTO> candidates = service.findCandidates(10L, false, false, false);

        assertEquals(1, candidates.size());
        verify(overlapStrategy, never()).calculateScore(any(), same(hidden));
    }

    @Test
    void withoutCandidatesTheVisibilityIsNotQueried() {
        when(gapRepository.findOverlappingGapsExcludingUser(eq(1L), any(), any(), any())).thenReturn(List.of());

        service.findCandidates(10L, false, false, false);

        verify(gapRepository, never()).findOwnersHiddenFrom(any(), any());
    }

    @Test
    void aRequestToAHiddenStudentIsABusinessRuleRefusal() {
        when(gapRepository.isGapHiddenFromUser(20L, 1L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> service.sendMatchRequest(10L, 20L, 0.0));
        verify(matchRepository, never()).save(any());
    }

    @Test
    void aRequestToAVisibleStudentIsSent() {
        when(gapRepository.isGapHiddenFromUser(20L, 1L)).thenReturn(false);

        assertNotNull(service.sendMatchRequest(10L, 20L, 0.0));
        verify(matchRepository).save(any(MatchModel.class));
    }
}
