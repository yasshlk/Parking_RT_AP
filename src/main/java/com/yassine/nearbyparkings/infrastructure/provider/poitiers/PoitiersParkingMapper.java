package com.yassine.nearbyparkings.infrastructure.provider.poitiers;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import com.yassine.nearbyparkings.domain.exception.InvalidCriteriaException;
import com.yassine.nearbyparkings.domain.model.Location;
import com.yassine.nearbyparkings.domain.model.Parking;

@Mapper(componentModel = "spring")
public interface PoitiersParkingMapper {

    @Mapping(target = "city", constant = PoitiersParkingProvider.CITY_ID)
    @Mapping(target = "location", source = "geopoint", qualifiedByName = "toLocation")
    @Mapping(target = "freeSpaces", expression = "java(boundFreeSpaces(dto.getFreeSpaces(), dto.getCapacity()))")
    Parking toParking(PoitiersParkingDto dto);

    /** Un geopoint absent ou illisible donne un parking sans position. */
    @Named("toLocation")
    default Location toLocation(String geopoint) {
        if (geopoint == null) {
            return null;
        }
        String[] coordinates = geopoint.split(",");
        if (coordinates.length != 2) {
            return null;
        }
        try {
            return new Location(Double.parseDouble(coordinates[0].trim()), Double.parseDouble(coordinates[1].trim()));
        } catch (NumberFormatException | InvalidCriteriaException e) {
            return null;
        }
    }

    /** La source peut publier un nombre négatif ou supérieur à la capacité. */
    default Integer boundFreeSpaces(Integer freeSpaces, Integer capacity) {
        if (freeSpaces == null) {
            return null;
        }
        int positive = Math.max(freeSpaces, 0);
        return capacity == null ? positive : Math.min(positive, capacity);
    }
}
