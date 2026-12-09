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

import com.backend.gapfinder.model.enums.GapReminderTimingEnum;
import com.backend.gapfinder.model.models.GapReminderModel;
import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.repositories.GapReminderRepository;
import com.backend.gapfinder.view.dto.requests.GapReminderReportRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Optional;

// BQ 19: the reminders reported by the app are saved once and the first tap is kept
class GapReminderServiceRegisterTest {

    private static final String CLIENT_ID = "3f1c2a7d-3b8e-4f6a-0c5d-7e9b1a3c5e7f";

    private GapReminderRepository reminderRepository;
    private GapReminderService service;
    private LocalDateTime shownAt;

    @BeforeEach
    void setUp() {
        reminderRepository = mock(GapReminderRepository.class);
        UserService userService = mock(UserService.class);
        UserModel user = new UserModel();
        user.setId(7L);
        when(userService.getById(7L)).thenReturn(user);
        service = new GapReminderService(reminderRepository, userService);
        shownAt = LocalDateTime.now().minusMinutes(30);
    }

    private GapReminderReportRequest report(String timing, LocalDateTime openedAt) {
        GapReminderReportRequest request = new GapReminderReportRequest();
        request.setGapStart(shownAt.minusMinutes(12));
        request.setOffsetMinutes(12);
        request.setTiming(timing);
        request.setShownAt(shownAt);
        request.setOpenedAt(openedAt);
        return request;
    }

    @Test
    void aNewReminderIsSavedWithItsTiming() {
        when(reminderRepository.findByUserIdAndClientId(7L, CLIENT_ID)).thenReturn(Optional.empty());

        assertTrue(service.register(7L, CLIENT_ID, report("user", null)));

        ArgumentCaptor<GapReminderModel> saved = ArgumentCaptor.forClass(GapReminderModel.class);
        verify(reminderRepository).saveAndFlush(saved.capture());
        assertEquals(GapReminderTimingEnum.USER, saved.getValue().getTiming());
        assertEquals(12, saved.getValue().getOffsetMinutes());
    }

    @Test
    void theSameReminderAgainOnlyAddsTheTap() {
        GapReminderModel stored = new GapReminderModel();
        stored.setShownAt(shownAt);
        when(reminderRepository.findByUserIdAndClientId(7L, CLIENT_ID)).thenReturn(Optional.of(stored));
        LocalDateTime tap = shownAt.plusMinutes(3);

        assertFalse(service.register(7L, CLIENT_ID, report("USER", tap)));

        assertEquals(tap, stored.getOpenedAt());
        verify(reminderRepository, never()).saveAndFlush(any());
    }

    @Test
    void aLaterTapDoesNotMoveTheFirstOne() {
        GapReminderModel stored = new GapReminderModel();
        LocalDateTime firstTap = shownAt.plusMinutes(1);
        stored.setOpenedAt(firstTap);
        when(reminderRepository.findByUserIdAndClientId(7L, CLIENT_ID)).thenReturn(Optional.of(stored));

        service.register(7L, CLIENT_ID, report("USER", shownAt.plusMinutes(9)));

        assertEquals(firstTap, stored.getOpenedAt());
    }

    @Test
    void aTapBeforeTheReminderWasShownIsABadRequest() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register(7L, CLIENT_ID, report("USER", shownAt.minusMinutes(2))));
    }

    @Test
    void anUnknownTimingIsABadRequest() {
        assertThrows(IllegalArgumentException.class, () -> service.register(7L, CLIENT_ID, report("LATER", null)));
    }
}
