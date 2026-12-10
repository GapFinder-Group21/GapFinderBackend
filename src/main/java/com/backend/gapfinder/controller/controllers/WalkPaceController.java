package com.backend.gapfinder.controller.controllers;

import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.services.WalkPaceService;
import com.backend.gapfinder.security.AccessGuard;
import com.backend.gapfinder.view.dto.requests.WalkPaceRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// BQ 21 INDIVIDUAL TYPE 2 (Nicolás Godoy): the app reports every walk towards a table that it measured with the GPS
@RestController
@RequestMapping("/walk-paces")
public class WalkPaceController {

    private final WalkPaceService walkPaceService;

    public WalkPaceController(WalkPaceService walkPaceService) {
        this.walkPaceService = walkPaceService;
    }

    // PUT /walk-paces/user/{userId}/{clientId}
    // body {"meters": 180.0, "seconds": 125.0, "usedPaceMps": 1.2, "occurredAt": "2026-12-07T10:02:00"}
    // PUT because it is idempotent: the same walk twice gives the same row. 201: new walk. 200: already saved
    @PutMapping("/user/{userId}/{clientId}")
    public ResponseEntity<Void> reportWalk(@PathVariable Long userId,
                                           @PathVariable String clientId,
                                           @RequestBody WalkPaceRequest request,
                                           @AuthenticationPrincipal UserModel me) {

        // A user can only report their own walks
        AccessGuard.requireSameUser(me, userId);

        boolean created = walkPaceService.register(userId, clientId, request);
        return created ? ResponseEntity.status(201).build() : ResponseEntity.ok().build();
    }
}
