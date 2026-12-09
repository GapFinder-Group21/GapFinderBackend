package com.backend.gapfinder.model.models;

import com.backend.gapfinder.model.enums.VisibilityEnum;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

// Sprint 4 (Nicolás Godoy): history of the visibility changes. BQ 20 needs to know which option a student had when
// each match request arrived, not only the option they have today
@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@Table(
    name = "visibility_changes",
    indexes = @Index(name = "idx_visibility_changes_user_changed", columnList = "user_id, changed_at")
)
public class VisibilityChangeModel extends BaseModel {

    // Student who changed the option
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private UserModel user;

    // Option chosen in this change
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private VisibilityEnum visibility;

    // From when the option applies
    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;
}
