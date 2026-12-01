package com.yassine.nearbyparkings.api.rest;

import com.yassine.nearbyparkings.api.dto.NearbyParkingResponse;
import com.yassine.nearbyparkings.api.error.ApiErrorResponse;
import com.yassine.nearbyparkings.api.mapper.NearbyParkingResponseMapper;
import com.yassine.nearbyparkings.domain.model.Location;
import com.yassine.nearbyparkings.service.NearbyParkingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/parkings")
@RequiredArgsConstructor
@Tag(name = "Parkings", description = "Recherche des parkings proches d'une position, avec les places libres en temps réel")
public class ParkingController {

    static final String DEFAULT_RADIUS_METERS = "1000";
    static final String DEFAULT_LIMIT = "20";
    static final int MAX_RADIUS_METERS = 10_000;
    static final int MAX_LIMIT = 100;

    private final NearbyParkingsService nearbyParkingsService;
    private final NearbyParkingResponseMapper mapper;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Rechercher les parkings proches d'une position",
            description = """
                    Retourne les parkings situés dans le rayon demandé autour de la position, \
                    **du plus proche au plus éloigné**, avec leur nombre de places libres en temps réel.

                    - Aucun corps de requête : tous les paramètres passent dans l'URL (méthode GET).
                    - Les parkings dont la position est inconnue ne sont jamais retournés.
                    - La ville est obligatoire : le client indique dans quelle ville chercher.
                    - Les données sont mises en cache 60 secondes : `updatedAt` indique la fraîcheur réelle.
                    - Une liste vide (`[]`) avec le code 200 signifie qu'aucun parking n'est dans le rayon.""")
    @ApiResponse(
            responseCode = "200",
            description = "Liste des parkings trouvés, triée par distance croissante (vide si aucun)",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    array = @ArraySchema(schema = @Schema(implementation = NearbyParkingResponse.class)),
                    examples = @ExampleObject(name = "Deux parkings trouvés", value = """
                            [
                              {
                                "id": "2",
                                "name": "HOTEL DE VILLE",
                                "city": "poitiers",
                                "latitude": 46.5793,
                                "longitude": 0.3385,
                                "freeSpaces": 201,
                                "capacity": 625,
                                "distanceMeters": 171.7,
                                "updatedAt": "2026-12-01T10:54:39Z"
                              },
                              {
                                "id": "3",
                                "name": "THEATRE",
                                "city": "poitiers",
                                "latitude": 46.5838,
                                "longitude": 0.3377,
                                "freeSpaces": 17,
                                "capacity": 320,
                                "distanceMeters": 450.5,
                                "updatedAt": "2026-12-01T10:54:40Z"
                              }
                            ]""")))
    @ApiResponse(
            responseCode = "400",
            description = "Paramètre obligatoire manquant (dont `city`), de mauvais type ou hors limites. "
                    + "`violations` liste chaque paramètre en erreur",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiErrorResponse.class),
                    examples = @ExampleObject(name = "Latitude hors limites", value = """
                            {
                              "timestamp": "2026-12-01T10:54:39Z",
                              "status": 400,
                              "error": "Bad Request",
                              "message": "Invalid request parameters",
                              "path": "/api/v1/parkings",
                              "violations": ["latitude: doit être inférieur ou égal à 90"]
                            }""")))
    @ApiResponse(
            responseCode = "404",
            description = "La ville demandée dans `city` n'est pas supportée",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiErrorResponse.class),
                    examples = @ExampleObject(name = "Ville inconnue", value = """
                            {
                              "timestamp": "2026-12-01T10:54:39Z",
                              "status": 404,
                              "error": "Not Found",
                              "message": "Unknown city 'atlantis'. Available cities: [poitiers]",
                              "path": "/api/v1/parkings"
                            }""")))
    @ApiResponse(
            responseCode = "503",
            description = "La source de données de la ville est indisponible (panne, délai dépassé, réponse invalide). "
                    + "Réessayer plus tard",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ApiErrorResponse.class),
                    examples = @ExampleObject(name = "Source indisponible", value = """
                            {
                              "timestamp": "2026-12-01T10:54:39Z",
                              "status": 503,
                              "error": "Service Unavailable",
                              "message": "Parking data source unavailable for city 'poitiers'",
                              "path": "/api/v1/parkings"
                            }""")))
    public List<NearbyParkingResponse> findNearby(
            @Parameter(description = "Latitude de la position de l'utilisateur, en degrés décimaux (-90 à 90)",
                    required = true, example = "46.5802")
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double latitude,

            @Parameter(description = "Longitude de la position de l'utilisateur, en degrés décimaux (-180 à 180)",
                    required = true, example = "0.3404")
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double longitude,

            @Parameter(description = "Rayon de recherche en mètres (1 à 10000). Valeur par défaut : 1000",
                    example = "1000")
            @RequestParam(defaultValue = DEFAULT_RADIUS_METERS) @Min(1) @Max(MAX_RADIUS_METERS) int radius,

            @Parameter(description = "Nombre maximum de parkings retournés (1 à 100). Valeur par défaut : 20",
                    example = "20")
            @RequestParam(defaultValue = DEFAULT_LIMIT) @Min(1) @Max(MAX_LIMIT) int limit,

            @Parameter(description = "Ville à interroger, insensible à la casse. Villes supportées : poitiers",
                    required = true, example = "poitiers")
            @RequestParam @NotBlank String city) {
        return mapper.toResponses(
                nearbyParkingsService.findNearby(new Location(latitude, longitude), radius, limit, city));
    }
}
