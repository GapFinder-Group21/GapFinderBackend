package com.backend.gapfinder.controller.controllers;

import com.backend.gapfinder.model.services.CalendarImportAttemptService;
import com.backend.gapfinder.view.dto.CalendarImportFailureStatsDTO;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

// BQ 18 INDIVIDUAL TYPE 1 (Nicolás Godoy). Its own controller under /analytics, so AnalyticsController and
// its tests do not change
@RestController
@RequestMapping("/analytics/calendar-import")
public class CalendarImportAnalyticsController {

    private final CalendarImportAttemptService attemptService;

    public CalendarImportAnalyticsController(CalendarImportAttemptService attemptService) {
        this.attemptService = attemptService;
    }

    // Which kind of failure makes the Google Calendar import fail most often?
    // GET /analytics/calendar-import/failures?since=2026-11-01T00:00:00 (needs the JWT, like the other BQ endpoints)
    @GetMapping("/failures")
    public CalendarImportFailureStatsDTO getImportFailures(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since) {

        return attemptService.getImportFailures(since);
    }
}
