package com.backend.gapfinder.model.services;

import com.backend.gapfinder.model.enums.CalendarImportOutcomeEnum;
import com.backend.gapfinder.model.models.CalendarImportAttemptModel;
import com.backend.gapfinder.model.repositories.CalendarImportAttemptRepository;
import com.backend.gapfinder.view.dto.requests.CalendarImportFailureRequest;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

// BQ 18 INDIVIDUAL TYPE 1 (Nicolás Godoy): saves how every Google Calendar import ended and answers the question.
// Like ChatDeliveryReportService, the question lives with its own data instead of growing AnalyticsService
@Slf4j
@Service
public class CalendarImportAttemptService {

    // The detail column keeps at most this many characters
    static final int MAX_DETAIL_LENGTH = 300;

    // An app report can be at most this old (the app queue gives up long before); older or future times are not
    // believable and the server time is used instead
    static final Duration MAX_REPORT_AGE = Duration.ofDays(7);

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

    // Saves an import failure reported by the app. Returns true if it was saved, false if it was already counted.
    // NETWORK and TIMEOUT never got an answer from the server, so they are new attempts. The other kinds (AUTH,
    // CLIENT_ERROR, SERVER_ERROR, UNKNOWN) did get an answer: the server already saved them with
    // MonitoredScheduleSource, and saving them again would count the same import twice
    // 400: missing report or unknown errorType
    @Transactional
    public boolean registerAppFailure(Long userId, CalendarImportFailureRequest request) {
        log.info("Inicia proceso de registrar un error de importación reportado por la app del usuario {}", userId);

        if (request == null) {
            throw new IllegalArgumentException("Falta el reporte del error de importación");
        }
        CalendarImportOutcomeEnum outcome = outcomeOfAppReport(request.getErrorType());
        if (outcome == null) {
            log.info("El error {} del usuario {} ya lo registró el servidor, no se guarda otra vez",
                    request.getErrorType(), userId);
            return false;
        }

        LocalDateTime now = LocalDateTime.now();
        CalendarImportAttemptModel attempt = new CalendarImportAttemptModel();
        attempt.setUser(userService.getById(userId));
        attempt.setOutcome(outcome);
        attempt.setReportedByApp(true);
        attempt.setHttpStatus(request.getHttpStatus());
        attempt.setDetail(shorten(request.getDetail()));
        attempt.setOccurredAt(resolveOccurredAt(request.getOccurredAt(), now));
        attemptRepository.save(attempt);

        log.info("Termina proceso de registrar un error de importación ({}) del usuario {}", outcome, userId);
        return true;
    }

    // Outcome of an app report, or null when the server already counted that import
    static CalendarImportOutcomeEnum outcomeOfAppReport(String errorType) {
        String type = errorType == null ? "" : errorType.trim().toUpperCase(Locale.ROOT);
        return switch (type) {
            case "NETWORK" -> CalendarImportOutcomeEnum.APP_NETWORK;
            case "TIMEOUT" -> CalendarImportOutcomeEnum.APP_TIMEOUT;
            case "AUTH", "CLIENT_ERROR", "SERVER_ERROR", "UNKNOWN" -> null;
            default -> throw new IllegalArgumentException(
                    "errorType debe ser NETWORK, TIMEOUT, AUTH, CLIENT_ERROR, SERVER_ERROR o UNKNOWN");
        };
    }

    // The phone time when it is believable (not in the future, not older than 7 days), otherwise the server time
    static LocalDateTime resolveOccurredAt(LocalDateTime requested, LocalDateTime now) {
        if (requested == null || requested.isAfter(now.plusMinutes(5)) || requested.isBefore(now.minus(MAX_REPORT_AGE))) {
            return now;
        }
        return requested;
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
