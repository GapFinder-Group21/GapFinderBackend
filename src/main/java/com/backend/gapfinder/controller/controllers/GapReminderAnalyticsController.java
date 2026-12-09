package com.backend.gapfinder.controller.controllers;

import com.backend.gapfinder.model.services.GapReminderService;
import com.backend.gapfinder.view.dto.GapReminderOpenRateDTO;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

// BQ 19 INDIVIDUAL TYPE 3 (Nicolás Godoy). Its own controller under /analytics, so AnalyticsController and its
// tests do not change
@RestController
@RequestMapping("/analytics/gap-reminders")
public class GapReminderAnalyticsController {

    private final GapReminderService reminderService;

    public GapReminderAnalyticsController(GapReminderService reminderService) {
        this.reminderService = reminderService;
    }

    // Which reminder time gets more gap reminders opened?
    // GET /analytics/gap-reminders/open-rate?since=2026-11-01T00:00:00 (needs the JWT, like the other BQ endpoints)
    @GetMapping("/open-rate")
    public GapReminderOpenRateDTO getOpenRateByTiming(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since) {

        return reminderService.getOpenRateByTiming(since);
    }
}
