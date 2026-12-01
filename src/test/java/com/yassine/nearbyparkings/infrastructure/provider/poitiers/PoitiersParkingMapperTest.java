package com.yassine.nearbyparkings.infrastructure.provider.poitiers;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.yassine.nearbyparkings.domain.model.Location;
import com.yassine.nearbyparkings.domain.model.Parking;

class PoitiersParkingMapperTest {

    private final PoitiersParkingMapper mapper = new PoitiersParkingMapperImpl();

    @Test
    void shouldMapAParking() {
        PoitiersParkingDto dto = new PoitiersParkingDto();
        dto.setId(3);
        dto.setName("THEATRE");
        dto.setCapacity(320);
        dto.setFreeSpaces(103);
        dto.setGeopoint("46.58383455409422, 0.33779491061805567");
        dto.setUpdatedAt(Instant.parse("2026-11-30T21:31:10Z"));

        Parking parking = mapper.toParking(dto);

        assertThat(parking.getId()).isEqualTo("3");
        assertThat(parking.getName()).isEqualTo("THEATRE");
        assertThat(parking.getCity()).isEqualTo("poitiers");
        assertThat(parking.getCapacity()).isEqualTo(320);
        assertThat(parking.getFreeSpaces()).isEqualTo(103);
        assertThat(parking.getLocation()).isEqualTo(new Location(46.58383455409422, 0.33779491061805567));
        assertThat(parking.getUpdatedAt()).isEqualTo(Instant.parse("2026-11-30T21:31:10Z"));
    }

    @Test
    void shouldMapAParkingWithoutPosition() {
        PoitiersParkingDto dto = new PoitiersParkingDto();
        dto.setId(5);
        dto.setName("GARE EFFIA");

        Parking parking = mapper.toParking(dto);

        assertThat(parking.getLocation()).isNull();
        assertThat(parking.getFreeSpaces()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"not a point", "46.5", "46.5, 0.3, 12", "abc, def", "95, 0.3", "46.5, 200"})
    void shouldIgnoreMissingOrInvalidCoordinates(String geopoint) {
        assertThat(mapper.toLocation(geopoint)).isNull();
    }

    @ParameterizedTest(name = "{0} free of {1} gives {2}")
    @CsvSource(nullValues = "null", value = {
            "103, 320, 103",
            "293, 290, 290",
            "-4, 290, 0",
            "0, 290, 0",
            "50, null, 50",
            "null, 290, null"})
    void shouldKeepFreeSpacesBetweenZeroAndCapacity(Integer freeSpaces, Integer capacity, Integer expected) {
        assertThat(mapper.boundFreeSpaces(freeSpaces, capacity)).isEqualTo(expected);
    }
}
