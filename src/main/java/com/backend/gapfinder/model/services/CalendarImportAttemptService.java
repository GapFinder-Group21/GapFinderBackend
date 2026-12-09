package com.backend.gapfinder.model.services;

import com.backend.gapfinder.model.enums.CalendarImportOutcomeEnum;
import com.backend.gapfinder.model.exceptions.NotFoundException;
import com.backend.gapfinder.model.models.CalendarImportAttemptModel;
import com.backend.gapfinder.model.repositories.CalendarImportAttemptRepository;
import com.backend.gapfinder.model.repositories.projections.CalendarImportOutcomeCountProjection;
import com.backend.gapfinder.view.dto.CalendarImportFailureStatsDTO;
import com.backend.gapfinder.view.dto.CalendarImportOutcomeDTO;
import com.backend.gapfinder.view.dto.requests.CalendarImportFailureRequest;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

    // ==================== BQ 18 INDIVIDUAL TYPE 1 ====================
    // Nicolás Godoy (Sprint 1 #1): Which kind of failure makes the Google Calendar import fail most often?
    // (Sprint 1 asked "which calendar provider fails to synchronize most often?"; the app only imports from
    // Google, so the question compares the kinds of failure of that provider instead of providers)

    // Days used as the default start date, the same as the dashboard
    private static final int DEFAULT_DAYS_BACK = 30;

    // Imports of the period per outcome, the failure rate and the most common failure.
    // It is Type 1 because it is about the app itself: the developers use it to decide which part of the
    // connector to fix first (the token refresh, the offline retry, the Google calls)
    // since: optional, last 30 days if null. 404 if there are no imports in the period
    @Transactional(readOnly = true)
    public CalendarImportFailureStatsDTO getImportFailures(LocalDateTime since) {
        LocalDateTime start = since != null ? since : LocalDateTime.now().minusDays(DEFAULT_DAYS_BACK);
        log.info("Inicia proceso de consultar los fallos de importación de Google Calendar desde {}", start);

        // Imports per outcome, with 0 for the outcomes the query did not return
        Map<CalendarImportOutcomeEnum, Long> counts = new EnumMap<>(CalendarImportOutcomeEnum.class);
        Arrays.stream(CalendarImportOutcomeEnum.values()).forEach(outcome -> counts.put(outcome, 0L));
        for (CalendarImportOutcomeCountProjection row : attemptRepository.countByOutcome(start)) {
            CalendarImportOutcomeEnum outcome = parseOutcome(row.getOutcome());
            if (outcome != null && row.getAttempts() != null) {
                counts.put(outcome, row.getAttempts());
            }
        }

        long attempts = counts.values().stream().mapToLong(Long::longValue).sum();
        if (attempts == 0) {
            throw new NotFoundException("No hay importaciones de Google Calendar desde la fecha indicada");
        }
        long failures = attempts - counts.get(CalendarImportOutcomeEnum.SUCCESS);

        // The most common failure; on a tie, the first one in the enum order wins
        CalendarImportOutcomeEnum top = null;
        for (CalendarImportOutcomeEnum outcome : CalendarImportOutcomeEnum.values()) {
            if (outcome.isFailure() && counts.get(outcome) > 0 && (top == null || counts.get(outcome) > counts.get(top))) {
                top = outcome;
            }
        }
        final CalendarImportOutcomeEnum topFailure = top;

        List<CalendarImportOutcomeDTO> outcomes = Arrays.stream(CalendarImportOutcomeEnum.values())
                .map(outcome -> new CalendarImportOutcomeDTO(outcome.name(), counts.get(outcome),
                        percent(counts.get(outcome), attempts), outcome.isFailure(), outcome == topFailure))
                .toList();

        long reportedByApp = counts.get(CalendarImportOutcomeEnum.APP_NETWORK)
                + counts.get(CalendarImportOutcomeEnum.APP_TIMEOUT);

        log.info("Termina proceso de consultar los fallos de importación de Google Calendar desde {}", start);
        return new CalendarImportFailureStatsDTO(attempts, failures, percent(failures, attempts),
                topFailure != null ? topFailure.name() : null,
                topFailure != null ? percent(counts.get(topFailure), failures) : 0.0,
                reportedByApp, outcomes);
    }

    // Part over total, from 0 to 100 (0 when the total is 0)
    private static double percent(long part, long total) {
        return total == 0 ? 0.0 : (double) part / total * 100;
    }

    // Outcome saved in the table, or null if the name is not known (it is skipped)
    private static CalendarImportOutcomeEnum parseOutcome(String name) {
        try {
            return name != null ? CalendarImportOutcomeEnum.valueOf(name) : null;
        } catch (IllegalArgumentException e) {
            log.warn("Resultado de importación desconocido en la tabla: {}", name);
            return null;
        }
    }

    // ================== END BQ 18 INDIVIDUAL TYPE 1 ==================

    // Keeps the detail inside the column (null stays null)
    static String shorten(String detail) {
        if (detail == null || detail.isBlank()) {
            return null;
        }
        String trimmed = detail.trim();
        return trimmed.length() <= MAX_DETAIL_LENGTH ? trimmed : trimmed.substring(0, MAX_DETAIL_LENGTH);
    }
}
