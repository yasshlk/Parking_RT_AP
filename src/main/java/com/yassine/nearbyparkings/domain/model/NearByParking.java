package com.yassine.nearbyparkings.domain.model;

import lombok.Value;

@Value 
public class NearByParking {

    /** Parking. */
    Parking parking;
    
    /** Distance. */
    Double distance;
}
