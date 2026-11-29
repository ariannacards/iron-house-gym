package com.ironhousegym;

import com.ironhousegym.repository.*;
import com.ironhousegym.service.*;
import com.ironhousegym.soporte.RecepcionDatosPrueba;
import com.ironhousegym.dto.*;
import com.ironhousegym.domain.FechaInicioMembresia;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class ClienteDatosPersonalesTest {
 @Autowired MockMvc mvc;
 @Autowired UsuarioRepository usuarios;
 @Autowired MembresiaRepository membresias;
 @Autowired TipoMembresiaCatalogoRepository tipos;
 @Autowired PasswordEncoder encoder;
 @Autowired RegistroClienteCompletoService registro;
 @Autowired ClienteAdministrativoService clientes;
 @Autowired JdbcTemplate jdbc;
 RecepcionDatosPrueba d;
 @BeforeEach void preparar(){d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);}
 RegistroClienteWizardDTO datos(){
  var f=new RegistroClienteWizardDTO();f.setNombre("Cliente Datos Nuevos");
  String dni;do{dni=String.format("%08d",java.util.concurrent.ThreadLocalRandom.current().nextInt(100000000));}while(usuarios.existsByDocumento(dni));
  f.setDocumento(dni);f.setCorreo("nuevo-"+UUID.randomUUID()+"@example.test");f.setTipoCatalogoId(d.tipo().getId());f.setEntrenadorId(d.entrenador().getId());f.setFechaInicio(FechaInicioMembresia.hoy());f.setFechaNacimiento(LocalDate.of(2000,1,15));f.setCelular("987654321");return f;
 }
 org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder alta(RegistroClienteWizardDTO f){
  return post("/clientes/nuevo").with(user(d.recepcion().getCorreo()).roles("RECEPCION")).with(csrf())
   .param("nombre",f.getNombre()).param("documento",f.getDocumento()).param("correo",f.getCorreo())
   .param("tipoCatalogoId",f.getTipoCatalogoId().toString()).param("entrenadorId",f.getEntrenadorId().toString())
   .param("fechaInicio",f.getFechaInicio().toString());
 }
 @Test void altaPersisteFechaYCelularSinEdadNiDireccion() throws Exception {
  var f=datos();mvc.perform(alta(f).param("fechaNacimiento","2000-01-15").param("celular",f.getCelular()).param("edad","999"))
   .andExpect(redirectedUrl("/clientes/confirmacion"));
  var c=usuarios.findByCorreo(f.getCorreo()).orElseThrow();
  assertEquals(f.getFechaNacimiento(),c.getFechaNacimiento());assertEquals(f.getCelular(),c.getCelular());
  assertEquals("987654321",jdbc.queryForObject("select celular from usuarios where id=?",String.class,c.getId()));
  assertEquals(0,jdbc.queryForObject("select count(*) from information_schema.columns where table_name='usuarios' and column_name in ('edad','direccion')",Integer.class));
 }
 @ParameterizedTest @ValueSource(strings={"98765432","9876543210","887654321","98765A321","98765#321"," 987654321","987654321 ",""})
 void celularManipuladoNoCreaCuenta(String celular) throws Exception {
  var f=datos();long antes=usuarios.count();
  mvc.perform(alta(f).param("fechaNacimiento","2000-01-15").param("celular",celular))
   .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("registroCliente","celular"));
  assertEquals(antes,usuarios.count());
 }
 @ParameterizedTest @ValueSource(strings={"2026-02-30","2001-02-29","no-es-fecha",""})
 void fechaManipuladaNoCreaCuenta(String fecha) throws Exception {
  var f=datos();mvc.perform(alta(f).param("fechaNacimiento",fecha).param("celular",f.getCelular()))
   .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("registroCliente","fechaNacimiento"));
  assertTrue(usuarios.findByCorreo(f.getCorreo()).isEmpty());
 }
 @Test void fechaFuturaRechazadaEnMvcYServicio() throws Exception {
  var f=datos();f.setFechaNacimiento(FechaInicioMembresia.hoy().plusDays(1));
  mvc.perform(alta(f).param("fechaNacimiento",f.getFechaNacimiento().toString()).param("celular",f.getCelular()))
   .andExpect(model().attributeHasFieldErrors("registroCliente","fechaNacimiento"));
  assertThrows(IllegalArgumentException.class,()->registro.registrar(f,d.recepcion().getCorreo()));
  assertTrue(usuarios.findByCorreo(f.getCorreo()).isEmpty());
 }
 @Test void camposOmitidosNoPermitenCrearCuenta() throws Exception {
  var f=datos();mvc.perform(alta(f)).andExpect(status().isOk())
   .andExpect(model().attributeHasFieldErrors("registroCliente","fechaNacimiento","celular"));
  assertTrue(usuarios.findByCorreo(f.getCorreo()).isEmpty());
 }
 @Test void completarHistoricoConservaIdPasswordMembresiasYPermisos() throws Exception {
  Long id=d.cliente().getId();String hash=d.cliente().getPassword();
  assertNull(d.cliente().getFechaNacimiento());assertNull(d.cliente().getCelular());
  mvc.perform(post("/clientes/"+id+"/editar").with(user(d.recepcion().getCorreo()).roles("RECEPCION")).with(csrf())
   .param("nombre",d.cliente().getNombre()).param("documento",d.cliente().getDocumento()).param("correo",d.cliente().getCorreo())
   .param("fechaNacimiento","1999-02-28").param("celular","912345678"))
   .andExpect(redirectedUrl("/clientes/"+id));
  var c=usuarios.findById(id).orElseThrow();assertEquals(LocalDate.of(1999,2,28),c.getFechaNacimiento());assertEquals("912345678",c.getCelular());
  assertEquals(hash,c.getPassword());assertEquals(d.cliente().getRol(),c.getRol());
  assertEquals(id,membresias.findById(d.vigente().getId()).orElseThrow().getCliente().getId());
  String auditoria=jdbc.queryForObject("select detalle from movimientos where accion='CLIENTE_ACTUALIZADO' and detalle like ? order by id desc limit 1",String.class,"Cliente "+c.getCodigo()+";%");
  assertTrue(auditoria.contains("celular"));assertTrue(auditoria.contains("fecha de nacimiento"));assertFalse(auditoria.contains("912345678"));assertFalse(auditoria.contains("1999-02-28"));
  mvc.perform(get("/clientes/"+id).with(user(d.recepcion().getCorreo()).roles("RECEPCION"))).andExpect(status().isOk());
  mvc.perform(get("/clientes/"+id).with(user(d.entrenador().getCorreo()).roles("ENTRENADOR"))).andExpect(status().isForbidden());
  for(String ruta:java.util.List.of("/mis-clientes","/planificacion/"+id)) {
   String html=mvc.perform(get(ruta).with(user(d.entrenador().getCorreo()).roles("ENTRENADOR"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
   assertFalse(html.contains("912345678"));assertFalse(html.contains("1999-02-28"));assertFalse(html.contains("28/02/1999"));
  }
 }
 @Test void edicionSinNuevosValoresNoBorraLosInformados() {
  var c=d.cliente();c.setFechaNacimiento(LocalDate.of(1990,1,1));c.setCelular("912345678");usuarios.saveAndFlush(c);
  var f=new ClienteEdicionDTO();f.setNombre(c.getNombre());f.setDocumento(c.getDocumento());f.setCorreo(c.getCorreo());
  clientes.editar(c.getId(),f,d.recepcion().getCorreo());
  assertEquals(LocalDate.of(1990,1,1),usuarios.findById(c.getId()).orElseThrow().getFechaNacimiento());
  assertEquals("912345678",usuarios.findById(c.getId()).orElseThrow().getCelular());
 }
 @Test void sqlNoPermiteCelularInvalido() {
  assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->jdbc.update("update usuarios set celular='887654321' where id=?",d.cliente().getId()));
 }
 @Test void otrosRolesYManipulacionDeCamposConservanRestricciones() throws Exception {
  String ruta="/clientes/"+d.cliente().getId()+"/editar";
  mvc.perform(get(ruta).with(user(d.admin().getCorreo()).roles("ADMINISTRADOR"))).andExpect(status().isForbidden());
  mvc.perform(post(ruta).with(user(d.recepcion().getCorreo()).roles("RECEPCION")).with(csrf()).param("rol","ADMINISTRADOR"))
   .andExpect(status().isBadRequest());
  mvc.perform(alta(datos()).with(csrf().useInvalidToken())).andExpect(status().isForbidden());
 }
}
