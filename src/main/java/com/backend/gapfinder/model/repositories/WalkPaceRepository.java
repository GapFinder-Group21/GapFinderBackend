package com.backend.gapfinder.model.repositories;

import com.backend.gapfinder.model.models.WalkPaceModel;
import com.backend.gapfinder.model.repositories.projections.WalkPaceRangeProjection;
import com.backend.gapfinder.model.repositories.projections.WalkPaceSummaryProjection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// Repository of the walks reported by the app (BQ 21 INDIVIDUAL TYPE 2)
@Repository
public interface WalkPaceRepository extends JpaRepository<WalkPaceModel, Long> {

    // The walk of this user with this client id, if it was already reported
    Optional<WalkPaceModel> findByUserIdAndClientId(Long userId, String clientId);

    // BQ 21 INDIVIDUAL TYPE 2
    // Totals of the walks since the given date. The error of an estimate is how far the estimated time
    // (meters / pace) is from the real time, over the real time: with the fixed pace and with the pace the app used.
    // The average comes from a query without GROUP BY, so it always returns one row (with nulls if there are no walks)
    @Query(value = """
        SELECT CAST(COUNT(*) AS bigint) AS "walks",
            CAST(COUNT(DISTINCT w.user_id) AS bigint) AS "students",
            CAST(AVG(w.pace_mps) AS double precision) AS "averagePace",
            CAST(AVG(100.0 * ABS(w.seconds - w.meters / :defaultPace) / w.seconds) AS double precision) AS "defaultError",
            CAST(AVG(100.0 * ABS(w.seconds - w.meters / w.used_pace_mps) / w.seconds) AS double precision) AS "learnedError"
        FROM walk_paces w
        WHERE w.occurred_at >= :since
        """, nativeQuery = true)
    WalkPaceSummaryProjection summarize(@Param("since") LocalDateTime since, @Param("defaultPace") double defaultPace);

    // BQ 21 INDIVIDUAL TYPE 2
    // Walks per pace range since the given date. Ranges without walks do not appear (the service adds them with 0)
    @Query(value = """
        SELECT CASE
                WHEN w.pace_mps < 0.9 THEN 'SLOW'
                WHEN w.pace_mps < 1.2 THEN 'RELAXED'
                WHEN w.pace_mps < 1.5 THEN 'BRISK'
                ELSE 'FAST'
            END AS "paceRange",
            CAST(COUNT(*) AS bigint) AS "walks"
        FROM walk_paces w
        WHERE w.occurred_at >= :since
        GROUP BY 1
        """, nativeQuery = true)
    List<WalkPaceRangeProjection> countByRange(@Param("since") LocalDateTime since);
}
