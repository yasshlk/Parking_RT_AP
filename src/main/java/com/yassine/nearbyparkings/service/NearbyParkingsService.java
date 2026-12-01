package com.yassine.nearbyparkings.service;

import java.util.List;

import com.yassine.nearbyparkings.domain.model.Location;
import com.yassine.nearbyparkings.domain.model.NearByParking;

public interface NearbyParkingsService {

    /** Parkings dans le rayon, du plus proche au plus loin. Ceux sans position connue sont ignorés. */
    List<NearByParking> findNearby(Location location, int radiusMeters, int limit, String city);
}
