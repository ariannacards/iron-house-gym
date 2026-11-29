package com.ironhousegym.service;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InicioBitacoraTest {
 private final UsuarioRepository usuarios=mock(UsuarioRepository.class);
 private final MembresiaRepository membresias=mock(MembresiaRepository.class);
 private final RutinaRepository rutinas=mock(RutinaRepository.class);
 private final SesionPlanificadaRepository planes=mock(SesionPlanificadaRepository.class);
 private final SesionEntrenamientoRepository sesiones=mock(SesionEntrenamientoRepository.class);
 private final ResultadoSerieRepository resultados=mock(ResultadoSerieRepository.class);
 private final BitacoraClienteService servicio=new BitacoraClienteService(usuarios,membresias,rutinas,planes,mock(EjercicioRutinaRepository.class),sesiones,resultados,mock(MovimientoService.class));
 private Usuario cliente;
 @BeforeEach void preparar(){
  cliente=new Usuario();cliente.setId(1L);cliente.setRol(Rol.CLIENTE);cliente.setActivo(true);
  when(usuarios.bloquearCliente(1L)).thenReturn(Optional.of(cliente));when(usuarios.findById(1L)).thenReturn(Optional.of(cliente));
  var r=new Rutina();r.setId(2L);r.setCliente(cliente);r.setEstado("PUBLICADA");
  when(rutinas.findById(2L)).thenReturn(Optional.of(r));when(rutinas.findByCliente_IdAndEstadoOrderByIdDesc(1L,"PUBLICADA")).thenReturn(List.of(r));
  var p=mock(SesionPlanificada.class);when(p.getId()).thenReturn(3L);when(p.getRutina()).thenReturn(r);when(p.getVersion()).thenReturn(r.getEstructuraVersion());when(planes.findById(3L)).thenReturn(Optional.of(p));
  var m=new Membresia();m.setCliente(cliente);m.setFechaInicio(BitacoraClienteService.hoy());m.setFechaVencimiento(BitacoraClienteService.hoy().plusDays(10));when(membresias.findAllByOrderByIdDesc()).thenReturn(List.of(m));
  when(sesiones.saveAndFlush(any())).thenAnswer(i->{SesionEntrenamiento s=i.getArgument(0);s.setId(4L);return s;});
 }
 @Test void creaBorradorPersistenteSinResultadosInventados(){
  var s=servicio.iniciar(cliente,2L,3L);
  assertEquals("BORRADOR",s.getEstado());assertEquals(BitacoraClienteService.hoy(),s.getFecha());assertNotNull(s.getTokenRegistro());
  verify(sesiones).saveAndFlush(s);verifyNoInteractions(resultados);
 }
 @Test void iniciarDeNuevoContinuaElMismoBorrador(){
  var s=new SesionEntrenamiento();s.setId(8L);s.setEstado("BORRADOR");
  when(sesiones.findFirstByCliente_IdAndRutina_IdAndSesionPlan_IdAndEstadoOrderByIdDesc(1L,2L,3L,"BORRADOR")).thenReturn(Optional.of(s));
  assertSame(s,servicio.iniciar(cliente,2L,3L));verify(sesiones,never()).saveAndFlush(any());verifyNoInteractions(resultados);
 }
 @Test void noIniciaSinMembresiaVigente(){
  when(membresias.findAllByOrderByIdDesc()).thenReturn(List.of());
  assertThrows(IllegalArgumentException.class,()->servicio.iniciar(cliente,2L,3L));verify(sesiones,never()).saveAndFlush(any());
 }
}
