package com.backend.gapfinder.model.facades;

import com.backend.gapfinder.view.dto.AppOpenDelayStatsDTO;
import com.backend.gapfinder.view.dto.CalendarImportFailureStatsDTO;
import com.backend.gapfinder.view.dto.GapReminderOpenRateDTO;
import com.backend.gapfinder.view.dto.VisibilityConnectionsDTO;
import com.backend.gapfinder.model.services.VisibilityService;
import com.backend.gapfinder.model.services.GapReminderService;
import com.backend.gapfinder.model.services.CalendarImportAttemptService;
import com.backend.gapfinder.model.services.WalkPaceService;
import com.backend.gapfinder.view.dto.WalkPaceStatsDTO;
import com.backend.gapfinder.view.dto.ChatDeliveryTimeStatsDTO;
import com.backend.gapfinder.model.services.ChatDeliveryReportService;
import com.backend.gapfinder.view.dto.EmptyTablesByPhotoDTO;
import com.backend.gapfinder.view.dto.InterestDemandGapBasicDTO;
import com.backend.gapfinder.view.dto.LocationUpdateRateStatsDTO;
import com.backend.gapfinder.view.dto.PreferredActivityStatsDTO;
import com.backend.gapfinder.view.dto.OpenTableAbandonmentStatsBasicDTO;
import com.backend.gapfinder.view.dto.RatingByScoreRangeDTO;
import com.backend.gapfinder.view.dto.RatingStarsDistributionDTO;
import com.backend.gapfinder.view.dto.RejectionByScoreRangeDTO;
import com.backend.gapfinder.view.dto.SharedInterestGroupStatsBasicDTO;
import com.backend.gapfinder.view.dto.StudyModeByGapDurationDTO;
import com.backend.gapfinder.view.dto.UnmatchedFreeTimeStatsBasicDTO;
import com.backend.gapfinder.view.dto.UnusedActivityStatsDTO;
import com.backend.gapfinder.view.dto.responses.AnalyticsDashboardResponseDTO;
import com.backend.gapfinder.model.exceptions.NotFoundException;
import com.backend.gapfinder.model.services.AnalyticsService;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

// Facade of the Facade pattern: gives the dashboard a single entry point to all the business questions,
// hiding which method answers each one, their parameters and the "no data" errors some of them throw
@Slf4j
@Service
public class AnalyticsFacade {

    // Days used as the default start date when the dashboard does not send one
    private static final int DEFAULT_DAYS_BACK = 30;

    private final AnalyticsService analyticsService;
    private final ChatDeliveryReportService chatDeliveryReportService;
    private final CalendarImportAttemptService calendarImportAttemptService;
    private final GapReminderService gapReminderService;
    private final VisibilityService visibilityService;
    private final WalkPaceService walkPaceService;

    // Dependency injection constructor
    public AnalyticsFacade(AnalyticsService analyticsService, ChatDeliveryReportService chatDeliveryReportService,
                           CalendarImportAttemptService calendarImportAttemptService,
                           GapReminderService gapReminderService, VisibilityService visibilityService,
                           WalkPaceService walkPaceService) {
        this.analyticsService = analyticsService;
        this.chatDeliveryReportService = chatDeliveryReportService;
        this.calendarImportAttemptService = calendarImportAttemptService;
        this.gapReminderService = gapReminderService;
        this.visibilityService = visibilityService;
        this.walkPaceService = walkPaceService;
    }

