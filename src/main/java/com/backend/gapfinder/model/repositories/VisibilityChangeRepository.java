package com.backend.gapfinder.model.repositories;

import com.backend.gapfinder.model.models.VisibilityChangeModel;
import com.backend.gapfinder.model.repositories.projections.VisibilityConnectionsProjection;
import com.backend.gapfinder.model.repositories.projections.VisibilityStudentsProjection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

// Repository of the history of visibility changes (Sprint 4, Nicolás Godoy)
@Repository
public interface VisibilityChangeRepository extends JpaRepository<VisibilityChangeModel, Long> {

    // BQ 20 INDIVIDUAL TYPE 3
    // Answered match requests since :since per visibility of the student who received them, with how many were
    // accepted. The visibility is the one the receiver had when the request was made (the last change before it,
    // EVERYONE if there was none), not the one they have today.
    // Same rules as BQ 8: a REJECTED request only counts if responded_at is set (someone answered it), PENDING ones
    // have no answer yet, and old rows without created_at fall back to start_time
    // Options without requests do not appear in the result (the service adds them with 0)
    @Query(value = """
        SELECT COALESCE(v.visibility, 'EVERYONE') AS "visibility",
            CAST(COUNT(*) AS bigint) AS "answered",
            CAST(SUM(CASE WHEN m.status IN ('ACCEPTED', 'COMPLETED') THEN 1 ELSE 0 END) AS bigint) AS "accepted"
        FROM matches m
        JOIN gaps ag ON ag.id = m.acceptor_gap_id
        LEFT JOIN LATERAL (
            SELECT vc.visibility
            FROM visibility_changes vc
            WHERE vc.user_id = ag.user_id
              AND vc.changed_at <= COALESCE(m.created_at, m.start_time)
            ORDER BY vc.changed_at DESC, vc.id DESC
            LIMIT 1
        ) v ON TRUE
        WHERE (m.status IN ('ACCEPTED', 'COMPLETED') OR (m.status = 'REJECTED' AND m.responded_at IS NOT NULL))
          AND COALESCE(m.created_at, m.start_time) >= :since
        GROUP BY 1
        """, nativeQuery = true)
    List<VisibilityConnectionsProjection> countAnsweredRequestsByVisibility(@Param("since") LocalDateTime since);

    // BQ 20: how many students have each option now (a student without a setting has EVERYONE)
    @Query(value = """
        SELECT COALESCE(vs.visibility, 'EVERYONE') AS "visibility",
            CAST(COUNT(*) AS bigint) AS "students"
        FROM users u
        LEFT JOIN visibility_settings vs ON vs.user_id = u.id
        GROUP BY 1
        """, nativeQuery = true)
    List<VisibilityStudentsProjection> countStudentsByVisibility();
}
