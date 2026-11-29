package com.ironhousegym;
import com.ironhousegym.dto.*;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.*;
import com.ironhousegym.soporte.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @Transactional
class EstabilizacionFlujosIntegracionTest {
 @Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;
 @Autowired EvaluacionClienteService evaluaciones;@Autowired CatalogoEjercicioService catalogo;@Autowired PlanificacionRutinaService planes;@Autowired BitacoraClienteService bitacora;@Autowired EntrenamientoService entrenamiento;@Autowired ResumenClienteService resumen;@Autowired SolicitudBajaService bajas;@Autowired AsistenteRutinaService asistente;
 RecepcionDatosPrueba d;Rutina r;EjercicioRutina ejercicio;
 @BeforeEach void preparar(){d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);var ev=evaluaciones.guardar(d.cliente().getId(),EntrenadorFormularios.evaluacion(),d.entrenador().getCorreo());var cat=catalogo.registrar(EntrenadorFormularios.ejercicio(),d.entrenador().getCorreo());r=planes.guardar(d.entrenador(),d.cliente().getId(),EntrenadorFormularios.rutina(ev.getId(),cat.getId()));planes.publicar(d.entrenador(),r.getId());ejercicio=planes.ejerciciosActuales(r).getFirst();}
 SesionForm form(boolean confirmar){var f=new SesionForm();f.setFecha(BitacoraClienteService.hoy());f.setSesionPlanId(ejercicio.getSesionPlan().getId());f.setTokenRegistro(UUID.randomUUID().toString());f.setFinalizar(confirmar);var s=new SerieRealForm();s.setEjercicioId(ejercicio.getId());s.setNumero(1);s.setRepeticiones(9);s.setPeso(new BigDecimal("0.000"));f.getSeries().add(s);return f;}
 @Test void bajaCompletaConservaCuentaHistorialYDeniegaNuevosEntrenamientos(){
  var confirmado=bitacora.guardar(d.cliente(),r.getId(),form(true));
  var solicitud=bajas.registrarSolicitud(d.cliente().getId(),d.vigente().getId(),"Fin de membresía de prueba",d.recepcion().getCorreo());
  assertEquals(EstadoSolicitudBaja.PENDIENTE,solicitud.getEstado());assertEquals(EstadoMembresia.VIGENTE,d.vigente().getEstado());
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->bajas.aprobarSolicitud(solicitud.getId(),d.cliente().getCorreo()));
  bajas.aprobarSolicitud(solicitud.getId(),d.admin().getCorreo());assertEquals(EstadoSolicitudBaja.APROBADA,solicitud.getEstado());assertEquals(EstadoMembresia.DADA_DE_BAJA,d.vigente().getEstado());assertTrue(usuarios.findById(d.cliente().getId()).orElseThrow().isActivo());
  assertThrows(IllegalArgumentException.class,()->bitacora.iniciar(d.cliente(),r.getId(),ejercicio.getSesionPlan().getId()));
  assertEquals(confirmado.getId(),bitacora.propiaSesion(d.cliente(),confirmado.getId()).getId());assertEquals(1,bitacora.detalle(confirmado).size());
 }
 @Test void versionAnteriorSoloConsultaYEntrenamientoConservaVersionOriginal(){
  var registro=bitacora.guardar(d.cliente(),r.getId(),form(true));var nueva=planes.nuevaVersion(d.entrenador(),r.getId());
  assertEquals(r.getId(),entrenamiento.rutinaActualId(d.cliente()));
  planes.publicar(d.entrenador(),nueva.getId());assertEquals(nueva.getId(),entrenamiento.rutinaActualId(d.cliente()));
  assertThrows(IllegalArgumentException.class,()->bitacora.iniciar(d.cliente(),r.getId(),ejercicio.getSesionPlan().getId()));
  assertEquals(r.getId(),bitacora.propiaSesion(d.cliente(),registro.getId()).getRutina().getId());assertEquals(ejercicio.getId(),bitacora.detalle(registro).getFirst().getEjercicio().getId());
 }
 @Test void catalogoEditadoNoCambiaPrescripcionNiResultadosHistoricos(){
  var registro=bitacora.guardar(d.cliente(),r.getId(),form(true));String nombre=ejercicio.getNombre(),instrucciones=ejercicio.getInstruccionesCatalogo();
  var f=catalogo.formulario(ejercicio.getCatalogo().getId(),d.entrenador().getCorreo());f.setNombre("Ejercicio revisado "+UUID.randomUUID());f.setInstrucciones("Instrucciones nuevas del catálogo");catalogo.actualizar(ejercicio.getCatalogo().getId(),f,d.entrenador().getCorreo());
  assertEquals(nombre,bitacora.detalle(registro).getFirst().getEjercicio().getNombre());assertEquals(instrucciones,bitacora.detalle(registro).getFirst().getEjercicio().getInstruccionesCatalogo());assertEquals(0,bitacora.detalle(registro).getFirst().getPeso().compareTo(BigDecimal.ZERO));
 }
 @Test void borradoresNoAparecenEnSeguimientoNiResumenYAjenoSeDeniega(){
  var borrador=bitacora.guardar(d.cliente(),r.getId(),form(false));
  assertTrue(entrenamiento.seguimiento(d.entrenador()).isEmpty());assertEquals(0,resumen.calcular(d.cliente(),BitacoraClienteService.hoy(),BitacoraClienteService.hoy()).sesiones());
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->entrenamiento.sesionEntrenador(d.entrenador(),borrador.getId()));
  var confirmado=bitacora.guardar(d.cliente(),r.getId(),form(true));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->entrenamiento.sesionEntrenador(d.nuevoEntrenador(),confirmado.getId()));
 }
 @Test void borradorConSesionSinEjerciciosSeConservaPeroNoSePublica(){
  var f=planes.formulario(r);f.setId(null);f.getSesiones().getFirst().getEjercicios().clear();f.getSesiones().getFirst().getEjercicios().add(new EjercicioPlanForm());
  var guardado=asistente.guardar(d.entrenador(),d.cliente().getId(),f,false);assertEquals("BORRADOR",guardado.getEstado());assertTrue(planes.ejerciciosActuales(guardado).isEmpty());
  assertThrows(IllegalArgumentException.class,()->planes.publicar(d.entrenador(),guardado.getId()));assertEquals(r.getId(),entrenamiento.rutinaActualId(d.cliente()));
 }
}
