package com.backend.gapfinder.model.repositories.projections;

// Projection with the totals of the walks of a period (BQ 21)
public interface WalkPaceSummaryProjection {

    // Walks in the period
    Long getWalks();

    // Different students that walked
    Long getStudents();

    // Average pace of the walks, in meters per second
    Double getAveragePace();

    // Average error of the walking time estimated with the fixed pace, as a percentage of the real time
    Double getDefaultError();

    // Average error of the walking time estimated with the pace the app was using, as a percentage of the real time
    Double getLearnedError();
}
