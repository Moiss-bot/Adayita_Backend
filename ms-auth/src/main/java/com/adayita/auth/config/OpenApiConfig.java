package com.adayita.auth.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.Components;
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
            String gatewayUrl) {

        return new OpenAPI()
                .addServersItem(new Server()
                        .url(gatewayUrl)
                        .description("API Gateway Adayita"))
                .info(new Info()
                        .title("Pollería Adayita - Autenticación")
                        .version("1.0.0")
                        .description("Inicio de sesión y administración de usuarios con JWT"))
                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        ));
    }
}