package com.backend.gapfinder.controller.controllers;

import com.backend.gapfinder.model.services.WalkPaceService;
import com.backend.gapfinder.view.dto.WalkPaceStatsDTO;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

// BQ 21 INDIVIDUAL TYPE 2 (Nicolás Godoy). Its own controller under /analytics, so AnalyticsController and
// its tests do not change
@RestController
@RequestMapping("/analytics/walk-pace")
public class WalkPaceAnalyticsController {

    private final WalkPaceService walkPaceService;

    public WalkPaceAnalyticsController(WalkPaceService walkPaceService) {
        this.walkPaceService = walkPaceService;
    }

    // How fast do the students really walk to their tables, and how much closer to the real time is the walking
    // time with the pace the app learned?
    // GET /analytics/walk-pace?since=2026-11-01T00:00:00 (needs the JWT, like the other BQ endpoints)
    @GetMapping
    public WalkPaceStatsDTO getWalkPace(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since) {

        return walkPaceService.getWalkPace(since);
    }
}
