package com.ironhousegym;

import com.ironhousegym.config.CambioPasswordFilter;
import com.ironhousegym.config.SecurityConfig;
import com.ironhousegym.controller.InicioController;
import com.ironhousegym.controller.LoginController;
import com.ironhousegym.dto.PanelInicioDTO;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.service.PanelInicioService;
import com.ironhousegym.service.UsuarioDetailsService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Regresión MVC con Thymeleaf y seguridad reales, sin conexiones ni datos PostgreSQL. */
@WebMvcTest({InicioController.class, LoginController.class, com.ironhousegym.controller.ClienteConsultaController.class})
@Import({SecurityConfig.class, CambioPasswordFilter.class})
class PanelesRecursosWebTest {
    @MockitoBean com.ironhousegym.service.EntrenamientoService entrenamiento;
    @MockitoBean com.ironhousegym.service.ResumenClienteService resumen;
    private void resumenCliente(java.util.List<com.ironhousegym.service.ResumenClienteService.Punto> puntos){
        var c=new Usuario();c.setId(2L);c.setCorreo("cliente.resumen@ejemplo.test");c.setRol(Rol.CLIENTE);c.setActivo(true);c.setDebeCambiarPassword(false);
        when(usuarios.findByCorreo(c.getCorreo())).thenReturn(Optional.of(c));
        when(entrenamiento.actor(c.getCorreo(),Rol.CLIENTE)).thenReturn(c);
        when(resumen.calcular(eq(c),any(),any())).thenReturn(new com.ironhousegym.service.ResumenClienteService.Resumen(java.time.LocalDate.of(2026,11,1),java.time.LocalDate.of(2026,11,30),2,2,4,32,puntos,!puntos.isEmpty()));
    }
    @Test void resumenRenderizaComparacionDelMismoEjercicioSinInventarPeso() throws Exception {
        var d=java.time.LocalDate.of(2026,11,1);
        resumenCliente(List.of(new com.ironhousegym.service.ResumenClienteService.Punto(d,1L,"Remo",2,16,null),new com.ironhousegym.service.ResumenClienteService.Punto(d.plusDays(3),1L,"Remo",2,16,java.math.BigDecimal.TEN),new com.ironhousegym.service.ResumenClienteService.Punto(d,2L,"Otro ejercicio",2,16,null)));
        mvc.perform(get("/mi-progreso").with(user("cliente.resumen@ejemplo.test").roles("CLIENTE"))).andExpect(status().isOk())
          .andExpect(content().string(containsString("data-comparison-exercise=\"1\"")))
          .andExpect(content().string(org.hamcrest.Matchers.not(containsString("data-comparison-exercise=\"2\""))))
          .andExpect(content().string(containsString("Sin registro")))
          .andExpect(content().string(containsString("01/11/2026")));
    }
    @Test void resumenSinDatosTieneMensajeBreveYNoComparaciones() throws Exception {
        resumenCliente(List.of());
        mvc.perform(get("/mi-progreso").with(user("cliente.resumen@ejemplo.test").roles("CLIENTE"))).andExpect(status().isOk())
          .andExpect(content().string(containsString("Registra el mismo ejercicio en dos fechas distintas")))
          .andExpect(content().string(org.hamcrest.Matchers.not(containsString("data-comparison-exercise=\""))));
    }
    @Autowired com.ironhousegym.service.PausaLoginService pausas;
    @Test void contadorAnonimoSoloExponeTiempoDeSuSesion() throws Exception {
        var sesion=new org.springframework.mock.web.MockHttpSession();
        pausas.fallo(sesion);pausas.fallo(sesion);pausas.fallo(sesion);
        mvc.perform(get("/login/espera").session(sesion)).andExpect(status().isOk())
          .andExpect(header().string("Cache-Control","no-store"))
          .andExpect(jsonPath("$.segundosRestantes").value(org.hamcrest.Matchers.greaterThan(295)))
          .andExpect(jsonPath("$.correo").doesNotExist());
        mvc.perform(get("/login/espera")).andExpect(status().isOk()).andExpect(jsonPath("$.segundosRestantes").value(0));
    }
    @Test void loginPausadoSeRenderizaDeshabilitadoSinJavaScript() throws Exception {
        var sesion=new org.springframework.mock.web.MockHttpSession();pausas.fallo(sesion);pausas.fallo(sesion);pausas.fallo(sesion);
        mvc.perform(get("/login").session(sesion)).andExpect(status().isOk())
          .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"pausa-tiempo\"")))
          .andExpect(content().string(org.hamcrest.Matchers.containsString("disabled=\"disabled\"")));
    }
    @Autowired MockMvc mvc;
    @MockitoBean PanelInicioService paneles;
    @MockitoBean UsuarioRepository usuarios;
    @MockitoBean UsuarioDetailsService details;

    @ParameterizedTest
    @EnumSource(Rol.class)
    void renderizaPanelCorrespondienteAlRol(Rol rol) throws Exception {
        String correo = "panel@ejemplo.test";
        var cuenta = new Usuario();
        cuenta.setCorreo(correo);
        cuenta.setRol(rol);
        cuenta.setActivo(true);
        cuenta.setDebeCambiarPassword(false);
        when(usuarios.findByCorreo(correo)).thenReturn(Optional.of(cuenta));
        when(paneles.consultar(correo)).thenReturn(new PanelInicioDTO("Prueba de panel", rol,
                List.of(), List.of(), null, null, null, false));
        String plantilla = switch (rol) {
            case ADMINISTRADOR, RECEPCION -> "inicio";
            case ENTRENADOR -> "inicio-entrenador";
            case CLIENTE -> "inicio-cliente";
        };

        mvc.perform(get("/").with(user(correo).roles(rol.name())))
                .andExpect(status().isOk())
                .andExpect(view().name(plantilla))
                .andExpect(content().string(containsString("data-panel=\"" + rol.name().toLowerCase(Locale.ROOT) + "\"")))
                .andExpect(content().string(containsString("Prueba de panel")));
        verify(paneles).consultar(correo);
    }

    @ParameterizedTest
    @EnumSource(Rol.class)
    void catalogoPermaneceEnMenuSoloParaEntrenadorConOrdenYNombreAccesible(Rol rol) throws Exception {
        String correo = "menu@ejemplo.test";
        var cuenta = new Usuario();
        cuenta.setCorreo(correo); cuenta.setRol(rol); cuenta.setActivo(true);
        cuenta.setDebeCambiarPassword(false);
        when(usuarios.findByCorreo(correo)).thenReturn(Optional.of(cuenta));
        when(paneles.consultar(correo)).thenReturn(new PanelInicioDTO("Menú", rol,
                List.of(), List.of(), null, null, null, false));
        String html = mvc.perform(get("/").with(user(correo).roles(rol.name())))
                .andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        var nav = java.util.regex.Pattern.compile("<nav aria-label=\"Navegación principal\">(.*?)</nav>",
                java.util.regex.Pattern.DOTALL).matcher(html);
        org.junit.jupiter.api.Assertions.assertTrue(nav.find());
        String menu = nav.group(1);
        if (rol == Rol.ENTRENADOR) {
            org.junit.jupiter.api.Assertions.assertTrue(menu.contains("aria-label=\"Catálogo de ejercicios\""));
            int rutinas = menu.indexOf("href=\"/rutinas\"");
            int catalogo = menu.indexOf("href=\"/ejercicios-catalogo\"");
            int seguimiento = menu.indexOf("href=\"/seguimiento\"");
            org.junit.jupiter.api.Assertions.assertTrue(rutinas >= 0 && rutinas < catalogo && catalogo < seguimiento);
        } else {
            org.junit.jupiter.api.Assertions.assertFalse(menu.contains("href=\"/ejercicios-catalogo\""));
        }
    }

    @Test
    void loginConservaMensajeYFormulario() throws Exception {
        mvc.perform(get("/login?error"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Revisa tus datos o inténtalo más tarde.")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
        verifyNoInteractions(paneles);
    }

    @Test
    void panelAnonimoRedirigeAlLogin() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        verifyNoInteractions(paneles);
    }

    @Test
    void todosLosRecursosEstaticosConservanSusRutasPublicas() throws Exception {
        Path base = Path.of("src/main/resources/static");
        try (var paths = Files.walk(base)) {
            for (var archivo : paths.filter(Files::isRegularFile)
                    .filter(p -> !p.toString().endsWith(".md")).toList()) {
                String ruta = "/" + base.relativize(archivo).toString().replace('\\', '/');
                mvc.perform(get(ruta)).andExpect(status().isOk())
                        .andExpect(content().bytes(Files.readAllBytes(archivo)));
            }
        }
    }
}
