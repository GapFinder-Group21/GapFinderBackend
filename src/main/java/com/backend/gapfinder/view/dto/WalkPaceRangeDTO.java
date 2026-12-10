package com.backend.gapfinder.view.dto;

// DTO with the walks of one pace range (BQ 21)
public record WalkPaceRangeDTO(

    // SLOW (under 0.9 m/s), RELAXED (0.9 to 1.2), BRISK (1.2 to 1.5) or FAST (1.5 or more)
    String range,

    // Walks of that range in the period
    long walks,

    // Share of all the walks, from 0 to 100
    double percent
) {}
