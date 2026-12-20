package com.adayita.inventario.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI inventarioOpenAPI(
            @Value("${app.gateway-url}") String gatewayUrl
    ) {

        return new OpenAPI()

                .info(new Info()
                        .title("Pollería Adayita - Inventario")
                        .description(
                                "API para el control de stock de pollo, "
                                        + "producción, movimientos y cierre de inventario."
                        )
                        .version("1.0.0")
                )

                .servers(List.of(
                        new Server()
                                .url(gatewayUrl)
                                .description("API Gateway")
                ))

                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        )
                )

                .addSecurityItem(
                        new SecurityRequirement()
                                .addList("bearerAuth")
                );
    }
}