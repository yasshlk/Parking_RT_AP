package com.yassine.nearbyparkings.domain.model;

import com.yassine.nearbyparkings.domain.exception.InvalidCriteriaException;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@EqualsAndHashCode
public final class Location {

    /** Latitude maximale. */
    private static final double MAX_LATITUDE = 90;

    /** Longitude maximale. */
    private static final double MAX_LONGITUDE = 180;


    /** Latitude. */
    private final double latitude;

    /** Longitude. */
    private final double longitude;

    public Location(double latitude, double longitude) {
        // Validation des coordonnées
        if (Double.isNaN(latitude) || Math.abs(latitude) > MAX_LATITUDE) {
            throw new InvalidCriteriaException("latitude doit être entre -90 et 90: " + latitude);
        }
        if (Double.isNaN(longitude) || Math.abs(longitude) > MAX_LONGITUDE) {
            throw new InvalidCriteriaException("longitude doit être entre -180 et 180: " + longitude);
        }
        
        this.latitude = latitude;
        this.longitude = longitude;
    }
}