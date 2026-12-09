package com.backend.gapfinder.controller.controllers;

import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.services.GapReminderService;
import com.backend.gapfinder.security.AccessGuard;
import com.backend.gapfinder.view.dto.requests.GapReminderReportRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// BQ 19 INDIVIDUAL TYPE 3 (Nicolás Godoy): the app reports the gap reminders it showed and the ones that were tapped
@RestController
@RequestMapping("/gap-reminders")
public class GapReminderController {

    private final GapReminderService reminderService;

    public GapReminderController(GapReminderService reminderService) {
        this.reminderService = reminderService;
    }

    // PUT /gap-reminders/user/{userId}/{clientId}
    // body {"gapStart": "2026-12-07T10:00:00", "offsetMinutes": 12, "timing": "USER",
    //       "shownAt": "2026-12-07T10:12:03", "openedAt": "2026-12-07T10:14:40"}
    // PUT because it is idempotent: the same report twice gives the same row. 201: new reminder. 200: updated
    @PutMapping("/user/{userId}/{clientId}")
    public ResponseEntity<Void> reportReminder(@PathVariable Long userId,
                                               @PathVariable String clientId,
                                               @RequestBody GapReminderReportRequest request,
                                               @AuthenticationPrincipal UserModel me) {

        // A user can only report their own reminders
        AccessGuard.requireSameUser(me, userId);

        boolean created = reminderService.register(userId, clientId, request);
        return created ? ResponseEntity.status(201).build() : ResponseEntity.ok().build();
    }
}
