package com.backend.gapfinder.model.services;

import com.backend.gapfinder.model.enums.VisibilityEnum;
import com.backend.gapfinder.model.exceptions.NotFoundException;
import com.backend.gapfinder.model.models.UserModel;
import com.backend.gapfinder.model.models.VisibilityChangeModel;
import com.backend.gapfinder.model.models.VisibilitySettingModel;
import com.backend.gapfinder.model.repositories.VisibilityChangeRepository;
import com.backend.gapfinder.model.repositories.VisibilitySettingRepository;
import com.backend.gapfinder.model.repositories.projections.VisibilityConnectionsProjection;
import com.backend.gapfinder.model.repositories.projections.VisibilityStudentsProjection;
import com.backend.gapfinder.view.dto.VisibilityConnectionsDTO;
import com.backend.gapfinder.view.dto.VisibilityDTO;
import com.backend.gapfinder.view.dto.VisibilityOptionStatsDTO;
import com.backend.gapfinder.view.dto.requests.VisibilityRequest;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Sprint 4 (Nicolás Godoy): reads and changes who can find a student as a match candidate.
// The matches apply it in MatchService (findCandidates and sendMatchRequest)
@Slf4j
@Service
public class VisibilityService {

    // A change can come from the offline queue of the app: at most this old, otherwise the server time is used
    static final Duration MAX_CHANGE_AGE = Duration.ofDays(7);

    private final VisibilitySettingRepository settingRepository;
    private final VisibilityChangeRepository changeRepository;
    private final UserService userService;

    // Dependency injection constructor
    public VisibilityService(VisibilitySettingRepository settingRepository,
                             VisibilityChangeRepository changeRepository,
                             UserService userService) {
        this.settingRepository = settingRepository;
        this.changeRepository = changeRepository;
        this.userService = userService;
    }

    // The visibility of the student: EVERYONE if they never changed it
    @Transactional(readOnly = true)
    public VisibilityDTO getVisibility(Long userId) {
        log.info("Inicia proceso de consultar la visibilidad del usuario {}", userId);
        return settingRepository.findByUserId(userId)
                .map(VisibilityService::toDto)
                .orElse(new VisibilityDTO(VisibilityEnum.EVERYONE.name(), null));
    }

    // Changes the visibility and saves the change in the history. It is idempotent (the same option again changes
    // nothing) and the newest change wins: a change queued offline that is older than the saved one is ignored.
    // 400: unknown visibility
    @Transactional
    public VisibilityDTO updateVisibility(Long userId, VisibilityRequest request) {
        log.info("Inicia proceso de cambiar la visibilidad del usuario {}", userId);

        if (request == null) {
            throw new IllegalArgumentException("Falta la visibilidad");
        }
        VisibilityEnum visibility = parseVisibility(request.getVisibility());
        LocalDateTime changedAt = resolveChangedAt(request.getChangedAt(), LocalDateTime.now());

        Optional<VisibilitySettingModel> saved = settingRepository.findByUserId(userId);
        if (saved.isPresent()) {
            VisibilitySettingModel current = saved.get();
            if (current.getVisibility() == visibility) {
                return toDto(current);
            }
            if (current.getUpdatedAt().isAfter(changedAt)) {
                log.info("Cambio de visibilidad del usuario {} ignorado: ya hay uno más nuevo", userId);
                return toDto(current);
            }
        }

        UserModel user = userService.getById(userId);
        VisibilitySettingModel setting = saved.orElseGet(VisibilitySettingModel::new);
        setting.setUser(user);
        setting.setVisibility(visibility);
        setting.setUpdatedAt(changedAt);
        VisibilitySettingModel stored = settingRepository.save(setting);

        VisibilityChangeModel change = new VisibilityChangeModel();
        change.setUser(user);
        change.setVisibility(visibility);
        change.setChangedAt(changedAt);
        changeRepository.save(change);

        log.info("Termina proceso de cambiar la visibilidad del usuario {} a {}", userId, visibility);
        return toDto(stored);
    }

    // ==================== BQ 20 INDIVIDUAL TYPE 3 ====================
    // Nicolás Godoy (Sprint 1 #9): Which visibility option leads to the most accepted connections?

    // Days used as the default start date, the same as the dashboard
    private static final int DEFAULT_DAYS_BACK = 30;

    // An option needs at least this many answered requests to be compared
    static final int MIN_ANSWERED = 5;

