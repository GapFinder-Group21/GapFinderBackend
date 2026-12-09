package com.backend.gapfinder.controller.controllers;

import com.backend.gapfinder.model.services.VisibilityService;
import com.backend.gapfinder.view.dto.VisibilityConnectionsDTO;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

// BQ 20 INDIVIDUAL TYPE 3 (Nicolás Godoy). Its own controller under /analytics, so AnalyticsController and its
// tests do not change
@RestController
@RequestMapping("/analytics/visibility")
public class VisibilityAnalyticsController {

    private final VisibilityService visibilityService;

    public VisibilityAnalyticsController(VisibilityService visibilityService) {
        this.visibilityService = visibilityService;
    }

    // Which visibility option leads to the most accepted connections?
    // GET /analytics/visibility/accepted-connections?since=2026-11-01T00:00:00 (needs the JWT)
    @GetMapping("/accepted-connections")
    public VisibilityConnectionsDTO getConnectionsByVisibility(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since) {

        return visibilityService.getConnectionsByVisibility(since);
    }
}
