package com.yassine.nearbyparkings.infrastructure.provider.poitiers;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.web.client.RestClient;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.yassine.nearbyparkings.domain.exception.ParkingSourceUnavaibleException;
import com.yassine.nearbyparkings.domain.model.Parking;

class PoitiersParkingProviderTest {

    private static final String PATH = "/lines";

    private static WireMockServer source;

    private PoitiersParkingProvider provider;

    @BeforeAll
    static void startSource() {
        source = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        source.start();
    }

    @AfterAll
    static void stopSource() {
        source.stop();
    }

    @BeforeEach
    void setUp() {
        source.resetAll();
        PoitiersProperties properties = new PoitiersProperties();
        properties.setUrl(source.baseUrl() + PATH);
        properties.setMaxResults(50);
        provider = new PoitiersParkingProvider(RestClient.builder(), Jackson2ObjectMapperBuilder.json().build(),
                properties, new PoitiersParkingMapperImpl());
    }

    @Test
    void shouldReadAndMapTheParkings() {
        stubSource("""
                {"total": 2, "results": [
                  {"Id": 3, "Nom": "THEATRE", "Capacite": 320, "Places": 103,
                   "_geopoint": "46.58383455409422, 0.33779491061805567",
                   "Dernière_mise_à_jour_Base": "2026-11-30T21:31:10.000Z", "_id": "x", "_score": null},
                  {"Id": 5, "Nom": "GARE EFFIA", "Capacite": 480, "Places": 310}]}
                """);

        List<Parking> parkings = provider.fetchParkings();

        assertThat(parkings).extracting(Parking::getName).containsExactly("THEATRE", "GARE EFFIA");
        assertThat(parkings.get(0).getFreeSpaces()).isEqualTo(103);
        assertThat(parkings.get(0).getLocation()).isNotNull();
        assertThat(parkings.get(1).getLocation()).isNull();
    }

    @Test
    void shouldAskTheSourceForTheConfiguredNumberOfResults() {
        stubSource("{\"total\": 0, \"results\": []}");

        provider.fetchParkings();

        source.verify(getRequestedFor(urlPathEqualTo(PATH)).withQueryParam("size", equalTo("50")));
    }

    @Test
    void shouldReturnAnEmptyListWhenTheSourceHasNoParking() {
        stubSource("{\"total\": 0, \"results\": []}");

        assertThat(provider.fetchParkings()).isEmpty();
    }

    @Test
    void shouldReturnAnEmptyListWhenTheResponseHasNoResultsField() {
        stubSource("{\"total\": 0}");

        assertThat(provider.fetchParkings()).isEmpty();
    }

    @Test
    void shouldStillReturnTheParkingsWhenTheSourceHoldsMoreThanWhatWasRead() {
        stubSource("{\"total\": 120, \"results\": [{\"Id\": 1, \"Nom\": \"A\"}]}");

        assertThat(provider.fetchParkings()).extracting(Parking::getName).containsExactly("A");
    }

    @Test
    void shouldFailWhenTheSourceReturnsAnError() {
        source.stubFor(get(urlPathEqualTo(PATH)).willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(provider::fetchParkings).isInstanceOf(ParkingSourceUnavaibleException.class);
    }

    @Test
    void shouldFailWhenTheSourceReturnsAnUnreadableBody() {
        source.stubFor(get(urlPathEqualTo(PATH)).willReturn(
                aResponse().withHeader("Content-Type", "text/html").withBody("<html>maintenance</html>")));

        assertThatThrownBy(provider::fetchParkings).isInstanceOf(ParkingSourceUnavaibleException.class);
    }

    @Test
    void shouldFailWhenTheSourceIsUnreachable() {
        source.stop();
        try {
            assertThatThrownBy(provider::fetchParkings).isInstanceOf(ParkingSourceUnavaibleException.class);
        } finally {
            source.start();
        }
    }

    private static void stubSource(String body) {
        source.stubFor(get(urlPathEqualTo(PATH)).willReturn(json(body)));
    }

    private static ResponseDefinitionBuilder json(String body) {
        return aResponse().withHeader("Content-Type", "application/json").withBody(body);
    }
}
