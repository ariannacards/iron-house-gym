package com.ironhousegym;
import com.ironhousegym.entity.*;import com.ironhousegym.repository.*;import com.ironhousegym.service.*;import com.ironhousegym.soporte.*;
import java.time.*;import java.util.*;
import org.junit.jupiter.api.*;import org.junit.jupiter.params.ParameterizedTest;import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.test.context.ActiveProfiles;import org.springframework.test.web.servlet.MockMvc;import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class AuditoriaEtapa8Test {
 @Autowired MovimientoRepository movimientos;@Autowired AuditoriaConsultaService auditoria;@Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;@Autowired MockMvc mvc;@Autowired JdbcTemplate jdbc;
 @Test void H02_paginaHistoricoCompletoYEstable(){
  String prefijo="PAGINADO-"+UUID.randomUUID();List<Long> ids=new ArrayList<>();
  for(int i=0;i<125;i++)ids.add(movimientos.saveAndFlush(new Movimiento("Actor","PRUEBA",prefijo+"-"+i)).getId());
  var inicial=auditoria.consultar(prefijo,null,null,0,20,null);assertEquals(125,inicial.pagina().getTotalElements());assertEquals(7,inicial.pagina().getTotalPages());
  movimientos.saveAndFlush(new Movimiento("Actor","PRUEBA",prefijo+"-nuevo"));
  List<Long> encontrados=new ArrayList<>();for(int page=0;page<7;page++){
   var resultado=auditoria.consultar(prefijo,null,null,page,20,inicial.hastaId());assertEquals(125,resultado.pagina().getTotalElements());encontrados.addAll(resultado.pagina().getContent().stream().map(Movimiento::getId).toList());
  }
  assertEquals(125,new HashSet<>(encontrados).size());var esperado=new ArrayList<>(ids);esperado.sort(Comparator.reverseOrder());assertEquals(esperado,encontrados);
  assertEquals(126,auditoria.buscar(prefijo,null,null,0,20).getTotalElements());assertTrue(encontrados.contains(ids.getFirst()));
 }
 @Test void H02_filtraActorAccionDetalleSinComodinesInesperados(){
  String id=UUID.randomUUID().toString();var exacto=movimientos.saveAndFlush(new Movimiento("ACTOR-"+id,"ACCION-"+id,"100%_literal! "+id));movimientos.saveAndFlush(new Movimiento("Otro","Otra","100XXliteralQ "+id));
  assertEquals(exacto.getId(),auditoria.buscar("actor-"+id,null,null,0,20).getContent().getFirst().getId());assertEquals(1,auditoria.buscar("ACCION-"+id,null,null,0,20).getTotalElements());assertEquals(1,auditoria.buscar("100%_literal! "+id,null,null,0,20).getTotalElements());
 }
 @Test void H02_fechasInclusivasSinRedondeoAMedianoche(){
  String id="FECHAS-"+UUID.randomUUID();LocalDate fecha=LocalDate.of(2026,10,31);
  var primero=movimientos.saveAndFlush(new Movimiento("Actor","PRUEBA",id));var ultimo=movimientos.saveAndFlush(new Movimiento("Actor","PRUEBA",id));var siguiente=movimientos.saveAndFlush(new Movimiento("Actor","PRUEBA",id));
  jdbc.update("update movimientos set fecha=? where id=?",fecha.atStartOfDay(),primero.getId());jdbc.update("update movimientos set fecha=? where id=?",fecha.atTime(23,59,59,999999000),ultimo.getId());jdbc.update("update movimientos set fecha=? where id=?",fecha.plusDays(1).atStartOfDay(),siguiente.getId());
  assertEquals(2,auditoria.buscar(id,fecha,fecha,0,20).getTotalElements());
 }
 @ParameterizedTest @CsvSource({"-1,20","0,0","0,101"}) void H02_paginacionInvalida(int pagina,int tamano){assertThrows(IllegalArgumentException.class,()->auditoria.buscar("",null,null,pagina,tamano));}
 @Test void H02_periodoInvertido(){assertThrows(IllegalArgumentException.class,()->auditoria.buscar("",LocalDate.of(2026,11,2),LocalDate.of(2026,11,1),0,20));}
 @Test void H02_resultadoVacio(){assertEquals(0,auditoria.buscar(UUID.randomUUID().toString(),null,null,0,20).getTotalElements());}
 @ParameterizedTest @EnumSource(value=Rol.class,names={"RECEPCION","ENTRENADOR","CLIENTE"}) void H02_soloAdministrador(Rol rol)throws Exception{
  var d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);Usuario actor=switch(rol){case RECEPCION->d.recepcion();case ENTRENADOR->d.entrenador();default->d.cliente();};mvc.perform(get("/movimientos").with(user(actor.getCorreo()).roles(rol.name()))).andExpect(status().isForbidden());
 }
}
