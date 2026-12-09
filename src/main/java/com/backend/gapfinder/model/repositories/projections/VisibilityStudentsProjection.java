package com.backend.gapfinder.model.repositories.projections;

// Projection with how many students have one visibility option now (BQ 20)
public interface VisibilityStudentsProjection {

    // 'EVERYONE', 'CAREER' or 'FRIENDS'
    String getVisibility();

    // Students with that option
    Long getStudents();
}
