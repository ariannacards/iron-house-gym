package com.ironhousegym;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.EntrenamientoService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database")
@SpringBootTest(properties={"spring.datasource.url=jdbc:postgresql://127.0.0.1:5432/irongym_test"})
@AutoConfigureMockMvc
@Transactional
class EntrenamientoFlowTest {
 @Autowired MockMvc mvc;
 @Autowired UsuarioRepository usuarios;
 @Autowired MembresiaRepository membresias;
 @Autowired TipoMembresiaCatalogoRepository tipos;
 @Autowired RutinaRepository rutinas;
 @Autowired SesionEntrenamientoRepository sesiones;
 @Autowired PasswordEncoder encoder;
 Usuario entrenador,otroEntrenador,cliente,otroCliente;
 @BeforeEach void preparar(){
  entrenador=usuario(Rol.ENTRENADOR);otroEntrenador=usuario(Rol.ENTRENADOR);cliente=usuario(Rol.CLIENTE);otroCliente=usuario(Rol.CLIENTE);
  var tipo=new TipoMembresiaCatalogo();tipo.setNombre("Plan test "+UUID.randomUUID());tipo.setDuracionDias(30);tipo.setPrecio(new BigDecimal("100"));tipo.setActivo(true);tipos.saveAndFlush(tipo);
  var m=new Membresia();m.setCodigo("T-"+UUID.randomUUID().toString().substring(0,12));m.setCliente(cliente);m.setEntrenador(entrenador);m.setTipoCatalogo(tipo);m.setTipo(TipoMembresia.MENSUAL);m.setFechaInicio(LocalDate.now());m.setFechaRegistro(LocalDate.now());m.setFechaVencimiento(LocalDate.now().plusDays(30));membresias.saveAndFlush(m);
 }
 Usuario usuario(Rol rol){
  var u=new Usuario();String id=UUID.randomUUID().toString().substring(0,12);u.setCodigo("T-"+id);u.setNombre("Prueba "+rol);u.setCorreo(id+"@ejemplo.test");u.setDocumento(id);u.setPassword(encoder.encode("Prueba123456!"));u.setRol(rol);u.setActivo(true);u.setDebeCambiarPassword(false);return usuarios.saveAndFlush(u);
 }
 org.springframework.test.web.servlet.request.RequestPostProcessor como(Usuario u){return user(u.getCorreo()).roles(u.getRol().name());}
 Rutina crear(boolean publicar)throws Exception{
  mvc.perform(post("/planificacion/"+cliente.getId()+"/rutinas").with(como(entrenador)).with(csrf())
   .param("titulo","Fuerza de prueba").param("objetivo","Mejorar fuerza").param("evaluacion","Principiante")
   .param("programa","Tres días por semana").param("ejercicios","Sentadilla|3|12|60\nRemo|3|10|90").param("publicar",String.valueOf(publicar)))
   .andExpect(status().is3xxRedirection());
  return rutinas.findByEntrenador_IdOrderByIdDesc(entrenador.getId()).getFirst();
 }
 @Test void flujoCompletoDeLosRolesConPostgreSQL()throws Exception{
  mvc.perform(get("/mis-clientes").with(como(entrenador))).andExpect(status().isOk());
  mvc.perform(get("/planificacion/"+cliente.getId()).with(como(entrenador))).andExpect(status().isOk());
  var r=crear(false);
  String exportar=System.getProperty("gym.renderDir");
  if(exportar!=null){
   var directorio=java.nio.file.Path.of(exportar);java.nio.file.Files.createDirectories(directorio);
   var html=mvc.perform(get("/planificacion/"+cliente.getId()).param("rutinaId",r.getId().toString()).with(como(entrenador))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
   java.nio.file.Files.writeString(directorio.resolve("planificacion.html"),html);
  }

  mvc.perform(get("/mis-rutinas").with(como(cliente))).andExpect(status().isOk()).andExpect(model().attribute("rutinas",org.hamcrest.Matchers.hasSize(0)));
  mvc.perform(get("/planificacion/"+cliente.getId()).param("rutinaId",r.getId().toString()).with(como(entrenador))).andExpect(status().isOk());
  mvc.perform(post("/rutinas/"+r.getId()+"/publicar").with(como(entrenador)).with(csrf())).andExpect(status().is3xxRedirection());
  mvc.perform(get("/rutinas").with(como(entrenador))).andExpect(status().isOk());
  mvc.perform(get("/mis-rutinas").with(como(cliente))).andExpect(status().isOk()).andExpect(model().attribute("rutinas",org.hamcrest.Matchers.hasSize(1)));
  mvc.perform(get("/mis-rutinas/"+r.getId()).with(como(cliente))).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Sentadilla")));
  mvc.perform(get("/mis-rutinas/"+r.getId()+"/registrar").with(como(cliente))).andExpect(status().isOk());
  mvc.perform(post("/mis-rutinas/"+r.getId()+"/registrar").with(como(cliente)).with(csrf()).param("fecha",LocalDate.now().toString()).param("resultados","Sentadilla: 3 x 12, 20 kg").param("finalizar","false")).andExpect(status().is3xxRedirection());
  var s=sesiones.findByCliente_IdOrderByFechaDescIdDesc(cliente.getId()).getFirst();
  assertEquals("BORRADOR",s.getEstado());
  mvc.perform(get("/mi-historial/"+s.getId()+"/editar").with(como(cliente))).andExpect(status().isOk());
  mvc.perform(post("/mis-rutinas/"+r.getId()+"/registrar").with(como(cliente)).with(csrf()).param("id",s.getId().toString()).param("fecha",LocalDate.now().toString()).param("resultados","Sentadilla: 3 x 12, 20 kg").param("observaciones","Sin molestias").param("finalizar","true")).andExpect(status().is3xxRedirection());
  assertEquals(1,sesiones.findByCliente_IdOrderByFechaDescIdDesc(cliente.getId()).size());assertEquals("COMPLETADO",s.getEstado());
  mvc.perform(get("/mi-historial").with(como(cliente))).andExpect(status().isOk());
  mvc.perform(get("/mi-historial/"+s.getId()).with(como(cliente))).andExpect(status().isOk());
  mvc.perform(get("/mi-membresia").with(como(cliente))).andExpect(status().isOk());
  mvc.perform(get("/seguimiento").with(como(entrenador))).andExpect(status().isOk());
  mvc.perform(get("/seguimiento/"+s.getId()).with(como(entrenador))).andExpect(status().isOk());
  mvc.perform(post("/seguimiento/"+s.getId()+"/comentario").with(como(entrenador)).with(csrf()).param("comentario","Buen progreso")).andExpect(status().is3xxRedirection());
  mvc.perform(get("/mi-historial/"+s.getId()).with(como(cliente))).andExpect(content().string(org.hamcrest.Matchers.containsString("Buen progreso")));
 }
 @Test void impideAccesoAOtrosClientesYEntrenadores()throws Exception{
  var r=crear(true);
  mvc.perform(get("/mis-rutinas/"+r.getId()).with(como(otroCliente))).andExpect(status().isForbidden());
  mvc.perform(get("/planificacion/"+cliente.getId()).with(como(otroEntrenador))).andExpect(status().isForbidden());
  mvc.perform(post("/rutinas/"+r.getId()+"/publicar").with(como(otroEntrenador)).with(csrf())).andExpect(status().isForbidden());
  mvc.perform(get("/mis-clientes").with(como(cliente))).andExpect(status().isForbidden());
  mvc.perform(post("/mis-rutinas/"+r.getId()+"/registrar").with(como(otroCliente)).with(csrf()).param("fecha",LocalDate.now().toString()).param("resultados","Prueba").param("finalizar","true")).andExpect(status().isForbidden());
 }
 @Test void validaPublicacionFechaYCsrf()throws Exception{
  mvc.perform(post("/planificacion/"+cliente.getId()+"/rutinas").with(como(entrenador)).with(csrf()).param("titulo","Vacía").param("objetivo","Fuerza").param("publicar","true")).andExpect(status().isOk()).andExpect(model().attributeExists("error"));
  assertTrue(rutinas.findByEntrenador_IdOrderByIdDesc(entrenador.getId()).isEmpty());
  var r=crear(true);
  mvc.perform(post("/mis-rutinas/"+r.getId()+"/registrar").with(como(cliente)).with(csrf()).param("fecha",LocalDate.now().plusDays(1).toString()).param("resultados","Prueba").param("finalizar","true")).andExpect(status().isOk()).andExpect(model().attributeExists("error"));
  mvc.perform(post("/mis-rutinas/"+r.getId()+"/registrar").with(como(cliente)).param("fecha",LocalDate.now().toString()).param("resultados","Prueba").param("finalizar","true")).andExpect(status().isForbidden());
  assertTrue(sesiones.findByCliente_IdOrderByFechaDescIdDesc(cliente.getId()).isEmpty());
 }
}

