package com.backend.gapfinder.model.repositories;

import com.backend.gapfinder.model.models.CalendarImportAttemptModel;
import com.backend.gapfinder.model.repositories.projections.CalendarImportOutcomeCountProjection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

// Repository of the Google Calendar import attempts (BQ 18 INDIVIDUAL TYPE 1)
@Repository
public interface CalendarImportAttemptRepository extends JpaRepository<CalendarImportAttemptModel, Long> {

    // BQ 18 INDIVIDUAL TYPE 1
    // Imports per outcome since the given date (by when the import happened).
    // Outcomes without imports do not appear in the result (the service adds them with 0)
    @Query(value = """
        SELECT a.outcome AS "outcome",
            CAST(COUNT(*) AS bigint) AS "attempts"
        FROM calendar_import_attempts a
        WHERE a.occurred_at >= :since
        GROUP BY a.outcome
        """, nativeQuery = true)
    List<CalendarImportOutcomeCountProjection> countByOutcome(@Param("since") LocalDateTime since);
}
