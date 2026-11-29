package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.*;
import com.ironhousegym.soporte.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.regex.Pattern;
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
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Render real Thymeleaf con PostgreSQL; no afirma ejecutar JavaScript ni un navegador. */
@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class InterfazRegresionTest {
 @Autowired MockMvc mvc;
 @Autowired UsuarioRepository usuarios;
 @Autowired MembresiaRepository membresias;
 @Autowired TipoMembresiaCatalogoRepository tipos;
 @Autowired PasswordEncoder encoder;
 @Autowired EvaluacionClienteService evaluaciones;
 @Autowired CatalogoEjercicioService catalogo;
 @Autowired PlanificacionRutinaService planes;
 @Autowired BitacoraClienteService bitacora;
 RecepcionDatosPrueba d;
 @BeforeEach void preparar(){d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);}
 String pagina(String ruta,Usuario actor)throws Exception{return mvc.perform(get(ruta).with(user(actor.getCorreo()).roles(actor.getRol().name()))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);}
 long veces(String html,String patron){return Pattern.compile(patron).matcher(html).results().count();}
 @ParameterizedTest @EnumSource(Rol.class)
 void inicioApareceEnLosCuatroMenusConPanelPropio(Rol rol)throws Exception{
  var actor=switch(rol){case ADMINISTRADOR->d.admin();case RECEPCION->d.recepcion();case ENTRENADOR->d.entrenador();case CLIENTE->d.cliente();};
  var ruta=switch(rol){case ADMINISTRADOR->"/usuarios";case RECEPCION->"/clientes";case ENTRENADOR->"/mis-clientes";case CLIENTE->"/mis-rutinas";};
  String html=pagina(ruta,actor);
  assertEquals(1,veces(html,"aria-label=\"Inicio\""));
  if(rol==Rol.ENTRENADOR)assertTrue(html.contains("href=\"/mis-clientes\""));
  if(rol==Rol.CLIENTE)assertTrue(html.contains("href=\"/mis-rutinas\""));
 }
 @Test void membresiasUnSoloConjuntoSinPerderFiltroServidor()throws Exception{
  String html=pagina("/membresias?buscar="+d.cliente().getDocumento(),d.recepcion());
  for(String name:new String[]{"buscar","estado","desde","hasta"})assertEquals(1,veces(html,"name=\""+name+"\""),name);
  assertEquals(1,veces(html,"id=\"filtroTipo\""));
  assertTrue(html.contains(d.vigente().getCodigo()));assertTrue(html.contains(d.anterior().getCodigo()));
  assertFalse(html.contains(d.otroCliente().getNombre()));
  assertTrue(veces(html,"<span[^>]*class=\"[^\"]*estado-vigente")>0);
  assertTrue(veces(html,"<span[^>]*class=\"[^\"]*estado-vencida")>0);
 }
 @Test void dniYFechaDeAltaConservanRestricciones()throws Exception{
  String html=pagina("/clientes/nuevo",d.recepcion());
  assertTrue(html.contains("maxlength=\"8\""));assertTrue(html.contains("pattern=\"[0-9]{8}\""));
  assertTrue(html.contains("min=\""+com.ironhousegym.domain.FechaInicioMembresia.hoy()+"\""));
  assertTrue(html.contains("name=\"_csrf\""));
 }
 @Test void bitacoraConservaIdentificadorTokenYDosDecisiones()throws Exception{
  var ev=evaluaciones.guardar(d.cliente().getId(),EntrenadorFormularios.evaluacion(),d.entrenador().getCorreo());
  var ej=catalogo.registrar(EntrenadorFormularios.ejercicio(),d.entrenador().getCorreo());
  var rutina=planes.guardar(d.entrenador(),d.cliente().getId(),EntrenadorFormularios.rutina(ev.getId(),ej.getId()));planes.publicar(d.entrenador(),rutina.getId());
  Long sesionPlan=bitacora.planes(d.cliente(),rutina.getId()).getFirst().getId();
  String html=pagina("/mis-rutinas/"+rutina.getId()+"/registrar?sesionPlanId="+sesionPlan,d.cliente());
  assertTrue(html.contains("name=\"tokenRegistro\""));assertTrue(html.contains("name=\"sesionPlanId\""));assertTrue(html.contains("name=\"_csrf\""));
  assertEquals(2,veces(html,"name=\"finalizar\""));
  assertTrue(html.contains("value=\"false\""));assertTrue(html.contains("value=\"true\""));
  assertTrue(html.contains("step=\"0.001\""));assertTrue(html.contains("id=\"series-reales\""));
 }
 @Test void recursosNoInvocanAlertOConfirmNativos()throws Exception{
  var nativeDialog=Pattern.compile("(?<![.\\w])(?:alert|confirm)\\s*\\(|\\bwindow\\.(?:alert|confirm)\\s*\\(");
  try(var files=Files.walk(Path.of("src/main/resources"))){
   for(var p:files.filter(Files::isRegularFile).filter(p->p.toString().endsWith(".html")||p.toString().endsWith(".js")).toList()){
    assertFalse(nativeDialog.matcher(Files.readString(p)).find(),p.toString());
   }
  }
 }
}
