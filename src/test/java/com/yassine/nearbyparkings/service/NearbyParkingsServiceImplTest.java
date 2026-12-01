package com.yassine.nearbyparkings.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yassine.nearbyparkings.domain.exception.ParkingSourceUnavaibleException;
import com.yassine.nearbyparkings.domain.exception.UnknowCityException;
import com.yassine.nearbyparkings.domain.model.Location;
import com.yassine.nearbyparkings.domain.model.NearByParking;
import com.yassine.nearbyparkings.domain.model.Parking;
import com.yassine.nearbyparkings.domain.model.out.ParkingProvider;
import com.yassine.nearbyparkings.util.DistanceCalculator;

@ExtendWith(MockitoExtension.class)
class NearbyParkingsServiceImplTest {

    private static final String CITY = "poitiers";
    private static final Location USER = new Location(46.5800, 0.3400);

    private static final Parking CLOSE = parking("1", "CLOSE", 46.5805, 0.3400);
    private static final Parking MIDDLE = parking("2", "MIDDLE", 46.5850, 0.3400);
    private static final Parking FAR = parking("3", "FAR", 46.6500, 0.3400);
    private static final Parking WITHOUT_POSITION = Parking.builder().id("4").name("NO GPS").city(CITY).build();

    @Mock
    private ParkingProvider provider;

    private NearbyParkingsService service;

    @BeforeEach
    void setUp() {
        given(provider.getCityId()).willReturn(CITY);
        service = new NearbyParkingsServiceImpl(List.of(provider), new DistanceCalculator());
    }

    @Test
    void shouldReturnParkingsWithinRadiusClosestFirst() {
        given(provider.fetchParkings()).willReturn(List.of(FAR, MIDDLE, CLOSE));

        List<NearByParking> result = service.findNearby(USER, 2_000, 10, CITY);

        assertThat(result).extracting(nearby -> nearby.getParking().getId()).containsExactly("1", "2");
        assertThat(result.get(0).getDistance()).isLessThan(result.get(1).getDistance());
    }

    @ParameterizedTest(name = "radius {0} m gives {1} parkings")
    @CsvSource({"10, 0", "100, 1", "700, 2", "7000, 2", "9000, 3"})
    void shouldKeepOnlyParkingsWithinRadius(int radiusMeters, int expectedCount) {
        given(provider.fetchParkings()).willReturn(List.of(CLOSE, MIDDLE, FAR));

        assertThat(service.findNearby(USER, radiusMeters, 10, CITY)).hasSize(expectedCount);
    }

    @Test
    void shouldIgnoreParkingsWithoutPosition() {
        given(provider.fetchParkings()).willReturn(List.of(WITHOUT_POSITION, CLOSE));

        assertThat(service.findNearby(USER, 1_000_000, 10, CITY))
                .extracting(nearby -> nearby.getParking().getId())
                .containsExactly("1");
    }

    @Test
    void shouldApplyTheLimitAfterSorting() {
        given(provider.fetchParkings()).willReturn(List.of(FAR, MIDDLE, CLOSE));

        assertThat(service.findNearby(USER, 1_000_000, 2, CITY))
                .extracting(nearby -> nearby.getParking().getId())
                .containsExactly("1", "2");
    }

    @Test
    void shouldSortByNameWhenDistancesAreEqual() {
        Parking second = parking("6", "B PARKING", 46.5805, 0.3400);
        Parking first = parking("5", "A PARKING", 46.5805, 0.3400);
        given(provider.fetchParkings()).willReturn(List.of(second, first));

        assertThat(service.findNearby(USER, 2_000, 10, CITY))
                .extracting(nearby -> nearby.getParking().getName())
                .containsExactly("A PARKING", "B PARKING");
    }

    @Test
    void shouldReturnNothingWhenTheCityHasNoParking() {
        given(provider.fetchParkings()).willReturn(List.of());

        assertThat(service.findNearby(USER, 2_000, 10, CITY)).isEmpty();
    }

    @Test
    void shouldResolveTheCityIgnoringCase() {
        given(provider.fetchParkings()).willReturn(List.of(CLOSE));

        assertThat(service.findNearby(USER, 2_000, 10, "POITIERS")).hasSize(1);
    }

    @Test
    void shouldRejectAnUnknownCity() {
        assertThatThrownBy(() -> service.findNearby(USER, 2_000, 10, "atlantis"))
                .isInstanceOf(UnknowCityException.class)
                .hasMessageContaining("atlantis");
    }

    @Test
    void shouldServeSeveralCitiesFromTheSameInstance(@Mock ParkingProvider otherProvider) {
        Parking inOtherCity = parking("9", "OTHER", 46.5802, 0.3400);
        given(otherProvider.getCityId()).willReturn("niort");
        given(otherProvider.fetchParkings()).willReturn(List.of(inOtherCity));
        given(provider.fetchParkings()).willReturn(List.of(CLOSE));
        NearbyParkingsService twoCities = new NearbyParkingsServiceImpl(
                List.of(provider, otherProvider), new DistanceCalculator());

        assertThat(twoCities.findNearby(USER, 2_000, 10, "niort"))
                .extracting(nearby -> nearby.getParking().getId())
                .containsExactly("9");
        assertThat(twoCities.findNearby(USER, 2_000, 10, CITY))
                .extracting(nearby -> nearby.getParking().getId())
                .containsExactly("1");
    }

    @Test
    void shouldPropagateTheFailureOfTheSource() {
        given(provider.fetchParkings()).willThrow(new ParkingSourceUnavaibleException(CITY));

        assertThatThrownBy(() -> service.findNearby(USER, 2_000, 10, CITY))
                .isInstanceOf(ParkingSourceUnavaibleException.class);
    }

    private static Parking parking(String id, String name, double latitude, double longitude) {
        return Parking.builder()
                .id(id)
                .name(name)
                .city(CITY)
                .location(new Location(latitude, longitude))
                .freeSpaces(10)
                .capacity(100)
                .build();
    }
}
