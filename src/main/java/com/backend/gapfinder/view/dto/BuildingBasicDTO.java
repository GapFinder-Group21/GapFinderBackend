package com.backend.gapfinder.view.dto;

import lombok.Data;
import org.locationtech.jts.geom.Point;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
public class BuildingBasicDTO {

    // Unique building identifier
    private Long id;

    // Name of the campus building
    private String name;

    
    // Geographic point representing the location of the building
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Point location;

    // Radius in meters defining the coverage area around the building
    private double radiusMeters;

    // Latitude of the building point (location.y). Only sent in the responses: the app needs it to point the
    // table compass (Sprint 2, Nicolás Godoy). It is never read from a request, location stays the input
    @JsonProperty(value = "latitude", access = JsonProperty.Access.READ_ONLY)
    public Double getLatitude() {
        return location != null ? location.getY() : null;
    }

    // Longitude of the building point (location.x). Only sent in the responses, like the latitude
    @JsonProperty(value = "longitude", access = JsonProperty.Access.READ_ONLY)
    public Double getLongitude() {
        return location != null ? location.getX() : null;
    }
}
