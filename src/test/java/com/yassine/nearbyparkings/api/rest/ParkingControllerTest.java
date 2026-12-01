package com.yassine.nearbyparkings.api.rest;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.yassine.nearbyparkings.api.error.ApiExceptionHandler;
import com.yassine.nearbyparkings.api.mapper.NearbyParkingResponseMapperImpl;
import com.yassine.nearbyparkings.domain.exception.ParkingSourceUnavaibleException;
import com.yassine.nearbyparkings.domain.exception.UnknowCityException;
import com.yassine.nearbyparkings.domain.model.Location;
import com.yassine.nearbyparkings.domain.model.NearByParking;
import com.yassine.nearbyparkings.domain.model.Parking;
import com.yassine.nearbyparkings.service.NearbyParkingsService;

@WebMvcTest(ParkingController.class)
@Import({NearbyParkingResponseMapperImpl.class, ApiExceptionHandler.class})
class ParkingControllerTest {

    private static final String URL = "/api/v1/parkings";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NearbyParkingsService nearbyParkingsService;

    @Test
    void shouldReturnTheNearbyParkings() throws Exception {
        Parking theatre = Parking.builder()
                .id("3")
                .name("THEATRE")
                .city("poitiers")
                .location(new Location(46.5838, 0.3377))
                .freeSpaces(103)
                .capacity(320)
                .updatedAt(Instant.parse("2026-11-30T21:31:10Z"))
                .build();
        given(nearbyParkingsService.findNearby(any(), anyInt(), anyInt(), anyString()))
                .willReturn(List.of(new NearByParking(theatre, 412.7)));

        mockMvc.perform(get(URL).param("city", "poitiers").param("latitude", "46.5802").param("longitude", "0.3404"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("3"))
                .andExpect(jsonPath("$[0].name").value("THEATRE"))
                .andExpect(jsonPath("$[0].city").value("poitiers"))
                .andExpect(jsonPath("$[0].latitude").value(46.5838))
                .andExpect(jsonPath("$[0].longitude").value(0.3377))
                .andExpect(jsonPath("$[0].freeSpaces").value(103))
                .andExpect(jsonPath("$[0].capacity").value(320))
                .andExpect(jsonPath("$[0].distanceMeters").value(412.7))
                .andExpect(jsonPath("$[0].updatedAt").value("2026-11-30T21:31:10Z"));
    }

    @Test
    void shouldReturnAnEmptyListWhenNothingIsNearby() throws Exception {
        given(nearbyParkingsService.findNearby(any(), anyInt(), anyInt(), anyString())).willReturn(List.of());

        mockMvc.perform(get(URL).param("city", "poitiers").param("latitude", "46.5").param("longitude", "0.3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldUseTheDefaultRadiusAndLimit() throws Exception {
        mockMvc.perform(get(URL).param("city", "poitiers").param("latitude", "46.5").param("longitude", "0.3"))
                .andExpect(status().isOk());

        verify(nearbyParkingsService).findNearby(new Location(46.5, 0.3), 1000, 20, "poitiers");
    }

    @Test
    void shouldPassTheRequestedRadiusAndLimit() throws Exception {
        mockMvc.perform(get(URL).param("city", "poitiers").param("latitude", "46.5").param("longitude", "0.3")
                        .param("radius", "1500").param("limit", "5"))
                .andExpect(status().isOk());

        verify(nearbyParkingsService).findNearby(new Location(46.5, 0.3), 1500, 5, "poitiers");
    }

    @ParameterizedTest(name = "latitude={0} longitude={1} radius={2} limit={3}")
    @CsvSource({
            "91, 0.3, 1000, 20",
            "-91, 0.3, 1000, 20",
            "46.5, 181, 1000, 20",
            "46.5, -181, 1000, 20",
            "46.5, 0.3, 0, 20",
            "46.5, 0.3, 10001, 20",
            "46.5, 0.3, 1000, 0",
            "46.5, 0.3, 1000, 101",
            "abc, 0.3, 1000, 20"})
    void shouldRejectInvalidParameters(String latitude, String longitude, String radius, String limit)
            throws Exception {
        mockMvc.perform(get(URL).param("city", "poitiers").param("latitude", latitude)
                        .param("longitude", longitude).param("radius", radius).param("limit", limit))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value(URL));

        verifyNoInteractions(nearbyParkingsService);
    }

    @Test
    void shouldListTheViolationsOfAnInvalidRequest() throws Exception {
        mockMvc.perform(get(URL).param("city", "poitiers").param("latitude", "95").param("longitude", "0.3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[0]").value(startsWith("latitude")));
    }

    @ParameterizedTest(name = "missing {0}")
    @CsvSource({"latitude", "longitude", "city"})
    void shouldRejectAMissingRequiredParameter(String missing) throws Exception {
        var request = get(URL);
        List.of("latitude", "longitude", "city").stream()
                .filter(name -> !name.equals(missing))
                .forEach(name -> request.param(name, name.equals("city") ? "poitiers" : "1"));

        mockMvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value(containsString(missing)));
        verifyNoInteractions(nearbyParkingsService);
    }

    @Test
    void shouldReturnNotFoundForAnUnknownCity() throws Exception {
        given(nearbyParkingsService.findNearby(any(), anyInt(), anyInt(), anyString()))
                .willThrow(new UnknowCityException("atlantis"));

        mockMvc.perform(get(URL).param("city", "atlantis").param("latitude", "46.5").param("longitude", "0.3"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(containsString("atlantis")))
                .andExpect(jsonPath("$.violations").doesNotExist());
    }

    @Test
    void shouldReturnServiceUnavailableWhenTheSourceIsDown() throws Exception {
        given(nearbyParkingsService.findNearby(any(), anyInt(), anyInt(), anyString()))
                .willThrow(new ParkingSourceUnavaibleException("poitiers"));

        mockMvc.perform(get(URL).param("city", "poitiers").param("latitude", "46.5").param("longitude", "0.3"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"));
    }

    @Test
    void shouldReturnJsonWhenTheMethodIsNotAllowed() throws Exception {
        mockMvc.perform(post(URL))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(405));
    }
}
