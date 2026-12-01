package com.yassine.nearbyparkings.api.error;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;

/** Corps JSON renvoyé par l'API pour toutes les erreurs (400, 404, 503...). */
@Value
@Builder
@Schema(description = "Erreur renvoyée par l'API, au format JSON")
public class ApiErrorResponse {

    /** Date et heure de l'erreur (UTC). */
    @Schema(description = "Date et heure de l'erreur (UTC)", example = "2026-12-01T10:54:39Z")
    Instant timestamp;

    /** Code HTTP. */
    @Schema(description = "Code HTTP de l'erreur", example = "400")
    int status;

    /** Libellé du code HTTP. */
    @Schema(description = "Libellé du code HTTP", example = "Bad Request")
    String error;

    /** Explication de l'erreur. */
    @Schema(description = "Explication de l'erreur", example = "Invalid request parameters")
    String message;

    /** Chemin de la requête en erreur. */
    @Schema(description = "Chemin de la requête en erreur", example = "/api/v1/parkings")
    String path;

    /** Détail par paramètre invalide. Absent quand l'erreur ne concerne pas la validation des paramètres. */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    @Schema(description = "Un message par paramètre invalide, au format \"paramètre: message\". "
            + "Présent seulement pour les erreurs de validation",
            example = "[\"latitude: doit être inférieur ou égal à 90\"]")
    List<String> violations;
}