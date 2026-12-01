package com.yassine.nearbyparkings.util;

import com.yassine.nearbyparkings.domain.model.Location;

/**
 * Calcule la distance entre deux positions.
 * Sert à filtrer les parkings dans le rayon demandé et à les classer du plus proche au plus loin.
 */
public class DistanceCalculator {

    /** Rayon moyen de la Terre en mètres : la distance obtenue est donc exprimée en mètres. */
    private static final double EARTH_RADIUS_METERS = 6_371_000;

    /**
     * Distance à vol d'oiseau entre deux positions, en mètres (formule de haversine).
     * La Terre est traitée comme une sphère : l'erreur reste de l ordre de 0,5 %,
     * ce qui est largement suffisant à l'échelle d'une ville.
     * Ce n'est pas une distance par la route.
     */

    public double distanceMeters(Location from, Location to) {
        // Écart entre les deux positions, converti en radians (les fonctions trigonométriques de Java l'exigent).
        double deltaLatitude = Math.toRadians(to.getLatitude() - from.getLatitude());
        double deltaLongitude = Math.toRadians(to.getLongitude() - from.getLongitude());

        // Un degré de longitude est plus court loin de l'équateur : le produit des cosinus des latitudes corrige cet effet.
        double a = Math.pow(Math.sin(deltaLatitude / 2), 2)
                + Math.cos(Math.toRadians(from.getLatitude())) * Math.cos(Math.toRadians(to.getLatitude()))
                * Math.pow(Math.sin(deltaLongitude / 2), 2);

        // Angle au centre de la Terre entre les deux points, multiplié par le rayon pour obtenir une longueur d'arc.
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.sqrt(a));
    }
    
}