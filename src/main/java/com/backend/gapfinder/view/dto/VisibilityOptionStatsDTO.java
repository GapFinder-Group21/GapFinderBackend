package com.backend.gapfinder.view.dto;

// DTO with the students and the match requests of one visibility option (BQ 20)
public record VisibilityOptionStatsDTO(

    // EVERYONE, CAREER or FRIENDS
    String visibility,

    // Students with this option now
    long students,

    // Share of all the students, from 0 to 100
    double studentsPercent,

    // Match requests answered by students who had this option when the request was made
    long answered,

    // Of those, the ones accepted
    long accepted,

    // Accepted over answered, from 0 to 100 (0 if none was answered)
    double acceptanceRatePercent,

    // Whether this option has the highest acceptance rate among the ones with at least 5 answered requests
    boolean best
) {}
