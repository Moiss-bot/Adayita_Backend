package com.adayita.auth.controller;

import com.adayita.auth.config.SecurityConfig;
import com.adayita.auth.jwt.JwtAuthenticationFilter;
import com.adayita.auth.jwt.JwtService;
import com.adayita.auth.model.Rol;
import com.adayita.auth.model.Usuario;
import com.adayita.auth.repository.UsuarioRepository;
import com.adayita.auth.service.AuthService;
import com.adayita.auth.service.UsuarioDetailsService;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        AuthController.class,
        PasswordController.class,
        SessionController.class
})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class
})
class UserPermissionsTest {

 @Autowired
 private MockMvc mvc;

 @MockitoBean
 private JwtService jwt;

 @MockitoBean
 private UsuarioRepository users;

 @MockitoBean
 private AuthService service;

 @MockitoBean
 private UsuarioDetailsService details;

 private void login(String name, Rol role) {

  configurarUsuario(name, role, true, 0L, 0L);
 }

 private void configurarUsuario(
         String name,
         Rol role,
         boolean activo,
         long versionUsuario,
         long versionToken
 ) {

  Usuario user = new Usuario();

  user.setId(1L);
  user.setUsername(name);
  user.setRol(role);
  user.setActivo(activo);

  for (long i = 0; i < versionUsuario; i++) {
   user.invalidarSesiones();
  }

  var claims = Jwts.claims()
          .subject(name)
          .expiration(
                  new Date(
                          System.currentTimeMillis() + 60000
                  )
          )
          .add("role", "ROLE_" + role.name())
          .add("uid", 1L)
          .add("sv", versionToken)
          .build();

  when(jwt.parse(name))
          .thenReturn(claims);

  when(users.findOptionalByUsernameIgnoreCase(name))
          .thenReturn(Optional.of(user));
 }

 @Test
 void cajeroNoPuedeListarUsuarios() throws Exception {

  login("cajero", Rol.CAJERO);

  mvc.perform(
          get("/api/auth/usuarios")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer cajero"
                  )
  ).andExpect(status().isForbidden());

  verifyNoInteractions(service);
 }

 @Test
 void cajeroNoPuedeListarUsuariosInactivos() throws Exception {

  login("cajero", Rol.CAJERO);

  mvc.perform(
          get("/api/auth/usuarios/inactivos")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer cajero"
                  )
  ).andExpect(status().isForbidden());

  verifyNoInteractions(service);
 }

 @Test
 void cajeroNoPuedeCrearAdministrador() throws Exception {

  login("cajero", Rol.CAJERO);

  mvc.perform(
          post("/api/auth/usuarios")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer cajero"
                  )
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                                {
                                    "username": "nuevo-admin",
                                    "password": "password-prueba",
                                    "email": "test@example.invalid",
                                    "rol": "ADMIN"
                                }
                                """)
  ).andExpect(status().isForbidden());

  verifyNoInteractions(service);
 }

 @Test
 void cajeroNoPuedeEliminarUsuario() throws Exception {

  login("cajero", Rol.CAJERO);

  mvc.perform(
          delete("/api/auth/usuarios/2")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer cajero"
                  )
  ).andExpect(status().isForbidden());

  verifyNoInteractions(service);
 }

 @Test
 void cajeroNoPuedeRestaurarUsuario() throws Exception {

  login("cajero", Rol.CAJERO);

  mvc.perform(
          patch("/api/auth/usuarios/2/reactivar")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer cajero"
                  )
  ).andExpect(status().isForbidden());

  verifyNoInteractions(service);
 }

 @Test
 void cajeroNoPuedeCambiarPassword() throws Exception {

  login("cajero", Rol.CAJERO);

  mvc.perform(
          post("/api/auth/password")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer cajero"
                  )
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                                {
                                    "currentPassword": "password-actual",
                                    "newPassword": "password-nuevo"
                                }
                                """)
  ).andExpect(status().isForbidden());

  verifyNoInteractions(service);
 }

 @Test
 void adminPuedeListarUsuarios() throws Exception {

  login("admin", Rol.ADMIN);

  when(service.listarUsuarios())
          .thenReturn(List.of());

  mvc.perform(
          get("/api/auth/usuarios")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer admin"
                  )
  ).andExpect(status().isOk());

  verify(service).listarUsuarios();
 }

 @Test
 void adminPuedeListarUsuariosInactivos() throws Exception {

  login("admin", Rol.ADMIN);

  when(service.listarUsuariosInactivos())
          .thenReturn(List.of());

  mvc.perform(
          get("/api/auth/usuarios/inactivos")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer admin"
                  )
  ).andExpect(status().isOk());

  verify(service).listarUsuariosInactivos();
 }

 @Test
 void adminPuedeEliminarUsuario() throws Exception {

  login("admin", Rol.ADMIN);

  mvc.perform(
          delete("/api/auth/usuarios/2")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer admin"
                  )
  ).andExpect(status().isNoContent());

  verify(service).eliminarUsuario(2L);
 }

 @Test
 void adminPuedeRestaurarUsuario() throws Exception {

  login("admin", Rol.ADMIN);

  Usuario usuario = new Usuario();

  usuario.setId(2L);
  usuario.setUsername("cajero");
  usuario.setRol(Rol.CAJERO);
  usuario.setActivo(true);

  when(service.reactivarUsuario(2L))
          .thenReturn(usuario);

  mvc.perform(
                  patch("/api/auth/usuarios/2/reactivar")
                          .header(
                                  HttpHeaders.AUTHORIZATION,
                                  "Bearer admin"
                          )
          )
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.activo").value(true));

  verify(service).reactivarUsuario(2L);
 }

 @Test
 void usuarioSinTokenNoPuedeListarUsuarios() throws Exception {

  mvc.perform(
          get("/api/auth/usuarios")
  ).andExpect(status().isUnauthorized());

  verifyNoInteractions(service);
 }

 @Test
 void cajeroPuedeConsultarSuSesion() throws Exception {

  login("cajero", Rol.CAJERO);

  mvc.perform(
                  get("/api/auth/me")
                          .header(
                                  HttpHeaders.AUTHORIZATION,
                                  "Bearer cajero"
                          )
          )
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.username").value("cajero"))
          .andExpect(jsonPath("$.rol").value("CAJERO"));
 }

 @Test
 void usuarioInactivoNoPuedeAcceder() throws Exception {

  configurarUsuario(
          "cajero",
          Rol.CAJERO,
          false,
          0L,
          0L
  );

  mvc.perform(
          get("/api/auth/me")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer cajero"
                  )
  ).andExpect(status().isUnauthorized());
 }

 @Test
 void usuarioConSesionInvalidadaNoPuedeAcceder()
         throws Exception {

  configurarUsuario(
          "cajero",
          Rol.CAJERO,
          true,
          1L,
          0L
  );

  mvc.perform(
          get("/api/auth/me")
                  .header(
                          HttpHeaders.AUTHORIZATION,
                          "Bearer cajero"
                  )
  ).andExpect(status().isUnauthorized());
 }
}