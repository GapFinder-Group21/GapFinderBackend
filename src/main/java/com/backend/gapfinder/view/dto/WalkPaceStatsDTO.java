package com.backend.gapfinder.view.dto;

import java.util.List;

// DTO with the answer of BQ 21: how fast the students really walk to their tables and how much the learned pace
// improves the walking time that the compass shows
public record WalkPaceStatsDTO(

    // Walks of the period
    long walks,

    // Different students that walked
    long students,

    // Average pace of the walks, in meters per second
    double averagePaceMps,

    // Fixed pace the app used before learning, in meters per second
    double defaultPaceMps,

    // Average pace over the fixed pace, in percent (positive: students walk faster than the fixed pace)
    double differencePercent,

    // Average error of the walking time with the fixed pace, as a percentage of the real time
    double defaultErrorPercent,

    // Average error of the walking time with the pace the app used (learned when it had one)
    double learnedErrorPercent,

    // The four pace ranges in a fixed order (SLOW, RELAXED, BRISK, FAST), the ones without walks too
    List<WalkPaceRangeDTO> ranges
) {}
