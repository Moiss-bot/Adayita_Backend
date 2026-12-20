package com.adayita.ventas.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public final class PeruTime {

 public static final ZoneId ZONE = ZoneId.of("America/Lima");

 private PeruTime() {
 }

 public static Instant ahora() {
  return Instant.now();
 }

 public static LocalDate hoy() {
  return LocalDate.now(ZONE);
 }

 public static OffsetDateTime convertir(Instant fecha) {
  return fecha == null
          ? null
          : fecha.atZone(ZONE).toOffsetDateTime();
 }
}