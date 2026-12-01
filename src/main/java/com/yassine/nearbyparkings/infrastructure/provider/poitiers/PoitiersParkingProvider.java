package com.yassine.nearbyparkings.infrastructure.provider.poitiers;

import java.net.URI;
import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yassine.nearbyparkings.domain.exception.ParkingSourceUnavaibleException;
import com.yassine.nearbyparkings.domain.model.Parking;
import com.yassine.nearbyparkings.domain.model.out.ParkingProvider;

import lombok.extern.slf4j.Slf4j;

/** Parkings de Poitiers, lus depuis l'open data de Grand Poitiers. */
@Slf4j
@Component
public class PoitiersParkingProvider implements ParkingProvider {

    public static final String CITY_ID = "poitiers";
    private static final String CACHE_NAME = "parkings";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final PoitiersProperties properties;
    private final PoitiersParkingMapper mapper;

    public PoitiersParkingProvider(RestClient.Builder restClientBuilder, ObjectMapper objectMapper,
            PoitiersProperties properties, PoitiersParkingMapper mapper) {
        this.restClient = restClientBuilder.build();
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.mapper = mapper;
    }

    @Override
    public String getCityId() {
        return CITY_ID;
    }

    @Override
    @Cacheable(cacheNames = CACHE_NAME, key = "'" + CITY_ID + "'")
    public List<Parking> fetchParkings() {
        log.info("Appel de la source de Poitiers");
        JsonNode response = callSource();
        List<PoitiersParkingDto> results = readResults(response);

        List<Parking> parkings = results.stream().map(mapper::toParking).toList();
        log.info("{} parkings reçus de la source de Poitiers", parkings.size());
        return parkings;
    }

    private JsonNode callSource() {
        URI uri = UriComponentsBuilder.fromUriString(properties.getUrl())
                .queryParam("size", properties.getMaxResults())
                .build()
                .toUri();
        try {
            return restClient.get().uri(uri).retrieve().body(JsonNode.class);
        } catch (RestClientException e) {
            log.error("Source de Poitiers indisponible", e);
            throw new ParkingSourceUnavaibleException(CITY_ID);
        }
    }

    private List<PoitiersParkingDto> readResults(JsonNode response) {
        if (response == null || !response.path("results").isArray()) {
            return List.of();
        }
        List<PoitiersParkingDto> results = objectMapper.convertValue(response.get("results"),
                new TypeReference<List<PoitiersParkingDto>>() { });
        int total = response.path("total").asInt();
        if (total > results.size()) {
            log.warn("La source contient {} parkings et seuls {} sont lus, max-results est trop bas",
                    total, results.size());
        }
        return results;
    }
}
