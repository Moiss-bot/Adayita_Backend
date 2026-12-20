package com.adayita.ventas.config;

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

    private static final String SECURITY_SCHEME =
            "bearerAuth";

    private final String gatewayUrl;

    public OpenApiConfig(
            @Value("${app.gateway-url}") String gatewayUrl
    ) {

        this.gatewayUrl = gatewayUrl;
    }

    @Bean
    public OpenAPI customOpenAPI() {

        return new OpenAPI()

                // INFORMACION DEL MICROSERVICIO

                .info(
                        new Info()
                                .title("Pollería Adayita - Ventas")
                                .version("1.0.0")
                                .description(
                                        """
                                        Microservicio de gestión de ventas,
                                        pagos, cobranzas, deudas,
                                        historial y reportes Excel
                                        de Pollería Adayita.
                                        """
                                )
                )

                // API GATEWAY

                .addServersItem(
                        new Server()
                                .url(gatewayUrl)
                                .description("API Gateway - Adayita")
                )

                // AUTENTICACION JWT

                .components(
                        new Components()
                                .addSecuritySchemes(
                                        SECURITY_SCHEME,
                                        new SecurityScheme()
                                                .name(SECURITY_SCHEME)
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")
                                                .bearerFormat("JWT")
                                                .description(
                                                        "Token JWT generado por ms-auth"
                                                )
                                )
                )

                // APLICAR SEGURIDAD A LOS ENDPOINTS

                .addSecurityItem(
                        new SecurityRequirement()
                                .addList(SECURITY_SCHEME)
                );
    }
}