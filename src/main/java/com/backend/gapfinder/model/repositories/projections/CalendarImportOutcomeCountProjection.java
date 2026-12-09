package com.backend.gapfinder.model.repositories.projections;

// Projection with the number of Google Calendar imports that ended with one outcome (BQ 18)
public interface CalendarImportOutcomeCountProjection {

    // Name of the outcome (CalendarImportOutcomeEnum), e.g. 'SUCCESS' or 'AUTH_EXPIRED'
    String getOutcome();

    // Imports that ended with that outcome in the period
    Long getAttempts();
}