    // Collects the answers of all the business questions in a single response
    // since: optional, last 30 days if null. limit: optional, all rows if null (BQ
    // 1, BQ 10 and BQ 11)
    // Not @Transactional on purpose: each BQ runs in its own transaction, so a "no
    // data" error in one of them
    // does not mark a shared transaction as rollback-only and break the whole
    // dashboard
    public AnalyticsDashboardResponseDTO getDashboard(LocalDateTime since, Integer limit) {
        LocalDateTime start = since != null ? since : LocalDateTime.now().minusDays(DEFAULT_DAYS_BACK);

        log.info("Inicia proceso de consultar el dashboard de analíticas desde {}", start);

        AnalyticsDashboardResponseDTO dashboard = new AnalyticsDashboardResponseDTO();
        dashboard.setLocationUpdatesPerHour(getLocationUpdatesPerHourOrNull(start, limit));
        dashboard.setMostAbandonedStep(getMostAbandonedStepOrNull(start));
        dashboard.setAppOpenDelay(getAppOpenDelayOrNull(start));
        dashboard.setPreferredActivity(getPreferredActivityOrNull(start));
        dashboard.setGapCoverageByDuration(analyticsService.getMatchCoverageByGapDuration());
        dashboard.setConnectionMethods(analyticsService.compareConnectionMethods());
        dashboard.setBuildingsByGapPresence(analyticsService.getBuildingsByGapPresence());
        dashboard.setUnmatchedFreeTimeByCareerSemester(getUnmatchedFreeTimeOrEmpty(start, limit));
        dashboard.setInterestsByLargestFreeGroup(getInterestsByLargestFreeGroupOrEmpty(start, limit));
        dashboard.setUnusedActivities(getUnusedActivitiesOrEmpty(start));
        dashboard.setInterestDemandGap(getInterestDemandGapOrEmpty(start, limit));
        dashboard.setRejectionByScoreRange(getRejectionByScoreRangeOrEmpty(start));
        // BQ 13, BQ 14 and BQ 15 use the whole history, so they do not receive the
        // start date
        dashboard.setRatingsByStars(getRatingsByStarsOrEmpty());
        dashboard.setEmptyTablesByPhoto(getEmptyTablesByPhotoOrEmpty());
        dashboard.setStudyModeByGapDuration(getStudyModeByGapDurationOrEmpty());
        // BQ 16 uses the period, so it receives the start date
        dashboard.setRatingByScoreRange(getRatingByScoreRangeOrEmpty(start));
        // BQ 17 uses the period (when Send was tapped), so it receives the start date
        dashboard.setChatDeliveryTime(getChatDeliveryTimeOrNull(start));
        // BQ 18 uses the period (when the import happened), so it receives the start date
        dashboard.setCalendarImportFailures(getCalendarImportFailuresOrNull(start));
        // BQ 19 uses the period (when the reminder was shown), so it receives the start date
        dashboard.setGapReminderOpenRate(getGapReminderOpenRateOrNull(start));
        // BQ 20 uses the period (when the match request was made), so it receives the start date
        dashboard.setConnectionsByVisibility(getConnectionsByVisibilityOrNull(start));
        // BQ 21 uses the period (when the walk ended), so it receives the start date
        dashboard.setWalkPace(getWalkPaceOrNull(start));
        log.info("Termina proceso de consultar el dashboard de analíticas desde {}", start);
        return dashboard;
    }

    // BQ 1: returns null instead of failing when there are no location updates
    // since the given date
    private LocationUpdateRateStatsDTO getLocationUpdatesPerHourOrNull(LocalDateTime since, Integer limit) {
        try {
            return analyticsService.getLocationUpdatesPerHour(since, limit);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay actualizaciones de ubicación registradas desde {}", since);
            return null;
        }
    }

