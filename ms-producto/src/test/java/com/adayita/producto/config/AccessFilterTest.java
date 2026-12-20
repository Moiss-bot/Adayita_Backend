package com.adayita.producto.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccessFilterTest {

 private final String secret =
         "ClaveExclusivaParaPruebasUnitariasAdayita2026"
                 + "SinUsoEnProduccion123456789";

 @AfterEach
 void limpiarContexto() {
  SecurityContextHolder.clearContext();
 }

 @Test
 void debeAutenticarAdministrador() throws Exception {
  comprobarToken("ROLE_ADMIN", 60000, true);
 }

 @Test
 void debeAutenticarCajero() throws Exception {
  comprobarToken("ROLE_CAJERO", 60000, true);
 }

 @Test
 void debeRechazarRolVendedor() throws Exception {
  comprobarToken("ROLE_VENDEDOR", 60000, false);
 }

 @Test
 void debeRechazarTokenVencido() throws Exception {
  comprobarToken("ROLE_ADMIN", -60000, false);
 }

 @Test
 void noDebeAutenticarSinToken() throws Exception {
  comprobarAutenticacion(null, null, false);
 }

 @Test
 void debeRechazarTokenInvalido() throws Exception {
  comprobarAutenticacion(
          "token-invalido",
          null,
          false
  );
 }

 private void comprobarToken(
         String role,
         long duracion,
         boolean valido
 ) throws Exception {

  String token = Jwts.builder()
          .subject("usuario-prueba")
          .claim("role", role)
          .claim("uid", 1L)
          .claim("sv", 0L)
          .issuedAt(new Date())
          .expiration(new Date(
                  System.currentTimeMillis() + duracion
          ))
          .signWith(Keys.hmacShaKeyFor(
                  secret.getBytes(StandardCharsets.UTF_8)
          ))
          .compact();

  comprobarAutenticacion(token, role, valido);
 }

 private void comprobarAutenticacion(
         String token,
         String role,
         boolean valido
 ) throws Exception {

  var request = new MockHttpServletRequest(
          "GET", "/api/productos"
  );

  if (token != null) {
   request.addHeader(
           "Authorization",
           "Bearer " + token
   );
  }

  var response = new MockHttpServletResponse();
  var chain = mock(FilterChain.class);

  new AccessFilter(secret)
          .doFilter(request, response, chain);

  var authentication = SecurityContextHolder
          .getContext()
          .getAuthentication();

  if (valido) {

   assertNotNull(authentication);
   assertTrue(authentication.isAuthenticated());
   assertEquals(
           "usuario-prueba",
           authentication.getName()
   );

   assertTrue(authentication.getAuthorities()
           .stream()
           .anyMatch(a -> a.getAuthority().equals(role)));

  } else {

   assertNull(authentication);
  }

  verify(chain).doFilter(request, response);
 }
}