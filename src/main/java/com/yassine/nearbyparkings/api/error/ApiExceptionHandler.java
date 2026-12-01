package com.yassine.nearbyparkings.api.error;

import org.springframework.http.HttpHeaders;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.yassine.nearbyparkings.domain.exception.InvalidCriteriaException;
import com.yassine.nearbyparkings.domain.exception.ParkingSourceUnavaibleException;
import com.yassine.nearbyparkings.domain.exception.UnknowCityException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    /** Ville demandée absente de la liste des villes supportées : 404. */
    @ExceptionHandler(UnknowCityException.class)
    ResponseEntity<ApiErrorResponse> handleUnknownCity(UnknowCityException e, WebRequest request) {
        return error(HttpStatus.NOT_FOUND, e.getMessage(), List.of(), request);
    }

    /** Critère de recherche invalide détecté par le domaine (coordonnées, rayon, limite, ville) : 400. */
    @ExceptionHandler(InvalidCriteriaException.class)
    ResponseEntity<ApiErrorResponse> handleInvalidCriteria(InvalidCriteriaException e, WebRequest request) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage(), List.of(), request);
    }

    /**
     * Source open data en panne, trop lente ou qui renvoie une réponse illisible : 503.
     * L'erreur est tracée avec sa cause, car le client ne reçoit que le message général.
     */
    @ExceptionHandler(ParkingSourceUnavaibleException.class)
    ResponseEntity<ApiErrorResponse> handleSourceUnavailable(ParkingSourceUnavaibleException e,
            WebRequest request) {
        log.error("Parking source unavailable", e);
        return error(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage(), List.of(), request);
    }

    /**
     * Paramètres de la requête hors contraintes de validation (latitude, longitude, radius, limit, city) : 400.
     * Le champ {@code violations} liste chaque paramètre en erreur, au format {@code "nomDuParamètre: message"}.
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<String> violations = e.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> result.getMethodParameter().getParameterName() + ": "
                                + error.getDefaultMessage()))
                .toList();
        return body(status, "Invalid request parameters", violations, request);
    }

    /**
     * Point de passage commun des autres erreurs gérées par la classe parente (paramètre manquant, mauvais type...).
     * Remplace le corps {@link ProblemDetail} par défaut de Spring par notre {@link ApiErrorResponse}.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String message = body instanceof ProblemDetail problem && problem.getDetail() != null
                ? problem.getDetail()
                : e.getMessage();
        return body(status, message, List.of(), request);
    }

    /** Réponse d'erreur typée, utilisée par les handlers de cette classe. */
    private ResponseEntity<ApiErrorResponse> error(HttpStatus status, String message, List<String> violations,
            WebRequest request) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(toResponse(status, message, violations, request));
    }

    /** Même réponse, au type {@code Object} imposé par les méthodes de la classe parente. */
    private ResponseEntity<Object> body(HttpStatusCode status, String message, List<String> violations,
            WebRequest request) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(toResponse(status, message, violations, request));
    }

    private ApiErrorResponse toResponse(HttpStatusCode status, String message, List<String> violations,
            WebRequest request) {
        return ApiErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(HttpStatus.valueOf(status.value()).getReasonPhrase())
                .message(message)
                .path(request instanceof ServletWebRequest servletRequest
                        ? servletRequest.getRequest().getRequestURI()
                        : null)
                .violations(violations)
                .build();
    }
}
