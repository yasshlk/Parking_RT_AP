package com.yassine.nearbyparkings.domain.model.out;

import java.util.List;

import com.yassine.nearbyparkings.domain.model.Parking;

public interface ParkingProvider {

    /** Id de la ville servie par ce fournisseur, en minuscules (par exemple "poitiers"). */
    String getCityId();

    /** Tous les parkings de la ville, avec leur disponibilité actuelle. */
    List<Parking> fetchParkings();
}
