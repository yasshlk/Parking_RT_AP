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

    /** Position (absente si la source ne la fournit pas). */
    Location location;

    /** Places libres (null = inconnu, différent de 0 = complet). */
    Integer freeSpaces;

    /** Capacité. */
    Integer capacity;

    /** Date de mise à jour. */
    Instant updatedAt;
}

