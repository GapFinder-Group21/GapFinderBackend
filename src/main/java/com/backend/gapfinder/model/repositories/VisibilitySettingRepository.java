package com.backend.gapfinder.model.repositories;

import com.backend.gapfinder.model.models.VisibilitySettingModel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// Repository of the current visibility of each student (Sprint 4, Nicolás Godoy)
@Repository
public interface VisibilitySettingRepository extends JpaRepository<VisibilitySettingModel, Long> {

    // The setting of the student, if they ever changed it
    Optional<VisibilitySettingModel> findByUserId(Long userId);
}
