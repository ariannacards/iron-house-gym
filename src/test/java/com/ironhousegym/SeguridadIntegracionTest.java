package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class SeguridadIntegracionTest {
    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    static final String CLAVE="SoloPrueba2026!";
    Map<Rol,Usuario> cuentas;
    @BeforeEach void preparar() {
        cuentas=new EnumMap<>(Rol.class);
        for(var rol:Rol.values()) {
            var u=new Usuario();String id=UUID.randomUUID().toString().substring(0,12);
            u.setCodigo("S2-"+id);u.setNombre("Prueba seguridad "+rol);u.setCorreo(id+"@ejemplo.test");
            u.setPassword(encoder.encode(CLAVE));u.setRol(rol);u.setActivo(true);u.setDebeCambiarPassword(false);
            cuentas.put(rol,usuarios.saveAndFlush(u));
        }
    }
    MockHttpSession login(Usuario usuario,String clave,String destino) throws Exception {
        var result=mvc.perform(post("/login").with(csrf()).param("username",usuario.getCorreo()).param("password",clave))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl(destino)).andReturn();
        return (MockHttpSession)result.getRequest().getSession(false);
    }
    @Test void RF03_persistenciaDeTresFallosBloqueoYVencimiento() throws Exception {
        var u=cuentas.get(Rol.CLIENTE);
        for(int i=1;i<=3;i++) {
            login(u,"Incorrecta2026!","/login?error");usuarios.flush();
            assertEquals(i,usuarios.findById(u.getId()).orElseThrow().getIntentosFallidos());
            if(i<3)assertNull(u.getBloqueadoHasta());else assertNotNull(u.getBloqueadoHasta());
        }
        var hasta=u.getBloqueadoHasta();login(u,CLAVE,"/login?error");assertEquals(hasta,u.getBloqueadoHasta());
        u.setBloqueadoHasta(LocalDateTime.now().minusSeconds(1));usuarios.saveAndFlush(u);
        var sesion=login(u,CLAVE,"/");assertNotNull(sesion.getAttribute("SPRING_SECURITY_CONTEXT"));
        assertEquals(0,u.getIntentosFallidos());assertNull(u.getBloqueadoHasta());
    }
    @Test void RF03_exitoIntermedioReiniciaContadorPersistido() throws Exception {
        var u=cuentas.get(Rol.CLIENTE);for(int i=0;i<2;i++)login(u,"Incorrecta2026!","/login?error");
        login(u,CLAVE,"/");assertEquals(0,u.getIntentosFallidos());
        login(u,"Incorrecta2026!","/login?error");assertEquals(1,u.getIntentosFallidos());assertNull(u.getBloqueadoHasta());
    }
    @ParameterizedTest @EnumSource(Rol.class)
    void matrizDePermisosConAutenticacionReal(Rol rol) throws Exception {
        var sesion=login(cuentas.get(rol),CLAVE,"/");
        Map<String,Set<Rol>> permisos=new LinkedHashMap<>();
        permisos.put("/usuarios",Set.of(Rol.ADMINISTRADOR));
        permisos.put("/clientes",Set.of(Rol.ADMINISTRADOR,Rol.RECEPCION));
        permisos.put("/clientes/nuevo",Set.of(Rol.RECEPCION));
        permisos.put("/membresias",Set.of(Rol.ADMINISTRADOR,Rol.RECEPCION));
        permisos.put("/tipos-membresia",Set.of(Rol.ADMINISTRADOR));
        permisos.put("/movimientos",Set.of(Rol.ADMINISTRADOR));
        permisos.put("/solicitudes-baja",Set.of(Rol.ADMINISTRADOR,Rol.RECEPCION));
        permisos.put("/solicitudes-baja/nueva",Set.of(Rol.RECEPCION));
        permisos.put("/mis-clientes",Set.of(Rol.ENTRENADOR));
        permisos.put("/rutinas",Set.of(Rol.ENTRENADOR));
        permisos.put("/seguimiento",Set.of(Rol.ENTRENADOR));
        permisos.put("/mis-rutinas",Set.of(Rol.CLIENTE));
        permisos.put("/mi-historial",Set.of(Rol.CLIENTE));
        permisos.put("/mi-bitacora",Set.of(Rol.CLIENTE));
        permisos.put("/mi-membresia",Set.of(Rol.CLIENTE));
        permisos.put("/perfil",EnumSet.allOf(Rol.class));
        for(var ruta:permisos.entrySet())mvc.perform(get(ruta.getKey()).session(sesion))
            .andExpect(status().is(ruta.getValue().contains(rol)?200:403));
    }
    @ParameterizedTest @EnumSource(value=Rol.class,names={"RECEPCION","ENTRENADOR","CLIENTE"})
    void adminDesactivaCuentaYLaSesionSeRevoca(Rol rol) throws Exception {
        var u=cuentas.get(rol);var sesion=login(u,CLAVE,"/");
        var admin=login(cuentas.get(Rol.ADMINISTRADOR),CLAVE,"/");
        mvc.perform(post("/usuarios/"+u.getId()+"/estado").session(admin).with(csrf()).param("activo","false"))
            .andExpect(status().is3xxRedirection());
        assertFalse(u.isActivo());
        mvc.perform(get("/perfil").session(sesion)).andExpect(redirectedUrl("/login?error"));
        assertTrue(sesion.isInvalid());login(u,CLAVE,"/login?error");
    }
    @Test void cuentaInactivaNoPuedeUsarCambioDeClaveNiSesionAntigua() throws Exception {
        var u=cuentas.get(Rol.CLIENTE);var sesion=login(u,CLAVE,"/");
        u.setActivo(false);usuarios.saveAndFlush(u);String hash=u.getPassword();
        mvc.perform(post("/cambiar-password").session(sesion).with(csrf()).param("passwordActual",CLAVE)
            .param("passwordNueva","NuevaPrueba2026!").param("confirmarPassword","NuevaPrueba2026!"))
            .andExpect(redirectedUrl("/login?error"));
        assertTrue(sesion.isInvalid());assertEquals(hash,u.getPassword());
    }
    @Test void cambioTemporalObligatorioConservaBCrypt() throws Exception {
        var u=cuentas.get(Rol.CLIENTE);u.setDebeCambiarPassword(true);usuarios.saveAndFlush(u);
        var sesion=login(u,CLAVE,"/cambiar-password");
        mvc.perform(get("/mis-rutinas").session(sesion)).andExpect(redirectedUrl("/cambiar-password"));
        mvc.perform(get("/cambiar-password").session(sesion)).andExpect(status().isOk());
        mvc.perform(post("/cambiar-password").session(sesion).with(csrf()).param("passwordActual",CLAVE)
            .param("passwordNueva","NuevaPrueba2026!").param("confirmarPassword","NuevaPrueba2026!"))
            .andExpect(redirectedUrl("/"));
        assertFalse(u.isDebeCambiarPassword());assertTrue(encoder.matches("NuevaPrueba2026!",u.getPassword()));
        assertTrue(u.getPassword().startsWith("{bcrypt-nfc}$2"));
        mvc.perform(get("/mis-rutinas").session(sesion)).andExpect(status().isOk());
        login(u,CLAVE,"/login?error");login(u,"NuevaPrueba2026!","/");
    }
    @Test void csrfLogoutYSesionConservados() throws Exception {
        var u=cuentas.get(Rol.CLIENTE);
        mvc.perform(post("/login").param("username",u.getCorreo()).param("password",CLAVE)).andExpect(status().isForbidden());
        var sesion=login(u,CLAVE,"/");
        mvc.perform(post("/logout").session(sesion)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(sesion).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        assertTrue(sesion.isInvalid());mvc.perform(get("/perfil")).andExpect(redirectedUrl("/login"));
    }
    @Test void estadosDeCuentaNoRevelanExistenciaYValidacionSeConserva() throws Exception {
        var u=cuentas.get(Rol.CLIENTE);login(u,"Incorrecta2026!","/login?error");
        u.setActivo(false);usuarios.saveAndFlush(u);login(u,CLAVE,"/login?error");
        mvc.perform(post("/login").with(csrf()).param("username","noexiste@ejemplo.test").param("password",CLAVE)).andExpect(redirectedUrl("/login?error"));
        mvc.perform(get("/login?error")).andExpect(content().string(org.hamcrest.Matchers.containsString("No se pudo iniciar sesión. Revisa tus datos o inténtalo más tarde.")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(u.getCorreo()))));
        mvc.perform(post("/login").with(csrf()).param("username","sin-arroba.com").param("password",CLAVE)).andExpect(redirectedUrl("/login?formulario"));
    }
    @Test void cuentasNoAdministradorasNoPuedenDesactivarNiDecidirBajas() throws Exception {
        for(var rol:List.of(Rol.RECEPCION,Rol.ENTRENADOR,Rol.CLIENTE)) {
            var sesion=login(cuentas.get(rol),CLAVE,"/");
            mvc.perform(post("/usuarios/"+cuentas.get(Rol.CLIENTE).getId()+"/estado").session(sesion).with(csrf()).param("activo","false")).andExpect(status().isForbidden());
            mvc.perform(post("/solicitudes-baja/999/decision").session(sesion).with(csrf()).param("decision","APROBAR")).andExpect(status().isForbidden());
        }
        assertTrue(cuentas.get(Rol.CLIENTE).isActivo());
    }
}
