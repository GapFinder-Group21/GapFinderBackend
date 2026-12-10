package com.backend.gapfinder.view.dto.requests;

import java.time.LocalDateTime;

import lombok.Data;

// Body of PUT /walk-paces/user/{userId}/{clientId} (BQ 21 INDIVIDUAL TYPE 2): one walk measured by the app
@Data
public class WalkPaceRequest {

    // Meters walked while moving (GPS)
    private Double meters;

    // Seconds spent moving
    private Double seconds;

    // Pace the compass was using for the walking time during the walk
    private Double usedPaceMps;

    // When the walk ended (local date time of the phone)
    private LocalDateTime occurredAt;
}
