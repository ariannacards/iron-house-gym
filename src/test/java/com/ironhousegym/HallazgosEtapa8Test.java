package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.*;
import com.ironhousegym.soporte.*;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class HallazgosEtapa8Test {
 @Autowired MockMvc mvc;@Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;
 @Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;
 @Autowired EvaluacionClienteService evaluaciones;@Autowired CatalogoEjercicioService catalogo;
 @Autowired PlanificacionRutinaService planes;@Autowired SesionEntrenamientoRepository sesiones;
 @Autowired ResultadoSerieRepository series;@Autowired MovimientoRepository movimientos;
 RecepcionDatosPrueba d;Rutina r;EjercicioRutina ejercicio;
 @BeforeEach void preparar(){
  d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);
  var ev=evaluaciones.guardar(d.cliente().getId(),EntrenadorFormularios.evaluacion(),d.entrenador().getCorreo());
  var cat=catalogo.registrar(EntrenadorFormularios.ejercicio(),d.entrenador().getCorreo());
  r=planes.guardar(d.entrenador(),d.cliente().getId(),EntrenadorFormularios.rutina(ev.getId(),cat.getId()));
  planes.publicar(d.entrenador(),r.getId());ejercicio=planes.ejerciciosActuales(r).getFirst();
 }
 MockHttpServletRequestBuilder peticion(){return post("/mis-rutinas/"+r.getId()+"/registrar")
  .with(user(d.cliente().getCorreo()).roles("CLIENTE")).with(csrf())
  .param("fecha",BitacoraClienteService.hoy().toString()).param("sesionPlanId",ejercicio.getSesionPlan().getId().toString())
  .param("tokenRegistro",UUID.randomUUID().toString()).param("finalizar","true");}
 @org.junit.jupiter.params.ParameterizedTest @org.junit.jupiter.params.provider.ValueSource(ints={255,256,257,600})
 void H01_seriesCompletas(int cantidad)throws Exception{
  var request=peticion();for(int i=0;i<cantidad;i++)request.param("series["+i+"].ejercicioId",ejercicio.getId().toString()).param("series["+i+"].numero",String.valueOf(i+1)).param("series["+i+"].repeticiones","1");
  mvc.perform(request).andExpect(status().is3xxRedirection());
  var sesion=sesiones.findByCliente_IdOrderByFechaDescIdDesc(d.cliente().getId()).getFirst();
  assertEquals(cantidad,series.findBySesion_IdAndRevisionOrderByEjercicio_IdAscNumeroAsc(sesion.getId(),sesion.getRevision()).size());
 }
 @Test void H01_indiceDispersoControlado()throws Exception{
  mvc.perform(peticion().param("series[256].ejercicioId",ejercicio.getId().toString()).param("series[256].numero","257").param("series[256].repeticiones","1")).andExpect(status().isBadRequest());
  assertTrue(sesiones.findByCliente_IdOrderByFechaDescIdDesc(d.cliente().getId()).isEmpty());
 }
 @Test void H02_buscarRegistroAnteriorAlCien()throws Exception{
  String unico="AUDITORIA-ANTIGUA-"+UUID.randomUUID();var antiguo=movimientos.saveAndFlush(new Movimiento("Revisión","USUARIO_CREADO",unico));
  for(int i=0;i<120;i++)movimientos.save(new Movimiento("Revisión","USUARIO_CREADO","Posterior "+i));movimientos.flush();
  mvc.perform(get("/movimientos").param("buscar",unico).with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")))
   .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString(unico)))
   .andExpect(content().string(org.hamcrest.Matchers.containsString("/movimientos/"+antiguo.getId())));
 }
}
