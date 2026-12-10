package com.backend.gapfinder.model.repositories.projections;

// Projection with the number of walks of one pace range (BQ 21)
public interface WalkPaceRangeProjection {

    // Key of the range (SLOW, RELAXED, BRISK or FAST)
    String getPaceRange();

    // Walks of that range in the period
    Long getWalks();
}
