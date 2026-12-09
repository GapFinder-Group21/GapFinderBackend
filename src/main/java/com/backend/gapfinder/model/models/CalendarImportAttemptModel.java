package com.backend.gapfinder.model.models;

import com.backend.gapfinder.model.enums.CalendarImportOutcomeEnum;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

// BQ 18 INDIVIDUAL TYPE 1: one Google Calendar import and how it ended.
// The server saves one row for every import it receives (MonitoredScheduleSource) and the app adds the imports
// that never reached the server (POST /calendar-import-failures), so every attempt is counted once
@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Table(
    name = "calendar_import_attempts",
    indexes = @Index(name = "idx_calendar_import_attempts_occurred_at", columnList = "occurred_at")
)
public class CalendarImportAttemptModel extends BaseModel {

    // Student who started the import
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private UserModel user;

    // How the import ended (SUCCESS or the kind of failure)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private CalendarImportOutcomeEnum outcome;

    // true when the app reported it (the request never reached the server), false when the server saw it
    @Column(name = "reported_by_app", nullable = false)
    private boolean reportedByApp;

    // HTTP code of the error, when there was one (Google's code or the one the app received)
    @Column(name = "http_status")
    private Integer httpStatus;

    // Short technical detail of the error, to help the developers (at most 300 characters)
    @Column(length = 300)
    private String detail;

    // When the import happened (for the app reports, the phone time)
    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    // When the server saved the row
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Sets the saving time before inserting
    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
