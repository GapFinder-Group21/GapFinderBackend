package com.backend.gapfinder.controller.controllers;

import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.services.VisibilityService;
import com.backend.gapfinder.security.AccessGuard;
import com.backend.gapfinder.view.dto.VisibilityDTO;
import com.backend.gapfinder.view.dto.requests.VisibilityRequest;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// Sprint 4 (Nicolás Godoy): who can find the student as a match candidate
@RestController
@RequestMapping("/visibility")
public class VisibilityController {

    private final VisibilityService visibilityService;

    public VisibilityController(VisibilityService visibilityService) {
        this.visibilityService = visibilityService;
    }

    // GET /visibility/user/{userId} → {"visibility": "CAREER", "updatedAt": "2026-12-07T10:02:00"}
    @GetMapping("/user/{userId}")
    public VisibilityDTO getVisibility(@PathVariable Long userId, @AuthenticationPrincipal UserModel me) {
        AccessGuard.requireSameUser(me, userId);
        return visibilityService.getVisibility(userId);
    }

    // PUT /visibility/user/{userId} body {"visibility": "FRIENDS", "changedAt": "2026-12-07T10:02:00"}
    // PUT because it is idempotent: the app queue can send it again without creating more changes
    @PutMapping("/user/{userId}")
    public VisibilityDTO updateVisibility(@PathVariable Long userId,
                                          @RequestBody VisibilityRequest request,
                                          @AuthenticationPrincipal UserModel me) {
        AccessGuard.requireSameUser(me, userId);
        return visibilityService.updateVisibility(userId, request);
    }
}
