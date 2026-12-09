package com.backend.gapfinder.view.dto;

import java.util.List;

// DTO with the answer of BQ 18: how often the Google Calendar import fails and which failure is the most common
public record CalendarImportFailureStatsDTO(

    // All the imports of the period: the ones the server saw plus the ones that only the app saw
    long attempts,

    // Imports that did not end in SUCCESS
    long failures,

    // Failures over all the imports, from 0 to 100
    double failurePercent,

    // Most common failure (null if every import worked)
    String topFailure,

    // Share of the failures that are the top failure, from 0 to 100 (0 if there are no failures)
    double topFailureSharePercent,

    // Failures that only the app saw (APP_NETWORK + APP_TIMEOUT): the server never received the request
    long reportedByApp,

    // Every outcome in a fixed order (SUCCESS first), the ones without imports too
    List<CalendarImportOutcomeDTO> outcomes
) {}
