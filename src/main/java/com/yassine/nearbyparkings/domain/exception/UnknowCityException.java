package com.yassine.nearbyparkings.domain.exception;

public class UnknowCityException extends RuntimeException {

    public UnknowCityException(String city) {
        super("Ville non reconnue: " + city);
    }

}
