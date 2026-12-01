package com.yassine.nearbyparkings.domain.model;

import java.time.Instant;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Parking {

    /** Id du parking. */
    String id;

    /** Nom du parking. */
    String name;

    /** Ville. */
    String city;

    /** Position  */
    Location location;

    /** Places libres  */
    Integer freeSpaces;

    /** Capacité. */
    Integer capacity;

    /** Date de mise à jour. */
    Instant updatedAt;
}

