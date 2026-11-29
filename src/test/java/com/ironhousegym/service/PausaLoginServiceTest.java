package com.ironhousegym.service;

import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import static org.junit.jupiter.api.Assertions.*;

class PausaLoginServiceTest {
 private final MockHttpSession session=new MockHttpSession();
 private final Instant inicio=Instant.parse("2026-11-17T21:00:00Z");
 private PausaLoginService servicio(int segundos){return new PausaLoginService(Clock.fixed(inicio.plusSeconds(segundos),ZoneOffset.UTC));}
 @Test void tresFallosPausanCincoMinutos(){
  var s=servicio(0);s.fallo(session);s.fallo(session);assertEquals(0,s.restantes(session));s.fallo(session);assertEquals(300,s.restantes(session));
 }
 @Test void refrescarYConsultarOtraPestanaNoReiniciaElPlazo(){
  var s=servicio(0);s.fallo(session);s.fallo(session);s.fallo(session);
  assertEquals(239,servicio(61).restantes(session));assertEquals(239,servicio(61).restantes(session));
 }
 @Test void noSeExtiendeElBloqueoConMasSolicitudes(){
  var s=servicio(0);s.fallo(session);s.fallo(session);s.fallo(session);
  servicio(90).fallo(session);assertEquals(210,servicio(90).restantes(session));
 }
 @Test void alVencerPermiteIntentarConContadorNuevo(){
  var s=servicio(0);s.fallo(session);s.fallo(session);s.fallo(session);
  assertEquals(0,servicio(300).restantes(session));servicio(301).fallo(session);assertEquals(0,servicio(301).restantes(session));
 }
 @Test void exitoReiniciaFallosConsecutivos(){
  var s=servicio(0);s.fallo(session);s.fallo(session);s.exito(session);s.fallo(session);assertEquals(0,s.restantes(session));
 }
 @Test void noUsaDatosDeCuentaNiComparteEstadoEntreNavegadores(){
  var s=servicio(0);s.fallo(session);s.fallo(session);s.fallo(session);assertEquals(0,s.restantes(new MockHttpSession()));assertEquals(0,s.restantes(null));
 }
}
