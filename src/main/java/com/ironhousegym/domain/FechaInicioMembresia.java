package com.ironhousegym.domain;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/** Regla de altas nuevas; nunca recalcula ni modifica membresías históricas. */
public final class FechaInicioMembresia {
 public static final ZoneId PERU=ZoneId.of("America/Lima");
 public static final String MENSAJE="La fecha de inicio no puede ser anterior a hoy.";
 private FechaInicioMembresia(){}
 public static LocalDate hoy(){return hoy(Clock.system(PERU));}
 public static LocalDate hoy(Clock clock){return LocalDate.now(clock.withZone(PERU));}
 public static void validar(LocalDate inicio){validar(inicio,Clock.system(PERU));}
 public static void validar(LocalDate inicio,Clock clock){
  if(inicio==null)throw new IllegalArgumentException("Selecciona la fecha de inicio.");
  if(inicio.isBefore(hoy(clock)))throw new IllegalArgumentException(MENSAJE);
 }
}
