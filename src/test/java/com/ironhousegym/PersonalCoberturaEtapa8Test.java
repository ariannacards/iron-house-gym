package com.ironhousegym;
import com.ironhousegym.entity.*;import com.ironhousegym.repository.*;import com.ironhousegym.soporte.*;
import java.util.*;import java.time.LocalDateTime;
import org.junit.jupiter.api.*;import org.junit.jupiter.params.ParameterizedTest;import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.test.context.ActiveProfiles;import org.springframework.test.web.servlet.MockMvc;import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class PersonalCoberturaEtapa8Test {
 @Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;@Autowired MovimientoRepository movimientos;@Autowired MockMvc mvc;
 RecepcionDatosPrueba d;
 @BeforeEach void preparar(){d=RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder);}
 @SuppressWarnings("unchecked") List<Usuario> buscar(String criterio,String rol,String estado)throws Exception{return (List<Usuario>)mvc.perform(get("/usuarios").param("buscar",criterio).param("rolFiltro",rol).param("estadoFiltro",estado).with(user(d.admin().getCorreo()).roles("ADMINISTRADOR"))).andExpect(status().isOk()).andReturn().getModelAndView().getModel().get("usuarios");}
 @ParameterizedTest @ValueSource(strings={"nombre","correo","codigo"}) void RF08_busquedaConFiltros(String campo)throws Exception{
  var cuenta=d.recepcion();String texto=switch(campo){case "nombre"->cuenta.getNombre();case "correo"->cuenta.getCorreo();default->cuenta.getCodigo();};assertEquals(List.of(cuenta.getId()),buscar(" "+texto.toUpperCase(Locale.ROOT)+" ","RECEPCION","ACTIVO").stream().map(Usuario::getId).toList());assertTrue(buscar(texto,"ENTRENADOR","ACTIVO").isEmpty());
 }
 @Test void RF08_filtroInactivosYVacio()throws Exception{d.recepcion().setActivo(false);usuarios.saveAndFlush(d.recepcion());assertTrue(buscar(d.recepcion().getCorreo(),"RECEPCION","ACTIVO").isEmpty());assertEquals(1,buscar(d.recepcion().getCorreo(),"RECEPCION","INACTIVO").size());assertTrue(buscar(UUID.randomUUID().toString(),"TODOS","TODOS").isEmpty());}
 @Test void H03_operacionesExitosasAuditadasConActorYFecha()throws Exception{
  LocalDateTime inicio=LocalDateTime.now().minusSeconds(1);String correo="personal-"+UUID.randomUUID()+"@ejemplo.test";
  mvc.perform(post("/usuarios/nuevo").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf()).param("nombre","Personal Nuevo").param("correo",correo).param("rol","RECEPCION")).andExpect(status().is3xxRedirection());
  var cuenta=usuarios.findByCorreo(correo).orElseThrow();Long id=cuenta.getId();
  mvc.perform(post("/usuarios/"+id+"/editar").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf()).param("nombre","Personal Actualizado").param("correo",correo)).andExpect(status().is3xxRedirection());
  for(boolean activo:new boolean[]{false,true})mvc.perform(post("/usuarios/"+id+"/estado").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf()).param("activo",String.valueOf(activo))).andExpect(status().is3xxRedirection());
  var respuesta=mvc.perform(post("/usuarios/"+id+"/restablecer").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf())).andExpect(status().is3xxRedirection()).andReturn();
  assertTrue(encoder.matches((String)respuesta.getFlashMap().get("contrasenaTemporal"),usuarios.findById(id).orElseThrow().getPassword()));
  movimientos.flush();var eventos=movimientos.findAll().stream().filter(m->m.getActor().equals(d.admin().getCorreo())&&m.getDetalle().startsWith("Usuario #"+id)).toList();assertEquals(5,eventos.size());assertEquals(Set.of("USUARIO_CREADO","USUARIO_EDITADO","USUARIO_DESACTIVADO","USUARIO_ACTIVADO","ACCESO_RESTABLECIDO"),eventos.stream().map(Movimiento::getAccion).collect(java.util.stream.Collectors.toSet()));
  assertTrue(eventos.stream().allMatch(m->!m.getFecha().isBefore(inicio)&&!m.getFecha().isAfter(LocalDateTime.now().plusSeconds(1))));
 }
 @Test void H03_validacionNoGeneraAuditoriaEnganosa()throws Exception{long antes=movimientos.count();mvc.perform(post("/usuarios/"+d.recepcion().getId()+"/editar").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf()).param("nombre","Nombre Valido").param("correo","sin-arroba")).andExpect(status().is3xxRedirection());assertEquals(antes,movimientos.count());assertEquals(d.recepcion().getCorreo(),usuarios.findById(d.recepcion().getId()).orElseThrow().getCorreo());}
}
