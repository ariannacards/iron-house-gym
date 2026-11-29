package com.ironhousegym.service;
import com.ironhousegym.domain.FechaInicioMembresia;
import com.ironhousegym.domain.VigenciaMembresia;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class FechaInicioPeruTest {
 @Test void medianocheUtcTodaviaEsDiaAnteriorEnPeru(){
  var clock=Clock.fixed(Instant.parse("2026-11-04T02:00:00Z"),ZoneOffset.UTC);
  assertEquals(LocalDate.of(2026,11,3),FechaInicioMembresia.hoy(clock));
  assertDoesNotThrow(()->FechaInicioMembresia.validar(LocalDate.of(2026,11,3),clock));
  assertThrows(IllegalArgumentException.class,()->FechaInicioMembresia.validar(LocalDate.of(2026,11,2),clock));
 }
 @Test void limiteMedianochePeru(){
  var clock=Clock.fixed(Instant.parse("2026-11-04T05:00:00Z"),ZoneOffset.UTC);
  assertEquals(LocalDate.of(2026,11,4),FechaInicioMembresia.hoy(clock));
  assertThrows(IllegalArgumentException.class,()->FechaInicioMembresia.validar(LocalDate.of(2026,11,3),clock));
  assertDoesNotThrow(()->FechaInicioMembresia.validar(LocalDate.of(2026,11,5),clock));
 }
 @Test void vencimientoIncluyeInicioYUltimoDiaEnCambioDeMes(){
  assertEquals(LocalDate.of(2028,3,1),VigenciaMembresia.vencimiento(LocalDate.of(2028,2,1),30));
  assertEquals(LocalDate.of(2026,12,31),VigenciaMembresia.vencimiento(LocalDate.of(2026,12,31),1));
 }
}
