package com.ironhousegym;

import com.ironhousegym.config.*;
import com.ironhousegym.controller.AsistenteRutinaController;
import com.ironhousegym.dto.*;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.service.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(AsistenteRutinaController.class)
@Import({SecurityConfig.class,CambioPasswordFilter.class,AsistenteRutinaService.class})
class AsistenteRutinaWebTest {
 @Autowired MockMvc mvc;
 @MockitoBean UsuarioRepository usuarios;
 @MockitoBean UsuarioDetailsService details;
 @MockitoBean EntrenamientoService entrenamiento;
 @MockitoBean EvaluacionClienteService evaluaciones;
 @MockitoBean CatalogoEjercicioService catalogo;
 MockHttpSession session;Usuario entrenador,cliente;String base;
 @BeforeEach void preparar() throws Exception {
  session=new MockHttpSession();entrenador=new Usuario();entrenador.setId(1L);entrenador.setCorreo("coach@ejemplo.test");entrenador.setRol(Rol.ENTRENADOR);entrenador.setActivo(true);entrenador.setDebeCambiarPassword(false);
  cliente=new Usuario();cliente.setId(2L);cliente.setNombre("Cliente asignado");cliente.setRol(Rol.CLIENTE);cliente.setCorreo("client@ejemplo.test");cliente.setActivo(true);cliente.setDebeCambiarPassword(false);when(usuarios.findByCorreo(cliente.getCorreo())).thenReturn(Optional.of(cliente));
  when(usuarios.findByCorreo(entrenador.getCorreo())).thenReturn(Optional.of(entrenador));when(entrenamiento.actor(entrenador.getCorreo(),Rol.ENTRENADOR)).thenReturn(entrenador);when(entrenamiento.clienteAsignado(entrenador,2L)).thenReturn(cliente);
  var ev=mock(EvaluacionCliente.class);when(ev.getId()).thenReturn(4L);when(ev.getObjetivos()).thenReturn("Objetivo de evaluación");when(ev.getFechaCreacion()).thenReturn(java.time.LocalDateTime.of(2026,11,19,12,0));when(evaluaciones.listar(2L,entrenador.getCorreo())).thenReturn(List.of(ev));when(evaluaciones.autorizada(4L,2L,entrenador)).thenReturn(ev);
  var ej=mock(EjercicioCatalogo.class);when(ej.getId()).thenReturn(5L);when(ej.getNombre()).thenReturn("Remo");when(catalogo.buscar("",entrenador.getCorreo())).thenReturn(List.of(ej));
  var r=new Rutina();r.setId(99L);r.setEstado("BORRADOR");r.setCliente(cliente);r.setEntrenador(entrenador);
  when(entrenamiento.guardarRutina(eq(entrenador),eq(2L),any())).thenReturn(r);when(entrenamiento.rutinaEntrenador(entrenador,99L)).thenReturn(r);
  String location=mvc.perform(get("/planificacion/2/asistente").session(session).with(user(entrenador.getCorreo()).roles("ENTRENADOR"))).andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
  base=location.substring(0,location.lastIndexOf('/')+1);
 }
 MockHttpServletRequestBuilder request(int paso){return post(base+paso).session(session).with(user(entrenador.getCorreo()).roles("ENTRENADOR")).with(csrf());}
 void avanzar() throws Exception {
  mvc.perform(request(1).param("titulo","Fuerza general").param("objetivo","Mejorar técnica")).andExpect(redirectedUrl(base+2));
  mvc.perform(request(2).param("evaluacionId","4").param("programa","BUILD")).andExpect(redirectedUrl(base+3));
  mvc.perform(request(3).param("sesiones[0].nombre","Día 1 — Tren superior")).andExpect(redirectedUrl(base+4));
  mvc.perform(request(4).param("sesion","0").param("ejercicios[0].catalogoId","5").param("ejercicios[0].series","3").param("ejercicios[0].repeticiones","10").param("ejercicios[0].descansoSegundos","60")).andExpect(redirectedUrl(base+5));
 }
 @Test void cadaGetPresentaSoloSuPasoYNoPermiteSaltar() throws Exception {
  mvc.perform(get(base+1).session(session).with(user(entrenador.getCorreo()).roles("ENTRENADOR"))).andExpect(status().isOk()).andExpect(view().name("asistente-rutina/paso-1"));
  mvc.perform(get(base+5).session(session).with(user(entrenador.getCorreo()).roles("ENTRENADOR"))).andExpect(redirectedUrl(base+1));
  mvc.perform(request(5).param("accion","publicar").param("confirmar","true")).andExpect(status().isConflict());verify(entrenamiento,never()).guardarRutina(any(),any(),any());
 }
 @Test void erroresCercaDelCampoYValoresConservadosAlVolver() throws Exception {
  var fallo=mvc.perform(request(1).param("titulo","")).andExpect(status().isOk()).andExpect(model().attributeExists("errores")).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
  String mensaje="Escribe el nombre de la rutina.";assertTrue(fallo.contains(mensaje));assertEquals(fallo.indexOf(mensaje),fallo.lastIndexOf(mensaje));
  mvc.perform(request(1).param("titulo","Movilidad general")).andExpect(redirectedUrl(base+2));
  mvc.perform(request(2).param("accion","volver")).andExpect(redirectedUrl(base+1));
  var body=mvc.perform(get(base+1).session(session).with(user(entrenador.getCorreo()).roles("ENTRENADOR"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertTrue(body.contains("Movilidad general"));
 }
 @Test void guardarYReenviarNoCreaDosRutinas() throws Exception {
  avanzar();mvc.perform(request(5).param("accion","guardar")).andExpect(redirectedUrl("/rutinas"));mvc.perform(request(5).param("accion","guardar")).andExpect(redirectedUrl("/rutinas"));
  verify(entrenamiento,times(1)).guardarRutina(eq(entrenador),eq(2L),any());
 }
 @Test void publicarExigeConfirmacionYRepetirNoDuplica() throws Exception {
  avanzar();mvc.perform(request(5).param("accion","publicar")).andExpect(status().isOk()).andExpect(view().name("asistente-rutina/paso-5"));verify(entrenamiento,never()).publicar(any(),any());
  mvc.perform(request(5).param("accion","publicar").param("confirmar","true")).andExpect(redirectedUrl("/rutinas"));mvc.perform(request(5).param("accion","publicar").param("confirmar","true")).andExpect(redirectedUrl("/rutinas"));verify(entrenamiento,times(1)).publicar(entrenador,99L);
 }
 @Test void csrfYCamposProtegidosSeValidanEnServidor() throws Exception {
  mvc.perform(post(base+1).session(session).with(user(entrenador.getCorreo()).roles("ENTRENADOR")).param("titulo","Intento")).andExpect(status().isForbidden());
  mvc.perform(request(1).param("titulo","Nombre").param("id","999")).andExpect(status().isBadRequest());
 }
 @Test void cabecerasNormalesDelNavegadorNoSeConfundenConCamposDelFormulario() throws Exception {
  mvc.perform(request(1).header("Host","127.0.0.1:18089").header("User-Agent","Chrome de prueba").header("Accept","text/html").param("titulo","Fuerza general")).andExpect(redirectedUrl(base+2));
 }
 @Test void clienteNoAccedeYTokenNoSeTrasladaAOtroCliente() throws Exception {
  mvc.perform(get(base+1).session(session).with(user("client@ejemplo.test").roles("CLIENTE"))).andExpect(status().isForbidden());
  mvc.perform(get((base+1).replace("/planificacion/2/","/planificacion/3/")).session(session).with(user(entrenador.getCorreo()).roles("ENTRENADOR"))).andExpect(status().isForbidden());
 }
 @Test void cambiarSesionPreservaPrescripcionesYCancelacionNoBorra() throws Exception {
  avanzar();mvc.perform(request(4).param("accion","volver").param("sesion","0").param("ejercicios[0].catalogoId","5").param("ejercicios[0].series","4").param("ejercicios[0].repeticiones","8").param("ejercicios[0].descansoSegundos","90")).andExpect(redirectedUrl(base+3));
  mvc.perform(request(3).param("sesiones[0].nombre","Día 1 — Fuerza")).andExpect(redirectedUrl(base+4));
  var body=mvc.perform(get(base+4).session(session).with(user(entrenador.getCorreo()).roles("ENTRENADOR"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();assertTrue(body.contains("value=\"90\""));
  mvc.perform(post(base.replace("/paso/","/cancelar")).session(session).with(user(entrenador.getCorreo()).roles("ENTRENADOR")).with(csrf())).andExpect(redirectedUrl("/planificacion/2"));verify(entrenamiento,never()).guardarRutina(any(),any(),any());
 }
}
