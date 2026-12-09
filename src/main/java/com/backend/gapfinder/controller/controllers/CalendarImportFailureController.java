package com.backend.gapfinder.controller.controllers;

import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.services.CalendarImportAttemptService;
import com.backend.gapfinder.security.AccessGuard;
import com.backend.gapfinder.view.dto.requests.CalendarImportFailureRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// BQ 18 INDIVIDUAL TYPE 1 (Nicolás Godoy): the app reports the Google Calendar imports that failed on the phone
@RestController
@RequestMapping("/calendar-import-failures")
public class CalendarImportFailureController {

    private final CalendarImportAttemptService attemptService;

    public CalendarImportFailureController(CalendarImportAttemptService attemptService) {
        this.attemptService = attemptService;
    }

    // POST /calendar-import-failures
    // body {"userId": 7, "errorType": "NETWORK", "httpStatus": null, "detail": "…", "occurredAt": "2026-12-07T10:02:00"}
    // 201: saved (the request never reached the server). 202: the server had already counted that import.
    // Both are 2xx, so the app queue takes the report as delivered
    @PostMapping
    public ResponseEntity<Void> reportFailure(@RequestBody CalendarImportFailureRequest request,
                                              @AuthenticationPrincipal UserModel me) {

        // A user can only report their own imports
        AccessGuard.requireSameUser(me, request != null ? request.getUserId() : null);

        boolean saved = attemptService.registerAppFailure(request.getUserId(), request);
        return saved ? ResponseEntity.status(201).build() : ResponseEntity.accepted().build();
    }
}
