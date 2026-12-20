package com.adayita.auth.controller;

import com.adayita.auth.dto.LoginRequest;
import com.adayita.auth.jwt.JwtService;
import com.adayita.auth.model.Rol;
import com.adayita.auth.model.Usuario;
import com.adayita.auth.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RoleResponseTest {

    private static final String TEST_SECRET =
            "AdayitaClaveExclusivaParaPruebasUnitariasJWT2026Seguridad";

    @Test
    void debeGenerarTokenConRolAdmin() {

        verificarLogin(Rol.ADMIN, "admin-prueba");
    }

    @Test
    void debeGenerarTokenConRolCajero() {

        verificarLogin(Rol.CAJERO, "cajero-prueba");
    }

    @Test
    void debeMostrarRolAdminEnSesion() {

        verificarSesion(Rol.ADMIN, "admin-prueba");
    }

    @Test
    void debeMostrarRolCajeroEnSesion() {

        verificarSesion(Rol.CAJERO, "cajero-prueba");
    }

    private void verificarLogin(Rol rol, String username) {

        UsuarioRepository repository =
                mock(UsuarioRepository.class);

        Usuario usuario = new Usuario();

        usuario.setId(1L);
        usuario.setUsername(username);
        usuario.setRol(rol);
        usuario.setActivo(true);

        when(repository.findOptionalByUsernameIgnoreCase(username))
                .thenReturn(Optional.of(usuario));

        GrantedAuthority authority =
                () -> "ROLE_" + rol.name();

        var authenticated =
                new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        List.of(authority)
                );

        AuthenticationManager manager =
                request -> authenticated;

        JwtService jwt = new JwtService(
                TEST_SECRET,
                60000,
                repository
        );

        AuthController controller =
                new AuthController(jwt, null, manager);

        LoginRequest request = new LoginRequest();

        request.setUsername(username);
        request.setPassword("unit-test-only");

        var response = controller.login(request);

        assertNotNull(response.token());

        assertEquals(
                username,
                response.username()
        );

        assertEquals(
                rol.name(),
                response.rol()
        );

        var claims = jwt.parse(response.token());

        assertEquals(
                "ROLE_" + rol.name(),
                claims.get("role", String.class)
        );

        assertEquals(
                username,
                claims.getSubject()
        );

        assertEquals(
                1L,
                claims.get("uid", Long.class)
        );

        assertEquals(
                0L,
                claims.get("sv", Long.class)
        );

        assertNotNull(claims.getExpiration());
    }

    private void verificarSesion(
            Rol rol,
            String username
    ) {

        GrantedAuthority authority =
                () -> "ROLE_" + rol.name();

        var authenticated =
                new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        List.of(authority)
                );

        var session =
                new SessionController().me(authenticated);

        assertEquals(
                username,
                session.username()
        );

        assertEquals(
                rol.name(),
                session.rol()
        );
    }
}