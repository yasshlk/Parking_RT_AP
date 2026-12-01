package com.yassine.nearbyparkings.api.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
@Schema(description = "Parking proche de la position demandée")
public class NearbyParkingResponse {

    /** Id du parking. */
    @Schema(description = "Id du parking, unique dans sa ville", example = "3")
    String id;

    /** Nom du parking. */
    @Schema(description = "Nom du parking", example = "THEATRE")
    String name;

    /** Ville. */
    @Schema(description = "Ville du parking", example = "poitiers")
    String city;

    /** Latitude. */
    @Schema(description = "Latitude du parking, en degrés décimaux", example = "46.5838")
    double latitude;

    /** Longitude. */
    @Schema(description = "Longitude du parking, en degrés décimaux", example = "0.3377")
    double longitude;

    /** Places libres. */
    @Schema(description = "Nombre de places libres en temps réel. Absent si la source ne le fournit pas",
            example = "103", nullable = true)
    Integer freeSpaces;

    /** Capacité. */
    @Schema(description = "Capacité totale. Absente si la source ne la fournit pas",
            example = "320", nullable = true)
    Integer capacity;

    /** Distance en mètres. */
    @Schema(description = "Distance à vol d'oiseau depuis la position demandée, en mètres", example = "412.7")
    double distanceMeters;

    /** Date de mise à jour. */
    @Schema(description = "Date de dernière mise à jour des places par la source (UTC)",
            example = "2026-11-30T21:31:10Z", nullable = true)
    Instant updatedAt;
    
}