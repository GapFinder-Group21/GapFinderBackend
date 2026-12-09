package com.backend.gapfinder.model.models;

import com.backend.gapfinder.model.enums.VisibilityEnum;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

// Sprint 4 (Nicolás Godoy): the visibility a student has now. One row per student; a student without a row
// has EVERYONE, so the students who never opened the option (and the Flutter app) keep working as before
@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@Table(name = "visibility_settings")
public class VisibilitySettingModel extends BaseModel {

    // Student who owns the setting
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private UserModel user;

    // Who can find the student as a match candidate
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private VisibilityEnum visibility;

    // When the student made the last change (phone time when believable)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
