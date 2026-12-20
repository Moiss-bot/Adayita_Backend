package com.adayita.cliente.config;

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

    @Value("${app.gateway-url}")
    private String gatewayUrl;

    @Bean
    public OpenAPI customOpenAPI() {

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
                                .title("Pollería Adayita - Clientes")
                                .version("1.0.0")
                                .description(
                                        "API para la gestión de clientes de Pollería Adayita"
                                )
                );
    }
}