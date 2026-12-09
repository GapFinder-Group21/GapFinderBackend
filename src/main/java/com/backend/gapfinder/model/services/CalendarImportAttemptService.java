package com.backend.gapfinder.model.services;

import com.backend.gapfinder.model.enums.CalendarImportOutcomeEnum;
import com.backend.gapfinder.model.models.CalendarImportAttemptModel;
import com.backend.gapfinder.model.repositories.CalendarImportAttemptRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// BQ 18 INDIVIDUAL TYPE 1 (Nicolás Godoy): saves how every Google Calendar import ended and answers the question.
// Like ChatDeliveryReportService, the question lives with its own data instead of growing AnalyticsService
@Slf4j
@Service
public class CalendarImportAttemptService {

    // The detail column keeps at most this many characters
    static final int MAX_DETAIL_LENGTH = 300;

    private final CalendarImportAttemptRepository attemptRepository;
    private final UserService userService;

    // Dependency injection constructor
    public CalendarImportAttemptService(CalendarImportAttemptRepository attemptRepository, UserService userService) {
        this.attemptRepository = attemptRepository;
        this.userService = userService;
    }

    // Saves an import that the server saw (called by MonitoredScheduleSource).
    // REQUIRES_NEW: the row is saved in its own transaction, so it stays even if the import fails afterwards
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CalendarImportAttemptModel recordServerAttempt(Long userId, CalendarImportOutcomeEnum outcome,
                                                          Integer httpStatus, String detail) {
        log.info("Inicia proceso de registrar una importación de Google Calendar del usuario {} ({})", userId, outcome);

        CalendarImportAttemptModel attempt = new CalendarImportAttemptModel();
        attempt.setUser(userService.getById(userId));
        attempt.setOutcome(outcome);
        attempt.setReportedByApp(false);
        attempt.setHttpStatus(httpStatus);
        attempt.setDetail(shorten(detail));
        attempt.setOccurredAt(LocalDateTime.now());

        CalendarImportAttemptModel saved = attemptRepository.save(attempt);
        log.info("Termina proceso de registrar una importación de Google Calendar del usuario {}", userId);
        return saved;
    }

    // Keeps the detail inside the column (null stays null)
    static String shorten(String detail) {
        if (detail == null || detail.isBlank()) {
            return null;
        }
        String trimmed = detail.trim();
        return trimmed.length() <= MAX_DETAIL_LENGTH ? trimmed : trimmed.substring(0, MAX_DETAIL_LENGTH);
    }
}
