package com.yassine.nearbyparkings;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.jayway.jsonpath.JsonPath;

/** Application complète branchée sur une fausse source de Poitiers. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class NearbyParkingsApplicationTest {

    private static final String SEARCH =
            "/api/v1/parkings?city=poitiers&latitude=46.5802&longitude=0.3404&radius=2000";

    private static final WireMockServer SOURCE = new WireMockServer(WireMockConfiguration.options().dynamicPort());

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private CacheManager cacheManager;

    @BeforeAll
    static void startSource() {
        SOURCE.start();
    }

    @AfterAll
    static void stopSource() {
        SOURCE.stop();
    }

    @DynamicPropertySource
    static void sourceUrl(DynamicPropertyRegistry registry) {
        registry.add("parking.sources.poitiers.url", () -> SOURCE.baseUrl() + "/lines");
    }

    @BeforeEach
    void resetSourceAndCache() {
        SOURCE.resetAll();
        SOURCE.stubFor(get(urlPathEqualTo("/lines")).willReturn(aResponse()
                .withHeader("Content-Type", "application/json")
                .withBody("""
                        {"total": 2, "results": [
                          {"Id": 3, "Nom": "THEATRE", "Capacite": 320, "Places": 103,
                           "_geopoint": "46.58383455409422, 0.33779491061805567",
                           "Dernière_mise_à_jour_Base": "2026-11-30T21:31:10.000Z"},
                          {"Id": 5, "Nom": "GARE EFFIA", "Capacite": 480, "Places": 310}]}
                        """)));
        Objects.requireNonNull(cacheManager.getCache("parkings")).clear();
    }

    @Test
    void shouldFindTheParkingsNearAPosition() {
        ResponseEntity<String> response = restTemplate.getForEntity(SEARCH, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<String> names = JsonPath.read(response.getBody(), "$[*].name");
        assertThat(names).containsExactly("THEATRE");
    }

    @Test
    void shouldCallTheSourceOnceForRepeatedSearches() {
        restTemplate.getForEntity(SEARCH, String.class);
        restTemplate.getForEntity(SEARCH, String.class);

        SOURCE.verify(1, getRequestedFor(urlPathEqualTo("/lines")));
    }

    @Test
    void shouldAnswerServiceUnavailableWhenTheSourceFails() {
        SOURCE.stubFor(get(urlPathEqualTo("/lines")).willReturn(aResponse().withStatus(500)));

        ResponseEntity<String> response = restTemplate.getForEntity(SEARCH, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void shouldAnswerNotFoundForAnUnknownCity() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/api/v1/parkings?city=atlantis&latitude=46.5&longitude=0.3", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldExposeTheOpenApiDocumentation() {
        ResponseEntity<String> response = restTemplate.getForEntity("/v3/api-docs", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("/api/v1/parkings");
    }

    @Test
    void shouldBeHealthy() {
        ResponseEntity<String> response = restTemplate.getForEntity("/actuator/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("\"status\":\"UP\"");
    }
}
