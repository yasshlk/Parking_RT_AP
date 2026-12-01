package com.yassine.nearbyparkings.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.yassine.nearbyparkings.domain.model.Location;

class DistanceCalculatorTest {

    private final DistanceCalculator calculator = new DistanceCalculator();

    @Test
    void shouldReturnZeroForTheSamePosition() {
        Location location = new Location(46.58, 0.34);

        assertThat(calculator.distanceMeters(location, location)).isZero();
    }

    @Test
    void shouldReturnTheSameDistanceInBothDirections() {
        Location paris = new Location(48.8566, 2.3522);
        Location poitiers = new Location(46.5802, 0.3404);

        assertThat(calculator.distanceMeters(paris, poitiers))
                .isEqualTo(calculator.distanceMeters(poitiers, paris));
    }

    @ParameterizedTest(name = "{0},{1} to {2},{3} is between {4} and {5} meters")
    @CsvSource({
            "46.58383, 0.33779, 46.58349, 0.34500, 540, 580",
            "48.8566, 2.3522, 46.5802, 0.3404, 285000, 295000",
            "0, 0, 1, 0, 110000, 112000",
            "0, 179.5, 0, -179.5, 110000, 112000"})
    void shouldComputeTheDistanceInMeters(double latitude, double longitude, double otherLatitude,
            double otherLongitude, double min, double max) {
        double distance = calculator.distanceMeters(
                new Location(latitude, longitude), new Location(otherLatitude, otherLongitude));

        assertThat(distance).isBetween(min, max);
    }
}
