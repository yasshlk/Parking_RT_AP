package com.yassine.nearbyparkings.infrastructure.provider.poitiers;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

/** Un parking tel que publié par Grand Poitiers. Les noms JSON sont ceux de la source. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PoitiersParkingDto {

    @JsonProperty("Id")
    private Integer id;

    @JsonProperty("Nom")
    private String name;

    @JsonProperty("Capacite")
    private Integer capacity;

    /** Places libres. Le nom du champ ne dit pas qu'il s'agit des places libres. */
    @JsonProperty("Places")
    private Integer freeSpaces;

    /** Latitude et longitude dans une seule chaîne, absente pour certains parkings. */
    @JsonProperty("_geopoint")
    private String geopoint;

    @JsonProperty("Dernière_mise_à_jour_Base")
    private Instant updatedAt;
}
