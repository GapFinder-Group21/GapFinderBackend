package com.backend.gapfinder.model.repositories;

import com.backend.gapfinder.model.models.GapReminderModel;
import com.backend.gapfinder.model.repositories.projections.GapReminderTimingProjection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// Repository of the gap reminders reported by the app (BQ 19 INDIVIDUAL TYPE 3)
@Repository
public interface GapReminderRepository extends JpaRepository<GapReminderModel, Long> {

    // The reminder of this user with this client id, if it was already reported
    Optional<GapReminderModel> findByUserIdAndClientId(Long userId, String clientId);

    // BQ 19 INDIVIDUAL TYPE 3
    // Reminders shown since the given date per timing: how many were shown, how many were opened and the median
    // minutes until the tap (percentile_cont skips the nulls, so only the opened ones count for the median).
    // Timings without reminders do not appear in the result (the service adds them with 0)
    @Query(value = """
        SELECT r.timing AS "timing",
            CAST(COUNT(*) AS bigint) AS "shown",
            CAST(COUNT(r.opened_at) AS bigint) AS "opened",
            CAST(percentile_cont(0.5) WITHIN GROUP (ORDER BY EXTRACT(EPOCH FROM (r.opened_at - r.shown_at)) / 60)
                AS double precision) AS "medianMinutesToOpen"
        FROM gap_reminders r
        WHERE r.shown_at >= :since
        GROUP BY r.timing
        """, nativeQuery = true)
    List<GapReminderTimingProjection> summarizeByTiming(@Param("since") LocalDateTime since);
}
