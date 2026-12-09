package com.backend.gapfinder.view.dto;

import java.time.LocalDateTime;

// Visibility of a student (Sprint 4, Nicolás Godoy)
public record VisibilityDTO(

    // EVERYONE, CAREER or FRIENDS
    String visibility,

    // When it was changed for the last time (null if the student never changed it: EVERYONE by default)
    LocalDateTime updatedAt
) {}
