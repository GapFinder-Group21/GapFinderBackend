package com.backend.gapfinder.model.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

// BQ 21 INDIVIDUAL TYPE 2 (Nicolás Godoy): one walk towards a table that the app measured with the GPS of the phone.
// The app learns the walking pace of each student from these walks and uses it for the walking time of the compass;
// every walk is reported here so the dashboard can compare the learned pace with the fixed one
@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Table(
    name = "walk_paces",
    // One row per walk: the app queue can send the same report twice and it is saved once
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "client_id"}),
    indexes = @Index(name = "idx_walk_paces_occurred_at", columnList = "occurred_at")
)
public class WalkPaceModel extends BaseModel {

    // Student who walked
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private UserModel user;

    // Id the app generated for the walk (UUID)
    @Column(name = "client_id", nullable = false, length = 64)
    private String clientId;

    // Pace measured in this walk, in meters per second (only the time the student was moving counts)
    @Column(name = "pace_mps", nullable = false)
    private double paceMps;

    // Meters walked while moving
    @Column(nullable = false)
    private double meters;

    // Seconds spent moving
    @Column(nullable = false)
    private double seconds;

    // Pace the compass was using to estimate the walking time during this walk (the learned one, or the fixed
    // 1.2 m/s while the app has not learned anything yet)
    @Column(name = "used_pace_mps", nullable = false)
    private double usedPaceMps;

    // When the walk ended (local time of the phone)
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
