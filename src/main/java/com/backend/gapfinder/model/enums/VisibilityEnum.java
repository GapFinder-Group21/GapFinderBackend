package com.backend.gapfinder.model.enums;

// Sprint 4 (Nicolás Godoy): who can find a student as a match candidate (Sprint 1, PAS 8 and functional scenario 6).
// Friends always see each other: the three options only change what the other students see
public enum VisibilityEnum {

    // Any student whose gap overlaps (the behavior the app had before)
    EVERYONE,

    // Only students of the same career, plus friends
    CAREER,

    // Only friends
    FRIENDS
}