    // BQ 2: returns null instead of failing when there are no abandonments since
    // the given date
    private OpenTableAbandonmentStatsBasicDTO getMostAbandonedStepOrNull(LocalDateTime since) {
        try {
            return analyticsService.getMostAbandonedStep(since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay abandonos registrados desde {}", since);
            return null;
        }
    }

    // BQ 3: returns null instead of failing when there are no finished gaps since
    // the given date
    private AppOpenDelayStatsDTO getAppOpenDelayOrNull(LocalDateTime since) {
        try {
            return analyticsService.getAppOpenDelay(null, since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay gaps terminados registrados desde {}", since);
            return null;
        }
    }

    // BQ 5: returns null instead of failing when there are no open tables with
    // activity since the given date
    private PreferredActivityStatsDTO getPreferredActivityOrNull(LocalDateTime since) {
        try {
            return analyticsService.getPreferredActivity(null, since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay open tables con actividad creadas desde {}", since);
            return null;
        }
    }

    // BQ 10: returns an empty list instead of failing when there are no gaps since
    // the given date
    // A start date that is not in the past has no gaps to count (BQ 10 counts up to
    // now), so it is an empty answer
    // and not an error: otherwise one future date would make the whole dashboard
    // fail
    private List<UnmatchedFreeTimeStatsBasicDTO> getUnmatchedFreeTimeOrEmpty(LocalDateTime since, Integer limit) {
        if (!since.isBefore(LocalDateTime.now())) {
            log.info("Dashboard: la fecha {} no es pasada, no hay gaps que contar", since);
            return List.of();
        }

        try {
            return analyticsService.getUnmatchedFreeTimeByCareerAndSemester(since, null, limit);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay gaps registrados desde {}", since);
            return List.of();
        }
    }

    // BQ 11: returns an empty list instead of failing when there are no interests
    // with gaps since the given date
    private List<SharedInterestGroupStatsBasicDTO> getInterestsByLargestFreeGroupOrEmpty(LocalDateTime since,
            Integer limit) {
        try {
            return analyticsService.getInterestsByLargestFreeGroup(since, null, limit);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay estudiantes con intereses y gaps desde {}", since);
            return List.of();
        }
    }

    // BQ 7: returns an empty list instead of failing when there are no activities
    // No limit: the dashboard needs every activity to say how many are never chosen
    private List<UnusedActivityStatsDTO> getUnusedActivitiesOrEmpty(LocalDateTime since) {
        try {
            return analyticsService.getUnusedActivities(since, null);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay actividades registradas desde {}", since);
            return List.of();
        }
    }

    // BQ 8: returns an empty list instead of failing when there are no answered
    // matches since the given date
    private List<RejectionByScoreRangeDTO> getRejectionByScoreRangeOrEmpty(LocalDateTime since) {
        try {
            return analyticsService.getRejectionByScoreRange(since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay matches respondidos desde {}", since);
            return List.of();
        }
    }

    // BQ 12: returns an empty list instead of failing when there are no interests
    private List<InterestDemandGapBasicDTO> getInterestDemandGapOrEmpty(LocalDateTime since, Integer limit) {
        try {
            return analyticsService.getInterestsWithMostStudentsAndFewestTables(since, limit);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay intereses registrados desde {}", since);
            return List.of();
        }
    }

    // BQ 13: returns an empty list instead of failing when there are no match
    // ratings
    private List<RatingStarsDistributionDTO> getRatingsByStarsOrEmpty() {
        try {
            return analyticsService.getRatingsByStars();
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay calificaciones de matches");
            return List.of();
        }
    }

    // BQ 14: returns an empty list instead of failing when there are no finished
    // open tables
    private List<EmptyTablesByPhotoDTO> getEmptyTablesByPhotoOrEmpty() {
        try {
            return analyticsService.getEmptyTablesByPhoto();
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay open tables terminadas");
            return List.of();
        }
    }

    // BQ 15: returns an empty list instead of failing when there are no finished
    // gaps
    private List<StudyModeByGapDurationDTO> getStudyModeByGapDurationOrEmpty() {
        try {
            return analyticsService.getStudyModeByGapDuration();
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay gaps terminados");
            return List.of();
        }
    }

    // BQ 16: returns an empty list instead of failing when there are no match
    // ratings since the given date
    private List<RatingByScoreRangeDTO> getRatingByScoreRangeOrEmpty(LocalDateTime since) {
        try {
            return analyticsService.getRatingByScoreRange(since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay calificaciones de matches desde {}", since);
            return List.of();
        }
    }

    // BQ 17: returns null instead of failing when there are no chat delivery
    // reports since the given date
    private ChatDeliveryTimeStatsDTO getChatDeliveryTimeOrNull(LocalDateTime since) {
        try {
            return chatDeliveryReportService.getDeliveryTime(since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay reportes de entrega de mensajes desde {}", since);
            return null;
        }
    }

    // BQ 18: returns null instead of failing when there are no Google Calendar imports since the given date
    private CalendarImportFailureStatsDTO getCalendarImportFailuresOrNull(LocalDateTime since) {
        try {
            return calendarImportAttemptService.getImportFailures(since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay importaciones de Google Calendar desde {}", since);
            return null;
        }
    }

    // BQ 19: returns null instead of failing when no gap reminder was shown since the given date
    private GapReminderOpenRateDTO getGapReminderOpenRateOrNull(LocalDateTime since) {
        try {
            return gapReminderService.getOpenRateByTiming(since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay recordatorios de gap mostrados desde {}", since);
            return null;
        }
    }

    // BQ 20: returns null instead of failing when no match request was answered since the given date
    private VisibilityConnectionsDTO getConnectionsByVisibilityOrNull(LocalDateTime since) {
        try {
            return visibilityService.getConnectionsByVisibility(since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay solicitudes de match respondidas desde {}", since);
            return null;
        }
    }

    // BQ 21: returns null instead of failing when there are no walks since the given date
    private WalkPaceStatsDTO getWalkPaceOrNull(LocalDateTime since) {
        try {
            return walkPaceService.getWalkPace(since);
        } catch (NotFoundException e) {
            log.info("Dashboard: no hay recorridos a pie desde {}", since);
            return null;
        }
    }
}
