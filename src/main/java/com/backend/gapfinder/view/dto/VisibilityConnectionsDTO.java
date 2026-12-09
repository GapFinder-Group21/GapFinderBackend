package com.backend.gapfinder.view.dto;

import java.util.List;

// DTO with the answer of BQ 20: which visibility option leads to the most accepted connections
public record VisibilityConnectionsDTO(

    // Answered match requests in the period
    long answered,

    // Accepted match requests in the period
    long accepted,

    // Accepted over answered for all the options, from 0 to 100
    double acceptanceRatePercent,

    // Option with the highest acceptance rate among the ones with at least 5 answered requests (null if none)
    String bestVisibility,

    // The three options in a fixed order (EVERYONE, CAREER, FRIENDS), the ones without requests too
    List<VisibilityOptionStatsDTO> options
) {}
