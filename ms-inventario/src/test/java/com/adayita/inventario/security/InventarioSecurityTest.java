package com.adayita.inventario.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InventarioSecurityTest {

    private static final String JWT_SECRET =
            "clave-jwt-exclusiva-para-pruebas-unitarias-adayita-2026";

    private static final String INTERNAL_TOKEN =
            "clave-interna-exclusiva-para-pruebas-adayita";

    private JwtAuthenticationFilter jwtFilter;
    private InternalTokenService tokenService;
    private InternalAuthenticationFilter internalFilter;

    @BeforeEach
    void setUp() {

        SecurityContextHolder.clearContext();

        JwtService jwtService = new JwtService(JWT_SECRET);

        jwtFilter = new JwtAuthenticationFilter(jwtService);

        tokenService = new InternalTokenService(INTERNAL_TOKEN);

        internalFilter =
                new InternalAuthenticationFilter(tokenService);
    }

    @AfterEach
    void limpiarContexto() {

        SecurityContextHolder.clearContext();
    }

    @Test
    void debeAceptarTokenInternoCorrecto() {

        assertTrue(tokenService.validar(INTERNAL_TOKEN));
    }

    @Test
    void debeRechazarTokenInternoIncorrecto() {

        assertFalse(tokenService.validar("token-incorrecto"));
    }

    @Test
    void debeRechazarTokenInternoVacio() {

        assertFalse(tokenService.validar(""));
        assertFalse(tokenService.validar(null));
    }

    @Test
    void debeRechazarConfiguracionInternaInsegura() {

        assertThrows(
                IllegalStateException.class,
                () -> new InternalTokenService("123")
        );
    }

    @Test
    void debeAutenticarCajeroConSuIdentificador() throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + generarJwt(
                        "ROLE_CAJERO",
                        Instant.now().plusSeconds(3600)
                )
        );

        jwtFilter.doFilter(
                request,
                new MockHttpServletResponse(),
                new MockFilterChain()
        );

        var authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        assertNotNull(authentication);
        assertEquals(2L, authentication.getPrincipal());

        assertTrue(
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                "ROLE_CAJERO".equals(
                                        authority.getAuthority()
                                )
                        )
        );
    }

    @Test
    void debeRechazarRolVendedor() throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + generarJwt(
                        "ROLE_VENDEDOR",
                        Instant.now().plusSeconds(3600)
                )
        );

        jwtFilter.doFilter(
                request,
                new MockHttpServletResponse(),
                new MockFilterChain()
        );

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );
    }

    @Test
    void debeRechazarJwtVencido() throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + generarJwt(
                        "ROLE_ADMIN",
                        Instant.now().minusSeconds(3600)
                )
        );

        jwtFilter.doFilter(
                request,
                new MockHttpServletResponse(),
                new MockFilterChain()
        );

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );
    }

    @Test
    void debeRechazarJwtInvalido() throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer token-invalido"
        );

        jwtFilter.doFilter(
                request,
                new MockHttpServletResponse(),
                new MockFilterChain()
        );

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );
    }

    @Test
    void debeRechazarDescuentoSinTokenInterno() throws Exception {

        autenticarTrabajador();

        MockHttpServletRequest request =
                crearSolicitudInterna();

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        internalFilter.doFilter(
                request,
                response,
                new MockFilterChain()
        );

        assertEquals(401, response.getStatus());
    }

    @Test
    void debeRechazarDescuentoSinJwt() throws Exception {

        MockHttpServletRequest request =
                crearSolicitudInterna();

        request.addHeader(
                "X-Internal-Token",
                INTERNAL_TOKEN
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        internalFilter.doFilter(
                request,
                response,
                new MockFilterChain()
        );

        assertEquals(401, response.getStatus());
    }

    @Test
    void debeRechazarDescuentoConTokenInternoIncorrecto()
            throws Exception {

        autenticarTrabajador();

        MockHttpServletRequest request =
                crearSolicitudInterna();

        request.addHeader(
                "X-Internal-Token",
                "token-incorrecto"
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        internalFilter.doFilter(
                request,
                response,
                new MockFilterChain()
        );

        assertEquals(401, response.getStatus());
    }

    @Test
    void debeConservarIdentidadDelTrabajadorEnSolicitudInterna()
            throws Exception {

        autenticarTrabajador();

        MockHttpServletRequest request =
                crearSolicitudInterna();

        request.addHeader(
                "X-Internal-Token",
                INTERNAL_TOKEN
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        boolean[] ejecutado = {false};

        internalFilter.doFilter(
                request,
                response,
                (req, res) -> {

                    ejecutado[0] = true;

                    var authentication = SecurityContextHolder
                            .getContext()
                            .getAuthentication();

                    assertEquals(
                            2L,
                            authentication.getPrincipal()
                    );

                    assertTrue(
                            authentication.getAuthorities()
                                    .stream()
                                    .anyMatch(authority ->
                                            "ROLE_CAJERO".equals(
                                                    authority.getAuthority()
                                            )
                                    )
                    );

                    assertTrue(
                            authentication.getAuthorities()
                                    .stream()
                                    .anyMatch(authority ->
                                            "ROLE_SERVICE_VENTAS".equals(
                                                    authority.getAuthority()
                                            )
                                    )
                    );
                }
        );

        assertTrue(ejecutado[0]);
        assertEquals(200, response.getStatus());

        assertFalse(
                SecurityContextHolder.getContext()
                        .getAuthentication()
                        .getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                "ROLE_SERVICE_VENTAS".equals(
                                        authority.getAuthority()
                                )
                        )
        );
    }

    private void autenticarTrabajador() {

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        2L,
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_CAJERO"
                                )
                        )
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private MockHttpServletRequest crearSolicitudInterna() {

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "POST",
                        "/internal/inventario/1/descontar"
                );

        request.setServletPath(
                "/internal/inventario/1/descontar"
        );

        return request;
    }

    private String generarJwt(
            String role,
            Instant expiration
    ) {

        SecretKey key = Keys.hmacShaKeyFor(
                JWT_SECRET.getBytes(StandardCharsets.UTF_8)
        );

        return Jwts.builder()
                .subject("trabajador-test")
                .claim("uid", 2L)
                .claim("role", role)
                .claim("sv", 0L)
                .issuedAt(
                        Date.from(
                                Instant.now().minusSeconds(7200)
                        )
                )
                .expiration(Date.from(expiration))
                .signWith(key)
                .compact();
    }
}