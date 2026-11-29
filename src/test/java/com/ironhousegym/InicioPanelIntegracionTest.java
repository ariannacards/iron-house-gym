package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.soporte.RecepcionDatosPrueba;
import com.ironhousegym.soporte.EntrenadorFormularios;
import com.ironhousegym.service.*;
import com.ironhousegym.dto.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifica Inicio real, no una redirección redundante; PostgreSQL aislado. */
@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class InicioPanelIntegracionTest {
 @Autowired MockMvc mvc;
 @Autowired UsuarioRepository usuarios;
 @Autowired MembresiaRepository membresias;
 @Autowired TipoMembresiaCatalogoRepository tipos;
 @Autowired PasswordEncoder encoder;
 @Autowired PanelInicioService paneles;
 @Autowired EvaluacionClienteService evaluaciones;
 @Autowired CatalogoEjercicioService catalogo;
 @Autowired PlanificacionRutinaService planes;
 @Autowired BitacoraClienteService bitacora;
 @Autowired MembresiaService servicioMembresia;
 @Autowired SolicitudBajaService bajas;
 @Autowired JdbcTemplate jdbc;
 RecepcionDatosPrueba datos;
 @BeforeEach void preparar(){datos=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);}
 @ParameterizedTest @EnumSource(Rol.class)
 void inicioEsPaginaPropiaConDatosDelActor(Rol rol)throws Exception{
  var actor=switch(rol){case ADMINISTRADOR->datos.admin();case RECEPCION->datos.recepcion();case ENTRENADOR->datos.entrenador();case CLIENTE->datos.cliente();};
  mvc.perform(get("/").with(user(actor.getCorreo()).roles(rol.name())))
   .andExpect(status().isOk())
   .andExpect(view().name(switch(rol){case ADMINISTRADOR,RECEPCION->"inicio";case ENTRENADOR->"inicio-entrenador";case CLIENTE->"inicio-cliente";}))
   .andExpect(model().attributeExists("panel"))
   .andExpect(content().string(org.hamcrest.Matchers.containsString(actor.getNombre())));
 }
 long valor(PanelInicioDTO panel,String clave){return panel.indicadores().stream().filter(i->i.clave().equals(clave)).findFirst().orElseThrow().valor();}
 Rutina rutina(Usuario cliente,Usuario entrenador,boolean publicada){
  var ev=evaluaciones.guardar(cliente.getId(),EntrenadorFormularios.evaluacion(),entrenador.getCorreo());
  var ej=catalogo.registrar(EntrenadorFormularios.ejercicio(),entrenador.getCorreo());
  var r=planes.guardar(entrenador,cliente.getId(),EntrenadorFormularios.rutina(ev.getId(),ej.getId()));
  if(publicada)planes.publicar(entrenador,r.getId());return r;
 }
 SesionEntrenamiento sesion(Usuario cliente,Rutina rutina,boolean confirmar,LocalDate fecha){
  var e=planes.ejerciciosActuales(rutina).getFirst();var f=new SesionForm();f.setFecha(fecha);
  f.setSesionPlanId(e.getSesionPlan().getId());f.setTokenRegistro(UUID.randomUUID().toString());f.setFinalizar(confirmar);
  var fila=new SerieRealForm();fila.setEjercicioId(e.getId());fila.setNumero(1);fila.setRepeticiones(12);fila.setPeso(new BigDecimal("20.125"));f.getSeries().add(fila);
  return bitacora.guardar(cliente,rutina.getId(),f);
 }
 void asignarOtro(){RecepcionDatosPrueba.crearMembresia(membresias,datos.otroCliente(),datos.nuevoEntrenador(),datos.tipo(),BitacoraClienteService.hoy(),BitacoraClienteService.hoy().plusDays(29),EstadoMembresia.VIGENTE);}
 @Test void clienteCuentaSoloConfirmadosYEstructurados(){
  var publicada=rutina(datos.cliente(),datos.entrenador(),true);var confirmado=sesion(datos.cliente(),publicada,true,BitacoraClienteService.hoy());
  sesion(datos.cliente(),publicada,false,BitacoraClienteService.hoy());rutina(datos.cliente(),datos.entrenador(),false);
  var panel=paneles.consultar(datos.cliente().getCorreo());
  assertEquals(1,valor(panel,"entrenamientos-confirmados"));assertEquals(1,valor(panel,"ejercicios"));assertEquals(1,valor(panel,"series"));assertEquals(12,valor(panel,"repeticiones"));
  assertEquals(publicada.getId(),panel.rutina().id());assertEquals(confirmado.getId(),panel.ultimoEntrenamiento().id());assertEquals(datos.vigente().getId(),panel.membresia().id());assertFalse(panel.progresoDisponible());
 }
 @Test void entrenadorNoSumaOtrosClientesNiDuplicaAsignaciones(){
  var publicada=rutina(datos.cliente(),datos.entrenador(),true);rutina(datos.cliente(),datos.entrenador(),false);
  sesion(datos.cliente(),publicada,true,BitacoraClienteService.hoy());sesion(datos.cliente(),publicada,false,BitacoraClienteService.hoy());
  RecepcionDatosPrueba.crearMembresia(membresias,datos.cliente(),datos.entrenador(),datos.tipo(),BitacoraClienteService.hoy(),BitacoraClienteService.hoy().plusDays(29),EstadoMembresia.VIGENTE);
  asignarOtro();var ajena=rutina(datos.otroCliente(),datos.nuevoEntrenador(),true);sesion(datos.otroCliente(),ajena,true,BitacoraClienteService.hoy());
  var panel=paneles.consultar(datos.entrenador().getCorreo());
  assertEquals(1,valor(panel,"clientes-asignados"));assertEquals(1,valor(panel,"rutinas-borrador"));assertEquals(1,valor(panel,"rutinas-publicadas"));assertEquals(1,valor(panel,"entrenamientos-confirmados"));
  assertTrue(panel.solicitudesRecientes().isEmpty());assertNull(panel.membresia());assertFalse(panel.toString().contains(datos.cliente().getCorreo()));assertFalse(panel.toString().contains(datos.cliente().getDocumento()));
 }
 @Test void reasignacionRevocaContadoresDelEntrenadorAnterior(){
  var r=rutina(datos.cliente(),datos.entrenador(),true);sesion(datos.cliente(),r,true,BitacoraClienteService.hoy());
  servicioMembresia.reasignarEntrenador(datos.cliente().getId(),datos.nuevoEntrenador().getId(),datos.recepcion().getCorreo());
  var panel=paneles.consultar(datos.entrenador().getCorreo());
  assertEquals(0,valor(panel,"clientes-asignados"));assertEquals(0,valor(panel,"rutinas-publicadas"));assertEquals(0,valor(panel,"entrenamientos-confirmados"));
 }
 @Test void clienteNuevoTieneVaciosReales(){
  var panel=paneles.consultar(datos.otroCliente().getCorreo());
  assertNull(panel.rutina());assertNull(panel.ultimoEntrenamiento());assertNull(panel.membresia());assertFalse(panel.progresoDisponible());
  assertTrue(panel.indicadores().stream().allMatch(i->i.valor()==0));
 }
 @Test void progresoRequiereMismoEjercicioEnFechasDiferentes(){
  var r=rutina(datos.cliente(),datos.entrenador(),true);sesion(datos.cliente(),r,true,BitacoraClienteService.hoy().minusDays(1));sesion(datos.cliente(),r,true,BitacoraClienteService.hoy());
  assertTrue(paneles.consultar(datos.cliente().getCorreo()).progresoDisponible());
 }
 @Test void parametrosNoSuplantanClienteDelPanel()throws Exception{
  var resultado=mvc.perform(get("/").param("clienteId",datos.otroCliente().getId().toString()).param("rol","ADMINISTRADOR").with(user(datos.cliente().getCorreo()).roles("CLIENTE"))).andExpect(status().isOk()).andReturn();
  var panel=(PanelInicioDTO)resultado.getModelAndView().getModel().get("panel");assertEquals(datos.cliente().getNombre(),panel.nombre());assertEquals(Rol.CLIENTE,panel.rol());
  assertFalse(panel.indicadores().stream().anyMatch(i->i.clave().equals("usuarios-total")));
 }
 @Test void administradorMuestraConteosRealesGlobales(){
  var panel=paneles.consultar(datos.admin().getCorreo());
  assertEquals(jdbc.queryForObject("select count(*) from usuarios",Long.class).longValue(),valor(panel,"usuarios-total"));
  assertEquals(jdbc.queryForObject("select count(*) from usuarios where activo=true",Long.class).longValue(),valor(panel,"usuarios-activos"));
  assertEquals(jdbc.queryForObject("select count(*) from usuarios where rol='CLIENTE'",Long.class).longValue(),valor(panel,"clientes"));
 }
 @Test void recepcionVeRegistradasPorSuCuenta(){
  var propia=bajas.registrarSolicitud(datos.cliente().getId(),datos.vigente().getId(),"Prueba de panel",datos.recepcion().getCorreo());
  var panel=paneles.consultar(datos.recepcion().getCorreo());
  assertEquals(1,valor(panel,"bajas-registradas"));assertTrue(panel.solicitudesRecientes().stream().allMatch(s->s.id().equals(propia.getId())));
  assertFalse(panel.indicadores().stream().anyMatch(i->i.clave().equals("usuarios-total")));
 }
 @Test void consultarNoModificaDocumentosNiMembresiasNiRutinas(){
  var r=rutina(datos.cliente(),datos.entrenador(),true);sesion(datos.cliente(),r,true,BitacoraClienteService.hoy());
  String usuario=jdbc.queryForObject("select row_to_json(u)::text from usuarios u where id=?",String.class,datos.cliente().getId());
  String membresia=jdbc.queryForObject("select row_to_json(m)::text from membresias m where id=?",String.class,datos.anterior().getId());
  String rutina=jdbc.queryForObject("select row_to_json(r)::text from gym_rutinas r where id=?",String.class,r.getId());
  paneles.consultar(datos.cliente().getCorreo());paneles.consultar(datos.entrenador().getCorreo());
  assertEquals(usuario,jdbc.queryForObject("select row_to_json(u)::text from usuarios u where id=?",String.class,datos.cliente().getId()));
  assertEquals(membresia,jdbc.queryForObject("select row_to_json(m)::text from membresias m where id=?",String.class,datos.anterior().getId()));
  assertEquals(rutina,jdbc.queryForObject("select row_to_json(r)::text from gym_rutinas r where id=?",String.class,r.getId()));
 }
 @Test void cuentaInactivaOInexistenteNoAccede(){
  datos.entrenador().setActivo(false);usuarios.saveAndFlush(datos.entrenador());
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->paneles.consultar(datos.entrenador().getCorreo()));
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->paneles.consultar("inexistente@ejemplo.test"));
 }
}
