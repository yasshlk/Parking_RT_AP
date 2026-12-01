package com.yassine.nearbyparkings.domain.exception;

public class ParkingSourceUnavaibleException extends RuntimeException {

    public ParkingSourceUnavaibleException(String city) {
        super("Source de parking non disponible pour la ville: " + city);
    }

}
