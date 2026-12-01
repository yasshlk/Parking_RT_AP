package com.yassine.nearbyparkings.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;



@Configuration
public class OpenApiConfig {

    /** URL publique de l'environnement de production. Vide tant qu'elle n'est pas configurée. */
    @Value("${parking.openapi.prod-url:}")
    private String productionUrl;

    @Bean
    OpenAPI nearbyParkingsOpenApi() {
        List<Server> servers = new ArrayList<>();
        servers.add(new Server().url("http://localhost:8080").description("Local (développement)"));
        if (!productionUrl.isBlank()) {
            servers.add(new Server().url(productionUrl).description("Production"));
        }
        return new OpenAPI()
                .info(new Info()
                        .title("Nearby Parkings API")
                        .version("v1")
                        .description("""
                                API REST qui retourne les parkings **à proximité** d'une position, \
                                avec leur **nombre de places libres en temps réel**.

                                - Source actuelle : open data de  Poitiers .
                                - Les erreurs  (`application/json`).
                                - D'autres villes peuvent être ajoutées sans changer cette API."""))

                .servers(servers);
    }

}
