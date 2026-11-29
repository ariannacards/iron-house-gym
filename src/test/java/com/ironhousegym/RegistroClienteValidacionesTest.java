package com.ironhousegym;

import com.ironhousegym.dto.RegistroClienteWizardDTO;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.*;
import com.ironhousegym.soporte.RecepcionDatosPrueba;
import java.time.*;
import java.util.UUID;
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
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class RegistroClienteValidacionesTest {
 @Autowired MockMvc mvc;
 @Autowired UsuarioRepository usuarios;
 @Autowired MembresiaRepository membresias;
 @Autowired TipoMembresiaCatalogoRepository tipos;
 @Autowired PasswordEncoder encoder;
 @Autowired RegistroClienteCompletoService registro;
 @Autowired MembresiaService servicio;
 @Autowired JdbcTemplate jdbc;
 RecepcionDatosPrueba d;
 LocalDate hoy(){return LocalDate.now(ZoneId.of("America/Lima"));}
 String dni(){String n;do{n=String.format("%08d",java.util.concurrent.ThreadLocalRandom.current().nextInt(100000000));}while(usuarios.existsByDocumento(n));return n;}
 @BeforeEach void preparar(){d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);}
 RegistroClienteWizardDTO datos(String documento,LocalDate fecha){var f=new RegistroClienteWizardDTO();f.setNombre("Cliente Prueba DNI");f.setDocumento(documento);f.setCorreo("dni-"+UUID.randomUUID()+"@ejemplo.test");f.setTipoCatalogoId(d.tipo().getId());f.setEntrenadorId(d.entrenador().getId());f.setFechaInicio(fecha);f.setFechaNacimiento(LocalDate.of(2000,1,15));f.setCelular("987654321");return f;}
 org.springframework.test.web.servlet.ResultActions enviar(RegistroClienteWizardDTO f)throws Exception{return mvc.perform(post("/clientes/nuevo").with(user(d.recepcion().getCorreo()).roles("RECEPCION")).with(csrf()).param("nombre",f.getNombre()).param("documento",f.getDocumento()).param("correo",f.getCorreo()).param("tipoCatalogoId",f.getTipoCatalogoId().toString()).param("entrenadorId",f.getEntrenadorId().toString()).param("fechaInicio",f.getFechaInicio().toString()).param("fechaNacimiento",f.getFechaNacimiento().toString()).param("celular",f.getCelular()));}

 @ParameterizedTest @ValueSource(strings={"1234567","123456789","1234ABCD","1234-678","1234 678"," 12345678","12345678 ","１２３４５６７８",""})
 void httpNoPermiteOmitirReglaDni(String documento)throws Exception{
  var f=datos(documento,hoy());long antes=usuarios.count();
  enviar(f).andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("registroCliente","documento"));
  assertEquals(antes,usuarios.count());assertTrue(usuarios.findByCorreo(f.getCorreo()).isEmpty());
 }
 @ParameterizedTest @ValueSource(strings={"1234567","123456789","12A45678","1234#678"," 12345678"})
 void servicioRechazaDniSinValidacionMvc(String documento){var f=datos(documento,hoy());assertThrows(IllegalArgumentException.class,()->registro.registrar(f,d.recepcion().getCorreo()));assertTrue(usuarios.findByCorreo(f.getCorreo()).isEmpty());}
 @ParameterizedTest @ValueSource(ints={0,1})
 void httpAceptaDniHoyYMananaCalculaUltimoDiaIncluido(int dias)throws Exception{
  var f=datos(dni(),hoy().plusDays(dias));
  enviar(f).andExpect(redirectedUrl("/clientes/confirmacion"));
  var c=usuarios.findByCorreo(f.getCorreo()).orElseThrow();
  var m=membresias.findAllByOrderByIdDesc().stream().filter(x->x.getCliente().getId().equals(c.getId())).findFirst().orElseThrow();
  assertEquals(f.getDocumento(),c.getDocumento());assertEquals(f.getFechaInicio(),m.getFechaInicio());assertEquals(f.getFechaInicio().plusDays(d.tipo().getDuracionDias()-1L),m.getFechaVencimiento());
 }
 @Test void httpRechazaAyerSinCrearCuentaParcial()throws Exception{var f=datos(dni(),hoy().minusDays(1));enviar(f).andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("registroCliente","fechaInicio"));assertTrue(usuarios.findByCorreo(f.getCorreo()).isEmpty());}
 @Test void servicioRechazaAyer(){var error=assertThrows(IllegalArgumentException.class,()->servicio.registrarDesdeCatalogo(d.cliente().getId(),d.entrenador().getId(),d.tipo().getId(),hoy().minusDays(1)));assertEquals("La fecha de inicio no puede ser anterior a hoy.",error.getMessage());}
 @Test void httpDniDuplicadoEspecifico()throws Exception{var documento=dni();var f=datos(documento,hoy());registro.registrar(f,d.recepcion().getCorreo());var segundo=datos(documento,hoy());enviar(segundo).andExpect(status().isOk()).andExpect(model().attribute("error","Ya existe un cliente con ese DNI."));assertTrue(usuarios.findByCorreo(segundo.getCorreo()).isEmpty());}
 @Test void altaConservaDocumentosYFechasHistoricas()throws Exception{
  String antes=jdbc.queryForObject("select row_to_json(u)::text from usuarios u where id=?",String.class,d.cliente().getId());
  String historial=jdbc.queryForObject("select row_to_json(m)::text from membresias m where id=?",String.class,d.anterior().getId());
  enviar(datos(dni(),hoy())).andExpect(status().is3xxRedirection());
  assertEquals(antes,jdbc.queryForObject("select row_to_json(u)::text from usuarios u where id=?",String.class,d.cliente().getId()));
  assertEquals(historial,jdbc.queryForObject("select row_to_json(m)::text from membresias m where id=?",String.class,d.anterior().getId()));
 }
}
