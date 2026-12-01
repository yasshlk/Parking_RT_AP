package com.yassine.nearbyparkings.api.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.yassine.nearbyparkings.api.dto.NearbyParkingResponse;
import com.yassine.nearbyparkings.domain.model.NearByParking;

@Mapper(componentModel = "spring")
public interface NearbyParkingResponseMapper {
    
    @Mapping(target = "id", source = "parking.id")
    @Mapping(target = "name", source = "parking.name")
    @Mapping(target = "city", source = "parking.city")
    @Mapping(target = "latitude", source = "parking.location.latitude")
    @Mapping(target = "longitude", source = "parking.location.longitude")
    @Mapping(target = "freeSpaces", source = "parking.freeSpaces")
    @Mapping(target = "capacity", source = "parking.capacity")
    @Mapping(target = "distanceMeters", source = "distanceMeters")
    @Mapping(target = "updatedAt", source = "parking.updatedAt")
    NearbyParkingResponse toResponse(NearByParking nearbyParking);

    List<NearbyParkingResponse> toResponses(List<NearByParking> nearbyParkings);
}
