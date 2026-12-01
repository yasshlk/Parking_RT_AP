package com.yassine.nearbyparkings.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.yassine.nearbyparkings.domain.exception.InvalidCriteriaException;

class LocationTest {

    @ParameterizedTest
    @CsvSource({"-90, -180", "90, 180", "0, 0", "46.58, 0.34"})
    void shouldAcceptCoordinatesWithinBounds(double latitude, double longitude) {
        Location location = new Location(latitude, longitude);

        assertThat(location.getLatitude()).isEqualTo(latitude);
        assertThat(location.getLongitude()).isEqualTo(longitude);
    }

    @ParameterizedTest
    @CsvSource({"-90.1, 0", "90.1, 0", "NaN, 0"})
    void shouldRejectInvalidLatitude(double latitude, double longitude) {
        assertThatThrownBy(() -> new Location(latitude, longitude))
                .isInstanceOf(InvalidCriteriaException.class)
                .hasMessageContaining("latitude");
    }

    @ParameterizedTest
    @CsvSource({"0, -180.1", "0, 180.1", "0, NaN"})
    void shouldRejectInvalidLongitude(double latitude, double longitude) {
        assertThatThrownBy(() -> new Location(latitude, longitude))
                .isInstanceOf(InvalidCriteriaException.class)
                .hasMessageContaining("longitude");
    }

    @Test
    void shouldBeEqualWhenCoordinatesAreEqual() {
        assertThat(new Location(46.58, 0.34)).isEqualTo(new Location(46.58, 0.34));
    }
}
