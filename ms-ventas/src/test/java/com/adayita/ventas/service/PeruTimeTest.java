package com.adayita.ventas.service;

import com.adayita.ventas.model.PeruTime;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class PeruTimeTest {

 @Test
 void debeUtilizarZonaHorariaDePeru() {

  assertEquals(
          ZoneId.of("America/Lima"),
          PeruTime.ZONE
  );
 }

 @Test
 void debeConvertirUtcAHoraPeruana() {

  Instant fechaUtc =
          Instant.parse("2026-12-20T15:30:00Z");

  OffsetDateTime resultado =
          PeruTime.convertir(fechaUtc);

  assertEquals(
          OffsetDateTime.parse(
                  "2026-12-20T10:30:00-05:00"
          ),
          resultado
  );
 }

 @Test
 void debeConservarLaFechaCorrectaEnPeru() {

  Instant fechaUtc =
          Instant.parse("2026-12-21T04:30:00Z");

  OffsetDateTime resultado =
          PeruTime.convertir(fechaUtc);

  assertEquals(
          LocalDate.of(2026, 12, 20),
          resultado.toLocalDate()
  );
 }

 @Test
 void debeUtilizarOffsetMenosCinco() {

  OffsetDateTime resultado =
          PeruTime.convertir(Instant.now());

  assertEquals(
          ZoneOffset.ofHours(-5),
          resultado.getOffset()
  );
 }

 @Test
 void debeConservarElInstanteOriginal() {

  Instant fechaOriginal =
          Instant.parse("2026-12-20T18:00:00Z");

  OffsetDateTime resultado =
          PeruTime.convertir(fechaOriginal);

  assertEquals(
          fechaOriginal,
          resultado.toInstant()
  );
 }

 @Test
 void debeObtenerFechaActualDePeru() {

  LocalDate antes =
          LocalDate.now(ZoneId.of("America/Lima"));

  LocalDate resultado =
          PeruTime.hoy();

  LocalDate despues =
          LocalDate.now(ZoneId.of("America/Lima"));

  assertTrue(
          resultado.equals(antes)
                  || resultado.equals(despues)
  );
 }

 @Test
 void debeObtenerInstanteActual() {

  Instant antes = Instant.now();

  Instant resultado = PeruTime.ahora();

  Instant despues = Instant.now();

  assertFalse(resultado.isBefore(antes));

  assertFalse(resultado.isAfter(despues));
 }

 @Test
 void debePermitirFechaNula() {

  assertNull(
          PeruTime.convertir(null)
  );
 }
}