package com.backend.gapfinder.model.repositories.projections;

// Projection with the answered match requests received by students with one visibility option (BQ 20)
public interface VisibilityConnectionsProjection {

    // 'EVERYONE', 'CAREER' or 'FRIENDS'
    String getVisibility();

    // Match requests that the student answered (accepted or rejected)
    Long getAnswered();

    // Match requests that the student accepted (ACCEPTED or COMPLETED)
    Long getAccepted();
}
