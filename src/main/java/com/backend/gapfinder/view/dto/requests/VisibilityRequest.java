package com.backend.gapfinder.view.dto.requests;

import java.time.LocalDateTime;

import lombok.Data;

// Body of PUT /visibility/user/{userId} (Sprint 4, Nicolás Godoy)
@Data
public class VisibilityRequest {

    // "EVERYONE", "CAREER" or "FRIENDS". A String and not the enum, so a wrong value is a clear 400
    private String visibility;

    // When the student made the change on the phone. A change queued offline arrives later, and this time
    // decides which change is the newest (last write wins)
    private LocalDateTime changedAt;
}
