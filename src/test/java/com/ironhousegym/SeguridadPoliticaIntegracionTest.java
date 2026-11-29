package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.config.PasswordCompatibleEncoder;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class SeguridadPoliticaIntegracionTest {
 @Test void nuevaClaveDeDiezCaracteresCambiaYAutentica()throws Exception{var s=login("vieja","/");mvc.perform(post("/cambiar-password").session(s).with(csrf()).param("passwordActual","vieja").param("passwordNueva","Nubeazul!7").param("confirmarPassword","Nubeazul!7")).andExpect(redirectedUrl("/"));login("Nubeazul!7","/");}
 @Test void formularioSimpleYUnSoloErrorDeLongitud()throws Exception{var s=login("vieja","/");String pagina=mvc.perform(get("/cambiar-password").session(s)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);assertFalse(pagina.contains("bytes"));assertFalse(pagina.contains("BCrypt"));assertFalse(pagina.contains("validaciones.js"));assertFalse(pagina.contains("ui-final.js"));assertEquals(1,pagina.split("id=\"passwordNueva-error\"",-1).length-1);String error=mvc.perform(post("/cambiar-password").session(s).with(csrf()).param("passwordActual","vieja").param("passwordNueva","Nubeazul!").param("confirmarPassword","Nubeazul!")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);assertEquals(1,error.split(java.util.regex.Pattern.quote("La contraseña debe tener al menos 10 caracteres"),-1).length-1);}
 @Autowired MockMvc mvc;@Autowired UsuarioRepository usuarios;
 Usuario usuario;String anterior;
 @BeforeEach void preparar(){usuario=new Usuario();usuario.setNombre("Cliente escenario política");usuario.setCodigo("POL-"+UUID.randomUUID().toString().substring(0,12));usuario.setCorreo(UUID.randomUUID()+"@fixture.ironhouse.test");usuario.setActivo(true);usuario.setDebeCambiarPassword(false);usuario.setRol(Rol.CLIENTE);anterior=new BCryptPasswordEncoder().encode("vieja");usuario.setPassword(anterior);usuario=usuarios.saveAndFlush(usuario);}
 MockHttpSession login(String clave,String destino)throws Exception{return (MockHttpSession)mvc.perform(post("/login").with(csrf()).param("username",usuario.getCorreo()).param("password",clave)).andExpect(redirectedUrl(destino)).andReturn().getRequest().getSession(false);}
 @Test void loginHeredadoCortoConservaHashYCuenta()throws Exception{login("vieja","/");assertEquals(anterior,usuarios.findById(usuario.getId()).orElseThrow().getPassword());}
 @Test void nuevaDebilPorHttpNoCambiaHashNiOmiteCambioObligatorio()throws Exception{usuario.setDebeCambiarPassword(true);usuarios.saveAndFlush(usuario);var s=login("vieja","/cambiar-password");mvc.perform(post("/cambiar-password").session(s).with(csrf()).param("passwordActual","vieja").param("passwordNueva","111111111111111").param("confirmarPassword","111111111111111")).andExpect(status().isOk()).andExpect(view().name("cambiar-password"));assertEquals(anterior,usuario.getPassword());assertTrue(usuario.isDebeCambiarPassword());mvc.perform(get("/mi-historial").session(s)).andExpect(redirectedUrl("/cambiar-password"));}
 @Test void cambioUnicodeYLoginCanonicalRealConProvider()throws Exception{var s=login("vieja","/");mvc.perform(post("/cambiar-password").session(s).with(csrf()).param("passwordActual","vieja").param("passwordNueva","Nubesdeotoño!").param("confirmarPassword","Nubesdeoton\u0303o!")).andExpect(redirectedUrl("/"));assertTrue(usuario.getPassword().startsWith(PasswordCompatibleEncoder.PREFIJO));assertNotEquals(anterior,usuario.getPassword());login("Nubesdeoton\u0303o!","/");}
 @Test void indicadorServidorExigeSesionYCsrfInclusoEnCambioObligatorio()throws Exception{usuario.setDebeCambiarPassword(true);usuarios.saveAndFlush(usuario);var s=login("vieja","/cambiar-password");mvc.perform(post("/seguridad/validar-password").session(s).param("password","Nubesdeotoño!")).andExpect(status().isForbidden());mvc.perform(post("/seguridad/validar-password").session(s).with(csrf()).param("password","Nubesdeotoño!")).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.valida").value(true));mvc.perform(post("/seguridad/validar-password").session(s).with(csrf()).param("password","password123456789")).andExpect(status().isOk()).andExpect(jsonPath("$.valida").value(false));}
 @Test void limiteBytesNoPuedeOmitirsePorHttp()throws Exception{var s=login("vieja","/");String larga="🌷🌻🌼🌺🌹🍀🌴🌵🌲🌳🌱🌿🍁🍂🍃🍄🌾🌸🌰";mvc.perform(post("/cambiar-password").session(s).with(csrf()).param("passwordActual","vieja").param("passwordNueva",larga).param("confirmarPassword",larga)).andExpect(status().isOk()).andExpect(view().name("cambiar-password"));assertEquals(anterior,usuario.getPassword());}
 @Test void indicadorNoEsPublicoNiDevuelveLaClave()throws Exception{mvc.perform(post("/seguridad/validar-password").with(csrf()).param("password","Nubesdeotoño!")).andExpect(status().is3xxRedirection());}
}
