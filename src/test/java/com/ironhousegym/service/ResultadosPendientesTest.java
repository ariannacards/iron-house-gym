package com.ironhousegym.service;
import com.ironhousegym.dto.*;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.validation.SeriesRealesInvalidasException;
import java.util.*;
import java.time.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResultadosPendientesTest {
 final UsuarioRepository usuarios=mock(UsuarioRepository.class);
 final MembresiaRepository membresias=mock(MembresiaRepository.class);
 final RutinaRepository rutinas=mock(RutinaRepository.class);
 final SesionPlanificadaRepository planes=mock(SesionPlanificadaRepository.class);
 final EjercicioRutinaRepository ejercicios=mock(EjercicioRutinaRepository.class);
 final SesionEntrenamientoRepository sesiones=mock(SesionEntrenamientoRepository.class);
 final ResultadoSerieRepository resultados=mock(ResultadoSerieRepository.class);
 final BitacoraClienteService servicio=new BitacoraClienteService(usuarios,membresias,rutinas,planes,ejercicios,sesiones,resultados,mock(MovimientoService.class));
 Usuario cliente;Rutina rutina;SesionPlanificada plan;EjercicioRutina ejercicio;
 @BeforeEach void preparar(){
  cliente=new Usuario();cliente.setId(1L);cliente.setRol(Rol.CLIENTE);cliente.setActivo(true);
  rutina=new Rutina();rutina.setId(2L);rutina.setCliente(cliente);rutina.setEstado("PUBLICADA");
  plan=mock(SesionPlanificada.class);when(plan.getId()).thenReturn(3L);when(plan.getRutina()).thenReturn(rutina);
  ejercicio=new EjercicioRutina();ejercicio.setId(4L);ejercicio.setSesionPlan(plan);ejercicio.setNombre("Remo");
  when(usuarios.bloquearCliente(1L)).thenReturn(Optional.of(cliente));when(usuarios.findById(1L)).thenReturn(Optional.of(cliente));
  when(rutinas.findById(2L)).thenReturn(Optional.of(rutina));when(rutinas.findByCliente_IdAndEstadoOrderByIdDesc(1L,"PUBLICADA")).thenReturn(List.of(rutina));
  when(planes.findById(3L)).thenReturn(Optional.of(plan));when(ejercicios.findAll()).thenReturn(List.of(ejercicio));
  var m=new Membresia();m.setCliente(cliente);m.setEstado(EstadoMembresia.VIGENTE);m.setFechaInicio(BitacoraClienteService.hoy());m.setFechaVencimiento(BitacoraClienteService.hoy().plusDays(30));when(membresias.findAllByOrderByIdDesc()).thenReturn(List.of(m));
  when(sesiones.saveAndFlush(any())).thenAnswer(i->{SesionEntrenamiento s=i.getArgument(0);s.setId(8L);return s;});
 }
 SesionForm formulario(boolean confirmar,Integer reps){
  var f=new SesionForm();f.setFecha(BitacoraClienteService.hoy());f.setSesionPlanId(3L);f.setFinalizar(confirmar);f.setTokenRegistro(UUID.randomUUID().toString());
  var row=new SerieRealForm();row.setEjercicioId(4L);row.setNumero(1);row.setRepeticiones(reps);row.setObservaciones("Pendiente de revisar");f.getSeries().add(row);return f;
 }
 @Test void borradorConservaRepeticionesPendientesSinConvertirACero(){
  var s=servicio.guardar(cliente,2L,formulario(false,null));assertEquals("BORRADOR",s.getEstado());
  var captor=org.mockito.ArgumentCaptor.forClass(ResultadoSerie.class);verify(resultados).saveAndFlush(captor.capture());assertNull(captor.getValue().getRepeticiones());
 }
 @Test void confirmarExigeCompletarCampoConErrorEspecifico(){
  var ex=assertThrows(SeriesRealesInvalidasException.class,()->servicio.guardar(cliente,2L,formulario(true,null)));
  assertTrue(ex.getErrores().containsKey("series[0].repeticiones"));verify(sesiones,never()).saveAndFlush(any());
 }
 @Test void ceroExplicitoSeConservaYNoSeConfundeConPendiente(){
  servicio.guardar(cliente,2L,formulario(true,0));var captor=org.mockito.ArgumentCaptor.forClass(ResultadoSerie.class);verify(resultados).saveAndFlush(captor.capture());assertEquals(Integer.valueOf(0),captor.getValue().getRepeticiones());
 }
 @Test void negativoSeRechazaTambienEnBorrador(){
  var ex=assertThrows(SeriesRealesInvalidasException.class,()->servicio.guardar(cliente,2L,formulario(false,-1)));assertTrue(ex.getErrores().containsKey("series[0].repeticiones"));verifyNoInteractions(resultados);
 }
 @Test void reenvioIdenticoConfirmadoEsIdempotente(){
  var f=formulario(true,10);var s=servicio.guardar(cliente,2L,f);
  when(sesiones.findByCliente_IdAndTokenRegistro(1L,f.getTokenRegistro())).thenReturn(Optional.of(s));
  assertSame(s,servicio.guardar(cliente,2L,f));verify(sesiones,times(1)).saveAndFlush(any());verify(resultados,times(1)).saveAndFlush(any());
 }
 @Test void recuperarConservaFechaSesionObservacionesYPendiente(){
  var f=formulario(false,null);f.setObservaciones("Sesión guardada");var s=servicio.guardar(cliente,2L,f);
  when(sesiones.findById(8L)).thenReturn(Optional.of(s));var row=new ResultadoSerie();row.setEjercicio(ejercicio);row.setNumero(1);row.setObservaciones("Pendiente de revisar");
  when(resultados.findBySesion_IdAndRevisionOrderByEjercicio_IdAscNumeroAsc(8L,s.getRevision())).thenReturn(List.of(row));
  var leido=servicio.formulario(cliente,8L);assertEquals(s.getFecha(),leido.getFecha());assertEquals(3L,leido.getSesionPlanId());assertEquals("Sesión guardada",leido.getObservaciones());assertNull(leido.getSeries().getFirst().getRepeticiones());assertEquals(f.getTokenRegistro(),leido.getTokenRegistro());
 }
}
