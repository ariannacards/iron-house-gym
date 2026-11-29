package com.ironhousegym;
import com.ironhousegym.entity.*;import com.ironhousegym.dto.*;import com.ironhousegym.repository.*;import com.ironhousegym.service.*;import com.ironhousegym.soporte.*;
import java.time.*;import java.math.BigDecimal;import java.util.*;
import org.junit.jupiter.api.*;import org.junit.jupiter.params.ParameterizedTest;import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.security.access.AccessDeniedException;import org.springframework.test.context.ActiveProfiles;import org.springframework.test.web.servlet.MockMvc;import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class ClienteIntegracionTest {
 @Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;
 @Autowired EvaluacionClienteService evaluaciones;@Autowired CatalogoEjercicioService catalogo;@Autowired PlanificacionRutinaService planes;@Autowired EntrenamientoService entrenamiento;@Autowired BitacoraClienteService bitacora;@Autowired ResumenClienteService resumen;@Autowired MembresiaService recepcion;
 @Autowired RutinaRepository rutinas;@Autowired SesionEntrenamientoRepository sesiones;@Autowired ResultadoSerieRepository series;@Autowired MockMvc mvc;@Autowired JdbcTemplate jdbc;
 RecepcionDatosPrueba d;Rutina r;EjercicioRutina ejercicio;
 @BeforeEach void preparar(){d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);var ev=evaluaciones.guardar(d.cliente().getId(),EntrenadorFormularios.evaluacion(),d.entrenador().getCorreo());var cat=catalogo.registrar(EntrenadorFormularios.ejercicio(),d.entrenador().getCorreo());r=planes.guardar(d.entrenador(),d.cliente().getId(),EntrenadorFormularios.rutina(ev.getId(),cat.getId()));planes.publicar(d.entrenador(),r.getId());ejercicio=planes.ejerciciosActuales(r).getFirst();}
 org.springframework.test.web.servlet.request.RequestPostProcessor como(Usuario u){return user(u.getCorreo()).roles(u.getRol().name());}
 SesionForm form(){var f=new SesionForm();f.setFecha(BitacoraClienteService.hoy());f.setSesionPlanId(ejercicio.getSesionPlan().getId());f.setTokenRegistro(UUID.randomUUID().toString());f.setFinalizar(true);f.setObservaciones("Sin molestias");f.getSeries().add(fila(1,10,"20.125"));f.getSeries().add(fila(2,8,"22.500"));return f;}
 SerieRealForm fila(int n,int reps,String peso){var row=new SerieRealForm();row.setEjercicioId(ejercicio.getId());row.setNumero(n);row.setRepeticiones(reps);row.setPeso(peso==null?null:new BigDecimal(peso));row.setObservaciones("Técnica controlada");return row;}
 SesionEntrenamiento guardar(){return bitacora.guardar(d.cliente(),r.getId(),form());}
 @Test void CP01_rutinaPublicada()throws Exception{mvc.perform(get("/mis-rutinas/"+r.getId()).with(como(d.cliente()))).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Build")));}
 @Test void CP02_borradorDenegado()throws Exception{r.setEstado("BORRADOR");rutinas.saveAndFlush(r);mvc.perform(get("/mis-rutinas/"+r.getId()).with(como(d.cliente()))).andExpect(status().isForbidden());}
 @Test void CP03_rutinaAjena()throws Exception{mvc.perform(get("/mis-rutinas/"+r.getId()).with(como(d.otroCliente()))).andExpect(status().isForbidden());}
 @Test void CP04_planConInstrucciones()throws Exception{
  var respuesta=mvc.perform(get("/mis-rutinas/"+r.getId()+"/registrar").param("sesionPlanId",ejercicio.getSesionPlan().getId().toString()).with(como(d.cliente())))
   .andExpect(status().isOk()).andExpect(model().attributeExists("sesionForm","ejercicios"))
   .andExpect(content().string(org.hamcrest.Matchers.containsString("Mantener el movimiento controlado")))
   .andExpect(content().string(org.hamcrest.Matchers.containsString("data-plan-ejercicio"))).andReturn();
  var f=(SesionForm)respuesta.getModelAndView().getModel().get("sesionForm");
  assertEquals(ejercicio.getSesionPlan().getId(),f.getSesionPlanId());
  assertTrue(f.getSeries().stream().allMatch(x->x.getRepeticiones()==null&&x.getPeso()==null),"La prescripción no debe convertirse en resultado real");
 }
 @Test void CP05_registroEstructurado(){var s=guardar();assertEquals("COMPLETADO",s.getEstado());assertEquals(d.cliente().getId(),s.getCliente().getId());assertEquals(ejercicio.getSesionPlan().getId(),s.getSesionPlan().getId());assertEquals("Sin molestias",s.getObservaciones());assertEquals("",s.getResultados());}
 @Test void CP06_variasSeries(){var s=guardar();var rows=bitacora.detalle(s);assertEquals(2,rows.size());assertEquals(List.of(1,2),rows.stream().map(ResultadoSerie::getNumero).toList());assertEquals(List.of(10,8),rows.stream().map(ResultadoSerie::getRepeticiones).toList());}
 @Test void CP07_pesoDecimalExacto(){var row=bitacora.detalle(guardar()).getFirst();assertEquals(0,new BigDecimal("20.125").compareTo(row.getPeso()));}
 @ParameterizedTest @ValueSource(ints={-1,Integer.MIN_VALUE}) void CP08_repsNegativas(int n){var f=form();f.getSeries().getFirst().setRepeticiones(n);assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void CP08_pesoNegativo(){var f=form();f.getSeries().getFirst().setPeso(new BigDecimal("-0.001"));assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void CP08_ceroEsNoNegativo(){var f=form();f.getSeries().getFirst().setRepeticiones(0);f.getSeries().getFirst().setPeso(BigDecimal.ZERO);assertEquals(0,bitacora.detalle(bitacora.guardar(d.cliente(),r.getId(),f)).getFirst().getRepeticiones());}
 @Test void CP08_pesoOpcional(){var f=form();f.getSeries().getFirst().setPeso(null);assertNull(bitacora.detalle(bitacora.guardar(d.cliente(),r.getId(),f)).getFirst().getPeso());}
 @Test void CP08_masDeTresDecimales(){var f=form();f.getSeries().getFirst().setPeso(new BigDecimal("1.0001"));assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void CP08_repsObligatorias(){var f=form();f.getSeries().getFirst().setRepeticiones(null);assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void CP08_numeroSeriePositivo(){var f=form();f.getSeries().getFirst().setNumero(0);assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void CP08_seriesDuplicadas(){var f=form();f.getSeries().getLast().setNumero(1);assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void CP09_ejercicioAjeno(){var f=form();f.getSeries().getFirst().setEjercicioId(-1L);assertThrows(AccessDeniedException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));assertTrue(entrenamiento.historial(d.cliente()).isEmpty());}
 @Test void CP10_sesionAjena(){assertThrows(AccessDeniedException.class,()->bitacora.guardar(d.otroCliente(),r.getId(),form()));}
 @Test void CP10_sesionDeOtraRutina(){var f=form();f.setSesionPlanId(-1L);assertThrows(AccessDeniedException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @ParameterizedTest @EnumSource(value=EstadoMembresia.class,names={"VENCIDA","DADA_DE_BAJA"}) void CP11_sinVigencia(EstadoMembresia estado){d.vigente().setEstado(estado);membresias.saveAndFlush(d.vigente());assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),form()));}
 @Test void CP11_vencimientoEfectivo(){d.vigente().setFechaVencimiento(BitacoraClienteService.hoy().minusDays(1));membresias.saveAndFlush(d.vigente());assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),form()));}
 @Test void CP11_inicioFuturo(){d.vigente().setFechaInicio(BitacoraClienteService.hoy().plusDays(1));membresias.saveAndFlush(d.vigente());assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),form()));}
 @Test void CP11_cuentaInactiva(){d.cliente().setActivo(false);usuarios.saveAndFlush(d.cliente());assertThrows(AccessDeniedException.class,()->bitacora.guardar(d.cliente(),r.getId(),form()));}
 @ParameterizedTest @EnumSource(value=EstadoMembresia.class,names={"VENCIDA","DADA_DE_BAJA"}) void CP12_13_historialConMembresiaTerminada(EstadoMembresia estado)throws Exception{var s=guardar();d.vigente().setEstado(estado);membresias.saveAndFlush(d.vigente());mvc.perform(get("/mi-historial/"+s.getId()).with(como(d.cliente()))).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("20.125")));assertEquals(2,bitacora.detalle(bitacora.propiaSesion(d.cliente(),s.getId())).size());}
 @Test void CP14_dobleEnvio(){var f=form();var a=bitacora.guardar(d.cliente(),r.getId(),f);var b=bitacora.guardar(d.cliente(),r.getId(),f);assertEquals(a.getId(),b.getId());assertEquals(1,entrenamiento.historial(d.cliente()).size());assertEquals(2,bitacora.detalle(a).size());}
 @Test void CP14_tokenConContenidoDiferente(){var f=form();bitacora.guardar(d.cliente(),r.getId(),f);f.getSeries().getFirst().setRepeticiones(99);assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void CP14_nuevaSesionMismoDiaPermitida(){guardar();guardar();assertEquals(2,entrenamiento.historial(d.cliente()).size());}
 @Test void CP16_detalleAjenoDenegado()throws Exception{var s=guardar();mvc.perform(get("/mi-historial/"+s.getId()).with(como(d.otroCliente()))).andExpect(status().isForbidden());}
 @Test void CP17_calendarioRegistradas()throws Exception{
  var s=guardar();var dias=resumen.calendario(d.cliente(),YearMonth.from(BitacoraClienteService.hoy()));
  assertEquals(1,dias.stream().mapToInt(x->x.sesiones().size()).sum());
  var resultado=mvc.perform(get("/mi-calendario").with(como(d.cliente()))).andExpect(status().isOk())
   .andExpect(model().attribute("registros",org.hamcrest.Matchers.hasSize(1)))
   .andExpect(content().string(org.hamcrest.Matchers.containsString("calendar-count"))).andReturn();
  assertTrue(resultado.getResponse().getContentAsString().contains("/mi-historial/"+s.getId()));
 }
 @Test void CP18_calendarioVacio()throws Exception{
  mvc.perform(get("/mi-calendario").with(como(d.cliente()))).andExpect(status().isOk())
   .andExpect(model().attribute("registros",org.hamcrest.Matchers.empty()))
   .andExpect(model().attribute("dias",org.hamcrest.Matchers.hasSize(42)))
   .andExpect(content().string(org.hamcrest.Matchers.containsString("Sin entrenamientos confirmados en este periodo.")));
 }
 @Test void CP19_diferentesMeses(){var f=form();f.setFecha(BitacoraClienteService.hoy().minusMonths(1));bitacora.guardar(d.cliente(),r.getId(),f);assertEquals(0,resumen.mes(d.cliente(),YearMonth.from(BitacoraClienteService.hoy())).size());assertEquals(1,resumen.mes(d.cliente(),YearMonth.from(f.getFecha())).size());}
 @Test void CP19_febreroBisiesto(){assertEquals(42,resumen.calendario(d.cliente(),YearMonth.of(2024,2)).size());assertTrue(resumen.calendario(d.cliente(),YearMonth.of(2024,2)).stream().anyMatch(x->x.fecha().equals(LocalDate.of(2024,2,29))&&x.enMes()));}
 @Test void CP19_mesInvalido()throws Exception{mvc.perform(get("/mi-calendario").param("mes","2026-99").with(como(d.cliente()))).andExpect(status().isBadRequest());}
 @Test void CP20_resumenFormula(){guardar();var v=resumen.calcular(d.cliente(),BitacoraClienteService.hoy(),BitacoraClienteService.hoy());assertEquals(1,v.sesiones());assertEquals(1,v.ejercicios());assertEquals(2,v.series());assertEquals(18,v.repeticiones());assertEquals(0,new BigDecimal("22.5").compareTo(v.puntos().getFirst().pesoMaximo()));assertFalse(v.evolucionDisponible());}
 @Test void CP21_evolucionMismoEjercicio(){guardar();var f=form();f.setFecha(BitacoraClienteService.hoy().minusDays(1));f.getSeries().getLast().setPeso(new BigDecimal("19.5"));bitacora.guardar(d.cliente(),r.getId(),f);var v=resumen.calcular(d.cliente(),f.getFecha(),BitacoraClienteService.hoy());assertTrue(v.evolucionDisponible());assertEquals(2,v.puntos().size());}
 @Test void CP22_sinDatos()throws Exception{
  var v=resumen.calcular(d.cliente(),BitacoraClienteService.hoy(),BitacoraClienteService.hoy());
  assertEquals(0,v.sesiones());assertTrue(v.puntos().isEmpty());assertTrue(v.comparaciones().isEmpty());assertFalse(v.evolucionDisponible());
  mvc.perform(get("/mi-progreso").with(como(d.cliente()))).andExpect(status().isOk())
   .andExpect(model().attributeExists("resumen")).andExpect(content().string(org.hamcrest.Matchers.containsString("Registra el mismo ejercicio en dos fechas distintas para compararlo.")));
 }
 @Test void CP20_periodoInvertido()throws Exception{mvc.perform(get("/mi-progreso").param("desde","2026-10-30").param("hasta","2026-10-01").with(como(d.cliente()))).andExpect(status().isOk()).andExpect(model().attributeExists("error"));}
 @Test void CP23_24_seguimientoYReasignacion()throws Exception{var s=guardar();mvc.perform(get("/seguimiento/"+s.getId()).with(como(d.entrenador()))).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Resultados reales por serie")));mvc.perform(get("/seguimiento/progreso/"+d.otroCliente().getId()).with(como(d.entrenador()))).andExpect(status().isForbidden());recepcion.reasignarEntrenador(d.cliente().getId(),d.nuevoEntrenador().getId(),d.recepcion().getCorreo());mvc.perform(get("/seguimiento/progreso/"+d.cliente().getId()).with(como(d.entrenador()))).andExpect(status().isForbidden());mvc.perform(get("/seguimiento/progreso/"+d.cliente().getId()).with(como(d.nuevoEntrenador()))).andExpect(status().isOk());}
 @Test void CP25_membresiaPerfil()throws Exception{mvc.perform(get("/mi-membresia").with(como(d.cliente()))).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString(d.tipo().getNombre())));mvc.perform(get("/perfil").with(como(d.cliente()))).andExpect(status().isOk());}
 @Test void CP26_legacyIntacto(){var s=new SesionEntrenamiento();s.setRutina(r);s.setCliente(d.cliente());s.setFecha(BitacoraClienteService.hoy().minusDays(10));s.setEstado("COMPLETADO");s.setResultados("Texto histórico: peso sin unidad ni series precisas");sesiones.saveAndFlush(s);String antes=jdbc.queryForObject("select row_to_json(s)::text from gym_sesiones s where id=?",String.class,s.getId());guardar();assertEquals(antes,jdbc.queryForObject("select row_to_json(s)::text from gym_sesiones s where id=?",String.class,s.getId()));assertTrue(bitacora.detalle(s).isEmpty());var v=resumen.calcular(d.cliente(),s.getFecha(),BitacoraClienteService.hoy());assertEquals(2,v.sesiones());assertEquals(2,v.series());}
 @ParameterizedTest @EnumSource(value=Rol.class,names={"ADMINISTRADOR","RECEPCION","ENTRENADOR"}) void CP27_roles(Rol rol)throws Exception{var actor=switch(rol){case ADMINISTRADOR->d.admin();case RECEPCION->d.recepcion();default->d.entrenador();};mvc.perform(get("/mi-calendario").with(como(actor))).andExpect(status().isForbidden());mvc.perform(get("/mi-progreso").with(como(actor))).andExpect(status().isForbidden());}
 @Test void CSRFobligatorio()throws Exception{mvc.perform(post("/mis-rutinas/"+r.getId()+"/registrar").with(como(d.cliente()))).andExpect(status().isForbidden());}
 @Test void borradorEditableConservaRevision(){var f=form();f.setFinalizar(false);var s=bitacora.guardar(d.cliente(),r.getId(),f);f.setId(s.getId());f.getSeries().getFirst().setRepeticiones(11);f.setFinalizar(true);bitacora.guardar(d.cliente(),r.getId(),f);assertEquals(2,s.getRevision());assertEquals(10,series.findBySesion_IdAndRevisionOrderByEjercicio_IdAscNumeroAsc(s.getId(),1).getFirst().getRepeticiones());assertEquals(11,bitacora.detalle(s).getFirst().getRepeticiones());assertEquals(2,resumen.calcular(d.cliente(),f.getFecha(),f.getFecha()).series());}
 @Test void completadoInmutable(){var f=form();var s=bitacora.guardar(d.cliente(),r.getId(),f);f.setId(s.getId());f.getSeries().getFirst().setRepeticiones(11);assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void confirmarSinSeriesRechazado(){var f=form();f.getSeries().clear();assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void fechaFuturaRechazada(){var f=form();f.setFecha(BitacoraClienteService.hoy().plusDays(1));assertThrows(IllegalArgumentException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));}
 @Test void despuesDeReasignarPuedeRegistrar(){recepcion.reasignarEntrenador(d.cliente().getId(),d.nuevoEntrenador().getId(),d.recepcion().getCorreo());d.entrenador().setActivo(false);usuarios.saveAndFlush(d.entrenador());assertEquals("COMPLETADO",guardar().getEstado());}
}
