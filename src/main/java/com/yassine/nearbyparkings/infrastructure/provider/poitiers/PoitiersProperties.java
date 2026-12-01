package com.yassine.nearbyparkings.infrastructure.provider.poitiers;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Validated
@Component
@ConfigurationProperties(prefix = "parking.sources.poitiers")
public class PoitiersProperties {

    @NotBlank
    private String url;

    /** Nombre maximum de parkings demandés à la source en un seul appel. */
    @Min(1)
    private int maxResults = 1000;
}
