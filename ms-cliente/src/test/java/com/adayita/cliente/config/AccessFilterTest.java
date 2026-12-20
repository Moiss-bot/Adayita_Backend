package com.adayita.cliente.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class AccessFilterTest {

    private static final String SECRET =
            "AdayitaClaveExclusivaParaPruebasUnitariasJWT2026".repeat(2);

    private static final String OTRA_SECRET =
            "AdayitaClaveDiferenteParaProbarFirmaIncorrecta".repeat(2);

    private AccessFilter filter;

    @BeforeEach
    void configurar() {

        SecurityContextHolder.clearContext();

        filter = new AccessFilter(SECRET);
    }

    @AfterEach
    void limpiar() {

        SecurityContextHolder.clearContext();
    }

    private String generarToken(
            String secret,
            String username,
            String role,
            Long usuarioId,
            Long versionSesion,
            Instant expiracion
    ) {

        SecretKey key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        var builder = Jwts.builder()
                .issuedAt(Date.from(
                        Instant.now().minusSeconds(3600)
                ));

        if (username != null) {
            builder.subject(username);
        }

        if (role != null) {
            builder.claim("role", role);
        }

        if (usuarioId != null) {
            builder.claim("uid", usuarioId);
        }

        if (versionSesion != null) {
            builder.claim("sv", versionSesion);
        }

        if (expiracion != null) {
            builder.expiration(Date.from(expiracion));
        }

        return builder.signWith(key).compact();
    }

    private String tokenValido(String role) {

        return generarToken(
                SECRET,
                "trabajador",
                role,
                1L,
                0L,
                Instant.now().plusSeconds(3600)
        );
    }

    private Authentication ejecutarFiltro(String token)
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest(
                        "GET",
                        "/api/clientes"
                );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        if (token != null) {
            request.addHeader(
                    "Authorization",
                    "Bearer " + token
            );
        }

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());

        return SecurityContextHolder
                .getContext()
                .getAuthentication();
    }

    @Test
    void debeAceptarTokenAdminValido() throws Exception {

        Authentication authentication =
                ejecutarFiltro(tokenValido("ROLE_ADMIN"));

        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());
        assertEquals("trabajador", authentication.getName());

        assertTrue(authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN")
                ));
    }

    @Test
    void debeAceptarTokenCajeroValido() throws Exception {

        Authentication authentication =
                ejecutarFiltro(tokenValido("ROLE_CAJERO"));

        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());

        assertTrue(authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_CAJERO")
                ));
    }

    @Test
    void debeRechazarSolicitudSinToken() throws Exception {

        assertNull(ejecutarFiltro(null));
    }

    @Test
    void debeRechazarTokenMalformado() throws Exception {

        assertNull(ejecutarFiltro("token-invalido"));
    }

    @Test
    void debeRechazarTokenVencido() throws Exception {

        String token = generarToken(
                SECRET,
                "trabajador",
                "ROLE_ADMIN",
                1L,
                0L,
                Instant.now().minusSeconds(60)
        );

        assertNull(ejecutarFiltro(token));
    }

    @Test
    void debeRechazarTokenConFirmaIncorrecta() throws Exception {

        String token = generarToken(
                OTRA_SECRET,
                "trabajador",
                "ROLE_ADMIN",
                1L,
                0L,
                Instant.now().plusSeconds(3600)
        );

        assertNull(ejecutarFiltro(token));
    }

    @Test
    void debeRechazarRolVendedor() throws Exception {

        assertNull(
                ejecutarFiltro(tokenValido("ROLE_VENDEDOR"))
        );
    }

    @Test
    void debeRechazarRolDesconocido() throws Exception {

        assertNull(
                ejecutarFiltro(tokenValido("ROLE_DESCONOCIDO"))
        );
    }

    @Test
    void debeRechazarTokenSinRol() throws Exception {

        assertNull(ejecutarFiltro(tokenValido(null)));
    }

    @Test
    void debeRechazarTokenSinUsuario() throws Exception {

        String token = generarToken(
                SECRET,
                null,
                "ROLE_ADMIN",
                1L,
                0L,
                Instant.now().plusSeconds(3600)
        );

        assertNull(ejecutarFiltro(token));
    }

    @Test
    void debeRechazarTokenSinUsuarioId() throws Exception {

        String token = generarToken(
                SECRET,
                "trabajador",
                "ROLE_ADMIN",
                null,
                0L,
                Instant.now().plusSeconds(3600)
        );

        assertNull(ejecutarFiltro(token));
    }

    @Test
    void debeRechazarTokenConUsuarioIdInvalido() throws Exception {

        String token = generarToken(
                SECRET,
                "trabajador",
                "ROLE_ADMIN",
                0L,
                0L,
                Instant.now().plusSeconds(3600)
        );

        assertNull(ejecutarFiltro(token));
    }

    @Test
    void debeRechazarTokenSinVersionSesion() throws Exception {

        String token = generarToken(
                SECRET,
                "trabajador",
                "ROLE_ADMIN",
                1L,
                null,
                Instant.now().plusSeconds(3600)
        );

        assertNull(ejecutarFiltro(token));
    }

    @Test
    void debeRechazarTokenConVersionSesionNegativa()
            throws Exception {

        String token = generarToken(
                SECRET,
                "trabajador",
                "ROLE_ADMIN",
                1L,
                -1L,
                Instant.now().plusSeconds(3600)
        );

        assertNull(ejecutarFiltro(token));
    }

    @Test
    void debeRechazarTokenSinExpiracion() throws Exception {

        String token = generarToken(
                SECRET,
                "trabajador",
                "ROLE_ADMIN",
                1L,
                0L,
                null
        );

        assertNull(ejecutarFiltro(token));
    }
}