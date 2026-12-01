package com.yassine.nearbyparkings.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.yassine.nearbyparkings.domain.exception.UnknowCityException;
import com.yassine.nearbyparkings.domain.model.Location;
import com.yassine.nearbyparkings.domain.model.NearByParking;
import com.yassine.nearbyparkings.domain.model.Parking;
import com.yassine.nearbyparkings.domain.model.out.ParkingProvider;
import com.yassine.nearbyparkings.util.DistanceCalculator;

import lombok.extern.slf4j.Slf4j;

/** Recherche des parkings proches d'une position, dans une ville donnée. */
@Slf4j
public class NearbyParkingsServiceImpl implements NearbyParkingsService {

    /** Fournisseur de données de chaque ville, par id de ville. */
    private final Map<String, ParkingProvider> providersByCity = new TreeMap<>();

    /** Calcul de la distance entre la position recherchée et un parking. */
    private final DistanceCalculator distanceCalculator;

    public NearbyParkingsServiceImpl(List<ParkingProvider> providers, DistanceCalculator distanceCalculator) {
        this.distanceCalculator = distanceCalculator;
        providers.forEach(provider -> providersByCity.put(provider.getCityId(), provider));
    }

    @Override
    public List<NearByParking> findNearby(Location location, int radiusMeters, int limit, String city) {
        log.info("Recherche de parkings : ville={}, rayon={} m, limite={}", city, radiusMeters, limit);

        // La source renvoie tous les parkings de la ville : le filtre de proximité se fait ici.
        List<Parking> parkings = providerOf(city).fetchParkings();

        List<NearByParking> result = parkings.stream()
                // Sans coordonnées, la distance ne peut pas être calculée : le parking est ignoré.
                .filter(parking -> parking.getLocation() != null)
                .map(parking -> withDistance(parking, location))
                .filter(nearby -> nearby.getDistance() <= radiusMeters)
                // Du plus proche au plus loin, puis par nom pour un ordre stable à distance égalee.
                .sorted(Comparator.comparingDouble(NearByParking::getDistance)
                        .thenComparing(nearby -> nearby.getParking().getName()))
                .limit(limit)
                .toList();

        log.info("{} parking(s) trouvé(s) sur {} dans la ville {}", result.size(), parkings.size(), city);
        return result;
    }

    /** Fournisseur de la ville demandée . Ville inconnue : {@link UnknowCityException}. */
    private ParkingProvider providerOf(String city) {
        ParkingProvider provider = providersByCity.get(city.toLowerCase(Locale.ROOT));
        if (provider == null) {
            log.warn("Ville inconnue : {}", city);
            throw new UnknowCityException(city);
        }
        return provider;
    }

    /** Associe le parking à sa distanc depuis la position recherchée. */
    private NearByParking withDistance(Parking parking, Location from) {
        return new NearByParking(parking, distanceCalculator.distanceMeters(from, parking.getLocation()));
    }
}
