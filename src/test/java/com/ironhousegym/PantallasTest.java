package com.ironhousegym;
import com.ironhousegym.controller.*;
import com.ironhousegym.config.*;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
import java.nio.file.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest({ModulosController.class,InicioController.class,MembresiaController.class,ClienteController.class,SolicitudBajaController.class,LoginController.class})
@Import({SecurityConfig.class,CambioPasswordFilter.class})
class PantallasTest {
 @Autowired MockMvc mvc;
 @MockitoBean UsuarioRepository usuarios;
 @MockitoBean MembresiaRepository membresias;
 @MockitoBean TipoMembresiaCatalogoRepository tipos;
 @MockitoBean SolicitudBajaRepository solicitudes;
 @MockitoBean MovimientoRepository movimientos;
 @MockitoBean TipoMembresiaService servicio;
 @MockitoBean UsuarioDetailsService details;
 @MockitoBean MembresiaService membresiaService;
 @MockitoBean RegistroClienteCompletoService registro;
 @MockitoBean MovimientoService movimientoService;
 @MockitoBean SolicitudBajaService solicitudService;
 Usuario admin,cliente,entrenador;
 TipoMembresiaCatalogo plan;
 Membresia membresia;
 @BeforeEach void preparar(){
 admin=usuario(1L,Rol.ADMINISTRADOR);cliente=usuario(2L,Rol.CLIENTE);entrenador=usuario(3L,Rol.ENTRENADOR);
 when(usuarios.findByCorreo(anyString())).thenReturn(Optional.of(admin));
 when(usuarios.findById(2L)).thenReturn(Optional.of(cliente));
 when(usuarios.findAll()).thenReturn(List.of(admin,cliente,entrenador));
 plan=new TipoMembresiaCatalogo();plan.setId(1L);plan.setNombre("Plan Mensual");plan.setDuracionDias(30);plan.setPrecio(new BigDecimal("90.00"));plan.setActivo(true);plan.setDescripcion("Acceso a sala de entrenamiento");
 when(tipos.findAllByOrderByIdAsc()).thenReturn(List.of(plan));when(tipos.findById(1L)).thenReturn(Optional.of(plan));
 membresia=new Membresia();membresia.setId(1L);membresia.setCodigo("MEM-001");membresia.setCliente(cliente);membresia.setEntrenador(entrenador);membresia.setTipoCatalogo(plan);membresia.setTipo(TipoMembresia.MENSUAL);
 membresia.setFechaInicio(LocalDate.now());membresia.setFechaRegistro(LocalDate.now());membresia.setFechaVencimiento(LocalDate.now().plusDays(30));
 when(membresias.findAll()).thenReturn(List.of(membresia));when(membresias.findAllByOrderByIdDesc()).thenReturn(List.of(membresia));when(membresias.buscarConDetalles(1L)).thenReturn(Optional.of(membresia));
 when(solicitudes.findAllByOrderByIdDesc()).thenReturn(List.of());
 when(movimientos.findTop100ByOrderByIdDesc()).thenReturn(List.of());
 when(membresiaService.listarTiposActivos()).thenReturn(List.of(plan));when(membresiaService.listarClientes()).thenReturn(List.of(cliente));when(membresiaService.listarEntrenadores()).thenReturn(List.of(entrenador));
 when(membresiaService.listarMembresias()).thenReturn(List.of(membresia));
 }
 Usuario usuario(Long id,Rol rol){var u=new Usuario();u.setId(id);u.setCodigo("USR-"+id);u.setNombre(rol==Rol.CLIENTE?"Mariana López":rol==Rol.ENTRENADOR?"Carlos Torres":"Administradora");u.setCorreo(rol.name().toLowerCase()+"@ejemplo.test");u.setRol(rol);u.setDocumento("12345678");u.setDebeCambiarPassword(false);return u;}
 @Test void renderizaNuevasPantallasYFormularios() throws Exception{
 String[][] rutas={{"/","inicio"},{"/tipos-membresia","tipos"},{"/tipos-membresia/nuevo","nuevo-tipo"},{"/tipos-membresia/1/editar","editar-tipo"},{"/clientes","clientes"},{"/clientes/2","detalle-cliente"},{"/membresias","membresias"},{"/membresias/1","detalle-membresia"},{"/perfil","perfil"},{"/movimientos","movimientos"},{"/membresias/nueva","registrar-membresia"}};
 String renderDir=System.getProperty("gym.renderDir");
 var salida=renderDir==null?null:Path.of(renderDir);if(salida!=null)Files.createDirectories(salida);
 for(var ruta:rutas){var respuesta=mvc.perform(get(ruta[0]).with(user(admin.getCorreo()).roles("ADMINISTRADOR"))).andExpect(status().isOk()).andReturn().getResponse();if(salida!=null)Files.writeString(salida.resolve(ruta[1]+".html"),respuesta.getContentAsString(java.nio.charset.StandardCharsets.UTF_8));}
 }
 @Test void bajasConPlanPersonalizadoSeRenderizan() throws Exception{
 membresia.setTipo(null);
 var solicitud=new SolicitudBaja();solicitud.setId(1L);solicitud.setCodigo("SOL-0001");solicitud.setMembresia(membresia);solicitud.setMotivo("Cambio de horario");solicitud.setRegistradaPor(admin);solicitud.setSolicitadoPor(admin);solicitud.setFechaRegistro(LocalDate.now());solicitud.setFechaSolicitud(LocalDate.now());
 when(solicitudService.listarSolicitudes()).thenReturn(List.of(solicitud));when(solicitudService.obtenerSolicitud(1L)).thenReturn(solicitud);
 when(solicitudService.listarClientesActivos()).thenReturn(List.of(cliente));when(solicitudService.listarMembresiasVigentes()).thenReturn(List.of(membresia));
 for(String ruta:List.of("/solicitudes-baja","/solicitudes-baja/1"))mvc.perform(get(ruta).with(user(admin.getCorreo()).roles("ADMINISTRADOR"))).andExpect(status().isOk());
 mvc.perform(get("/solicitudes-baja/nueva").with(user("recepcion@ejemplo.test").roles("RECEPCION"))).andExpect(status().isOk());
 }
 @Test void recepcionVeSuPanelYRegistro() throws Exception{
 mvc.perform(get("/").with(user("recepcion@ejemplo.test").roles("RECEPCION"))).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Panel de operaciones")));
 mvc.perform(get("/clientes/nuevo").with(user("recepcion@ejemplo.test").roles("RECEPCION"))).andExpect(status().isOk());
 }
 @Test void clienteNoPuedeConsultarDatosDeOtroCliente() throws Exception{
 mvc.perform(get("/clientes/2").with(user("cliente@ejemplo.test").roles("CLIENTE"))).andExpect(status().isForbidden());
 }
 @Test void recepcionNoAdministraCatalogo() throws Exception{
 mvc.perform(get("/tipos-membresia").with(user("recepcion@ejemplo.test").roles("RECEPCION"))).andExpect(status().isForbidden());
 mvc.perform(post("/tipos-membresia/1/estado").param("activo","false").with(csrf()).with(user("recepcion@ejemplo.test").roles("RECEPCION"))).andExpect(status().isForbidden());
 verifyNoInteractions(servicio);
 }
 @Test void csrfEsObligatorioParaModificar() throws Exception{
 mvc.perform(post("/tipos-membresia/1/estado").param("activo","false").with(user(admin.getCorreo()).roles("ADMINISTRADOR"))).andExpect(status().isForbidden());verifyNoInteractions(servicio);
 }
 @Test void guardaCatalogoConPermisosYCsrf() throws Exception{
 mvc.perform(post("/tipos-membresia/guardar").param("nombre","Plan especial").param("duracionDias","45").param("precio","150.00").with(csrf()).with(user(admin.getCorreo()).roles("ADMINISTRADOR"))).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/tipos-membresia"));
 verify(servicio).guardar(any());
 }
 @Test void faltaDeRegistroDevuelve404() throws Exception{
 mvc.perform(get("/membresias/999").with(user(admin.getCorreo()).roles("ADMINISTRADOR"))).andExpect(status().isNotFound());
 }

