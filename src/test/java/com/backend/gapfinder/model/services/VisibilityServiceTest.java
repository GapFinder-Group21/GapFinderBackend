package com.backend.gapfinder.model.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.gapfinder.model.enums.VisibilityEnum;
import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.models.VisibilityChangeModel;
import com.backend.gapfinder.model.models.VisibilitySettingModel;
import com.backend.gapfinder.model.repositories.VisibilityChangeRepository;
import com.backend.gapfinder.model.repositories.VisibilitySettingRepository;
import com.backend.gapfinder.view.dto.VisibilityDTO;
import com.backend.gapfinder.view.dto.requests.VisibilityRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Optional;

// Sprint 4: the visibility is EVERYONE by default, changes are saved in the history and the newest one wins
class VisibilityServiceTest {

    private VisibilitySettingRepository settingRepository;
    private VisibilityChangeRepository changeRepository;
    private VisibilityService service;

    @BeforeEach
    void setUp() {
        settingRepository = mock(VisibilitySettingRepository.class);
        changeRepository = mock(VisibilityChangeRepository.class);
        UserService userService = mock(UserService.class);
        UserModel user = new UserModel();
        user.setId(7L);
        when(userService.getById(7L)).thenReturn(user);
        when(settingRepository.save(any(VisibilitySettingModel.class))).thenAnswer(call -> call.getArgument(0));
        service = new VisibilityService(settingRepository, changeRepository, userService);
    }

    private static VisibilityRequest request(String visibility, LocalDateTime changedAt) {
        VisibilityRequest request = new VisibilityRequest();
        request.setVisibility(visibility);
        request.setChangedAt(changedAt);
        return request;
    }

    private static VisibilitySettingModel stored(VisibilityEnum visibility, LocalDateTime updatedAt) {
        VisibilitySettingModel setting = new VisibilitySettingModel();
        setting.setVisibility(visibility);
        setting.setUpdatedAt(updatedAt);
        return setting;
    }

    @Test
    void aStudentWhoNeverChangedItIsVisibleToEveryone() {
        when(settingRepository.findByUserId(7L)).thenReturn(Optional.empty());

        VisibilityDTO result = service.getVisibility(7L);

        assertEquals("EVERYONE", result.visibility());
        assertNull(result.updatedAt());
    }

    @Test
    void aChangeIsSavedAndAddedToTheHistory() {
        when(settingRepository.findByUserId(7L)).thenReturn(Optional.empty());
        LocalDateTime changedAt = LocalDateTime.now().minusMinutes(3);

        VisibilityDTO result = service.updateVisibility(7L, request("friends", changedAt));

        assertEquals("FRIENDS", result.visibility());
        ArgumentCaptor<VisibilityChangeModel> change = ArgumentCaptor.forClass(VisibilityChangeModel.class);
        verify(changeRepository).save(change.capture());
        assertEquals(VisibilityEnum.FRIENDS, change.getValue().getVisibility());
        assertEquals(changedAt, change.getValue().getChangedAt());
    }

    @Test
    void theSameOptionAgainChangesNothing() {
        when(settingRepository.findByUserId(7L))
                .thenReturn(Optional.of(stored(VisibilityEnum.CAREER, LocalDateTime.now().minusDays(1))));

        assertEquals("CAREER", service.updateVisibility(7L, request("CAREER", null)).visibility());
        verify(changeRepository, never()).save(any());
    }

    @Test
    void anOlderChangeFromTheQueueDoesNotOverwriteANewerOne() {
        LocalDateTime newer = LocalDateTime.now().minusMinutes(5);
        when(settingRepository.findByUserId(7L)).thenReturn(Optional.of(stored(VisibilityEnum.FRIENDS, newer)));

        VisibilityDTO result = service.updateVisibility(7L, request("EVERYONE", newer.minusHours(2)));

        assertEquals("FRIENDS", result.visibility());
        verify(changeRepository, never()).save(any());
    }

    @Test
    void anUnknownOptionIsABadRequest() {
        assertThrows(IllegalArgumentException.class, () -> service.updateVisibility(7L, request("NOBODY", null)));
    }
}
