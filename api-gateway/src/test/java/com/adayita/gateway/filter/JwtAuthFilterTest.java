package com.adayita.gateway.filter;

import com.adayita.gateway.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class JwtAuthFilterTest {

    private JwtService jwtService;
    private JwtAuthFilter jwtAuthFilter;
    private GatewayFilterChain chain;

    @BeforeEach
    void configurar() {

        jwtService = mock(JwtService.class);
        jwtAuthFilter = new JwtAuthFilter(jwtService);
        chain = mock(GatewayFilterChain.class);
    }

    @Test
    void debeRechazarConsultaProductosSinToken() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/productos")
        );

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode()
        );

        verifyNoInteractions(jwtService);
        verifyNoInteractions(chain);
    }

    @Test
    void debeRechazarConsultaInventarioConTokenInvalido() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/inventario")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer token-invalido"
                        )
        );

        when(jwtService.isValid("token-invalido"))
                .thenReturn(false);

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode()
        );

        verify(jwtService).isValid("token-invalido");
        verifyNoInteractions(chain);
    }

    @Test
    void debePermitirContinuarConTokenValido() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/ventas")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer token-valido"
                        )
        );

        when(jwtService.isValid("token-valido"))
                .thenReturn(true);

        when(chain.filter(exchange))
                .thenReturn(Mono.empty());

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        verify(jwtService).isValid("token-valido");
        verify(chain).filter(exchange);
    }

    @Test
    void debePermitirLoginSinToken() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/login")
        );

        when(chain.filter(exchange))
                .thenReturn(Mono.empty());

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        verifyNoInteractions(jwtService);
        verify(chain).filter(exchange);
    }

    @Test
    void debeRechazarCambioPasswordSinToken() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/password")
        );

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode()
        );

        verifyNoInteractions(jwtService);
        verifyNoInteractions(chain);
    }

    @Test
    void debeRechazarConsultaCajaSinToken() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/caja")
        );

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode()
        );

        verifyNoInteractions(jwtService);
        verifyNoInteractions(chain);
    }

    @Test
    void debeRechazarListadoUsuariosSinToken() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/auth/usuarios")
        );

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode()
        );

        verifyNoInteractions(jwtService);
        verifyNoInteractions(chain);
    }

    @Test
    void debeRechazarListadoUsuariosInactivosSinToken() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get(
                        "/api/auth/usuarios/inactivos"
                )
        );

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode()
        );

        verifyNoInteractions(jwtService);
        verifyNoInteractions(chain);
    }

    @Test
    void debeRechazarEliminacionUsuarioSinToken() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.delete(
                        "/api/auth/usuarios/2"
                )
        );

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode()
        );

        verifyNoInteractions(jwtService);
        verifyNoInteractions(chain);
    }

    @Test
    void debeRechazarReactivacionUsuarioSinToken() {

        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.patch(
                        "/api/auth/usuarios/2/reactivar"
                )
        );

        StepVerifier.create(jwtAuthFilter.filter(exchange, chain))
                .verifyComplete();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode()
        );

        verifyNoInteractions(jwtService);
        verifyNoInteractions(chain);
    }
}