 @Test void loginExplicaCorreoIncompletoSinConsultarLaCuenta() throws Exception{
  var resultado=mvc.perform(post("/login").with(csrf()).param("username","anagmail.com").param("password","Prueba123!"))
   .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?formulario")).andReturn();
  var sesion=(org.springframework.mock.web.MockHttpSession)resultado.getRequest().getSession(false);
  assert sesion!=null;
  mvc.perform(get("/login").session(sesion)).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Falta el símbolo @")));
 }
 @Test void loginExplicaContrasenaVacia() throws Exception{
  mvc.perform(post("/login").with(csrf()).param("username","ana@correo.com").param("password",""))
   .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?formulario"))
   .andExpect(request().sessionAttribute("errorFormularioLogin","Ingresa tu contraseña para iniciar sesión."));
 }
 @Test void conflictoDeBaseNoExponeSqlAlUsuario() throws Exception{
  doThrow(new org.springframework.dao.DataIntegrityViolationException("SQL SECRETO")).when(servicio).guardar(any());
  mvc.perform(post("/tipos-membresia/guardar").with(csrf()).with(user(admin.getCorreo()).roles("ADMINISTRADOR"))
   .param("nombre","Plan mensual").param("precio","100").param("duracionDias","30"))
   .andExpect(status().isConflict()).andExpect(content().string(org.hamcrest.Matchers.containsString("No se pudo guardar")))
   .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("SQL SECRETO"))));
 }
 @Test void enlaceInvalidoMuestraInstrucciones() throws Exception{
  mvc.perform(get("/membresias/abc").with(user(admin.getCorreo()).roles("ADMINISTRADOR")))
   .andExpect(status().isBadRequest()).andExpect(content().string(org.hamcrest.Matchers.containsString("Regresa al listado")));
 }

}
