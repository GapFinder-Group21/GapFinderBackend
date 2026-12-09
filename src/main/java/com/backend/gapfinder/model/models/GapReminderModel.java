package com.backend.gapfinder.model.models;

import com.backend.gapfinder.model.enums.GapReminderTimingEnum;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

// BQ 19 INDIVIDUAL TYPE 3 (Nicolás Godoy): one gap reminder that the app showed, and whether the student opened it.
// The app plans and shows the reminders by itself (local notifications) and reports them here
@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Table(
    name = "gap_reminders",
    // One row per reminder: the app queue can send the same report twice and it is saved once
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "client_id"}),
    indexes = @Index(name = "idx_gap_reminders_shown_at", columnList = "shown_at")
)
public class GapReminderModel extends BaseModel {

    // Student who received the reminder
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private UserModel user;

    // Id the app generated for the reminder (UUID)
    @Column(name = "client_id", nullable = false, length = 64)
    private String clientId;

    // Start of the gap the reminder was about
    @Column(name = "gap_start", nullable = false)
    private LocalDateTime gapStart;

    // Minutes after the gap start at which the reminder was planned
    @Column(name = "offset_minutes", nullable = false)
    private Integer offsetMinutes;

    // Where that time came from (USER, GLOBAL, DEFAULT or START)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private GapReminderTimingEnum timing;

    // When the phone showed the notification
    @Column(name = "shown_at", nullable = false)
    private LocalDateTime shownAt;

    // When the student tapped it (null if they never did)
    @Column(name = "opened_at")
    private LocalDateTime openedAt;

    // When the server saved the reminder for the first time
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
