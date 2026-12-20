package com.adayita.caja.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI(

            @Value("${app.gateway-url:http://localhost:8080}")
            String gatewayUrl
    ) {

        String scheme = "bearerAuth";

        return new OpenAPI()

                .addServersItem(
                        new Server()
                                .url(gatewayUrl)
                                .description("API Gateway - Pollería Adayita")
                )

                .components(
                        new Components()
                                .addSecuritySchemes(

                                        scheme,

                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT")
                                )
                )

                .addSecurityItem(
                        new SecurityRequirement()
                                .addList(scheme)
                )

                .info(
                        new Info()

                                .title("Pollería Adayita - Gestión de Caja")

                                .version("1.0.0")

                                .description(
                                        "API de apertura, cierre, "
                                                + "movimientos y cuadre de caja "
                                                + "de Pollería Adayita"
                                )
                );
    }
}