    // Students per option, and acceptance rate of the match requests per option of the student who received them.
    // It is Type 3 because it decides about a feature: an option that leads to fewer accepted connections and that few
    // students use is reworked or removed, and if FRIENDS or CAREER are accepted more, the app can suggest them
    // since: optional, last 30 days if null (when the request was made). 404 if no request was answered
    @Transactional(readOnly = true)
    public VisibilityConnectionsDTO getConnectionsByVisibility(LocalDateTime since) {
        LocalDateTime start = since != null ? since : LocalDateTime.now().minusDays(DEFAULT_DAYS_BACK);
        log.info("Inicia proceso de consultar las conexiones aceptadas por visibilidad desde {}", start);

        Map<VisibilityEnum, long[]> requests = new EnumMap<>(VisibilityEnum.class);
        Map<VisibilityEnum, Long> students = new EnumMap<>(VisibilityEnum.class);
        for (VisibilityEnum option : VisibilityEnum.values()) {
            requests.put(option, new long[] {0L, 0L});
            students.put(option, 0L);
        }
        for (VisibilityConnectionsProjection row : changeRepository.countAnsweredRequestsByVisibility(start)) {
            VisibilityEnum option = optionOrNull(row.getVisibility());
            if (option != null) {
                requests.put(option, new long[] {valueOf(row.getAnswered()), valueOf(row.getAccepted())});
            }
        }
        for (VisibilityStudentsProjection row : changeRepository.countStudentsByVisibility()) {
            VisibilityEnum option = optionOrNull(row.getVisibility());
            if (option != null) {
                students.put(option, valueOf(row.getStudents()));
            }
        }

        long answered = requests.values().stream().mapToLong(r -> r[0]).sum();
        if (answered == 0) {
            throw new NotFoundException("No hay solicitudes de match respondidas desde la fecha indicada");
        }
        long accepted = requests.values().stream().mapToLong(r -> r[1]).sum();
        long allStudents = students.values().stream().mapToLong(Long::longValue).sum();

        // Best option: highest acceptance among the ones with enough answered requests; on a tie the first one wins
        VisibilityEnum best = null;
        double bestRate = -1;
        for (VisibilityEnum option : VisibilityEnum.values()) {
            long[] r = requests.get(option);
            double rate = percent(r[1], r[0]);
            if (r[0] >= MIN_ANSWERED && rate > bestRate) {
                best = option;
                bestRate = rate;
            }
        }
        final VisibilityEnum winner = best;

        List<VisibilityOptionStatsDTO> options = Arrays.stream(VisibilityEnum.values())
                .map(option -> {
                    long[] r = requests.get(option);
                    long count = students.get(option);
                    return new VisibilityOptionStatsDTO(option.name(), count, percent(count, allStudents),
                            r[0], r[1], percent(r[1], r[0]), option == winner);
                })
                .toList();

        log.info("Termina proceso de consultar las conexiones aceptadas por visibilidad desde {}", start);
        return new VisibilityConnectionsDTO(answered, accepted, percent(accepted, answered),
                winner != null ? winner.name() : null, options);
    }

    private static long valueOf(Long value) {
        return value != null ? value : 0L;
    }

    // Part over total, from 0 to 100 (0 when the total is 0)
    private static double percent(long part, long total) {
        return total == 0 ? 0.0 : (double) part / total * 100;
    }

    // Option saved in the tables, or null if the name is not known (it is skipped)
    private static VisibilityEnum optionOrNull(String name) {
        try {
            return name != null ? VisibilityEnum.valueOf(name) : null;
        } catch (IllegalArgumentException e) {
            log.warn("Visibilidad desconocida en la tabla: {}", name);
            return null;
        }
    }

    // ================== END BQ 20 INDIVIDUAL TYPE 3 ==================

    // EVERYONE, CAREER or FRIENDS, without caring about upper or lower case
    static VisibilityEnum parseVisibility(String visibility) {
        if (visibility != null) {
            for (VisibilityEnum value : VisibilityEnum.values()) {
                if (value.name().equalsIgnoreCase(visibility.trim())) {
                    return value;
                }
            }
        }
        throw new IllegalArgumentException("La visibilidad debe ser EVERYONE, CAREER o FRIENDS");
    }

    // The phone time when it is believable (not in the future, not older than 7 days), otherwise the server time
    static LocalDateTime resolveChangedAt(LocalDateTime requested, LocalDateTime now) {
        if (requested == null || requested.isAfter(now.plusMinutes(5)) || requested.isBefore(now.minus(MAX_CHANGE_AGE))) {
            return now;
        }
        return requested;
    }

    private static VisibilityDTO toDto(VisibilitySettingModel setting) {
        return new VisibilityDTO(setting.getVisibility().name(), setting.getUpdatedAt());
    }
}
