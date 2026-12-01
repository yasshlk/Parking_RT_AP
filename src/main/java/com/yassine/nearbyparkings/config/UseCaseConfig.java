package com.yassine.nearbyparkings.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.yassine.nearbyparkings.domain.model.out.ParkingProvider;
import com.yassine.nearbyparkings.service.NearbyParkingsService;
import com.yassine.nearbyparkings.service.NearbyParkingsServiceImpl;
import com.yassine.nearbyparkings.util.DistanceCalculator;

/** Crée les classes du service, qui n'ont aucune annotation Spring. */
@Configuration
public class UseCaseConfig {

    @Bean
    DistanceCalculator distanceCalculator() {
        return new DistanceCalculator();
    }

    @Bean
    NearbyParkingsService nearbyParkingsService(List<ParkingProvider> providers,
                                                DistanceCalculator distanceCalculator) {
        return new NearbyParkingsServiceImpl(providers, distanceCalculator);
    }
}
