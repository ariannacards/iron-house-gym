package com.ironhousegym.config;

import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import com.ironhousegym.service.UsuarioDetailsService;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.transport.HttpsRedirectFilter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Seguridad real y Tomcat temporal; repositorio simulado, sin datasource ni JPA. */
@SpringBootTest(classes = SeguridadProduccionTest.ServidorSinBase.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"DB_JDBC_URL=jdbc:postgresql://127.0.0.1:1/ihg_security_no_database?sslmode=require",
                "DB_USERNAME=ihg_security_test", "DB_PASSWORD=unused-not-connected",
                "gym.test.seguridad-produccion=true"})
@ActiveProfiles("produccion")
class SeguridadProduccionTest {
    private static final String HOST_PUBLICO = "iron-house-gym.onrender.com";
    private static final String CLAVE_SINTETICA = "SoloPruebaLocal2026!";
    @LocalServerPort int puerto;
    @Autowired SecurityFilterChain cadena;
    @Autowired Environment entorno;
    @Autowired UsuarioRepository usuarios;
    @Autowired UsuarioDetailsService detalles;
    @Autowired PasswordEncoder encoder;
    @Autowired ApplicationContext contexto;
    final HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER).build();

    @BeforeEach
    void cuentasSoloEnMemoria() {
        reset(usuarios, detalles);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        for (Rol rol : Rol.values()) {
            Usuario usuario = new Usuario();
            usuario.setId((long) rol.ordinal() + 1);
            usuario.setCorreo(rol.name().toLowerCase() + "@seguridad.example.test");
            usuario.setRol(rol);
            usuario.setActivo(true);
            usuario.setDebeCambiarPassword(false);
            usuario.setPassword(encoder.encode(CLAVE_SINTETICA));
            when(usuarios.findByCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));
            when(usuarios.buscarParaAutenticacion(usuario.getCorreo())).thenReturn(Optional.of(usuario));
            when(detalles.loadUserByUsername(usuario.getCorreo())).thenReturn(User.withUsername(usuario.getCorreo())
                    .password(usuario.getPassword()).roles(rol.name()).build());
        }
    }

    @Test
    void produccionArrancaCadenaModernaConCsrfYCookiesSeguras() {
        assertTrue(entorno.matchesProfiles("produccion"));
        assertFalse(contexto.containsBean("dataSource"));
        assertFalse(contexto.containsBean("entityManagerFactory"));
        assertTrue(cadena.getFilters().stream().anyMatch(HttpsRedirectFilter.class::isInstance));
        assertTrue(cadena.getFilters().stream().anyMatch(CsrfFilter.class::isInstance));
        assertEquals("framework", entorno.getProperty("server.forward-headers-strategy"));
        assertEquals("true", entorno.getProperty("server.servlet.session.cookie.secure"));
        assertEquals("true", entorno.getProperty("server.servlet.session.cookie.http-only"));
        assertTrue(encoder.matches(CLAVE_SINTETICA, encoder.encode(CLAVE_SINTETICA)));
    }

    @Test
    void httpSinProxyRedirigeAHttps() throws Exception {
        // HTTP público usa 80; el puerto interno aleatorio solo se usa para simular el proxy.
        var request = new MockHttpServletRequest("GET", "/login");
        request.setServerName(HOST_PUBLICO);
        request.setServerPort(80);
        var response = new MockHttpServletResponse();
        var https = cadena.getFilters().stream().filter(HttpsRedirectFilter.class::isInstance).findFirst().orElseThrow();
        https.doFilter(request, response, new MockFilterChain());
        assertEquals(302, response.getStatus());
        assertEquals("https://" + HOST_PUBLICO + "/login", response.getRedirectedUrl());
    }

    @Test
    void protoHttpDelProxyRedirigeAlHostPublicoSinPuertoInterno() throws Exception {
        var r = enviar("GET", "/login?origen=prueba", "", "", "http");
        assertEquals(302, r.statusCode());
        assertEquals("https://" + HOST_PUBLICO + "/login?origen=prueba", r.headers().firstValue("Location").orElseThrow());
    }

    @Test
    void httpsTerminadoEnProxyLlegaSinBucleYConCookiesSecureHttpOnly() throws Exception {
        var r = enviar("GET", "/login", "", "", "https");
        assertEquals(200, r.statusCode());
        assertTrue(r.headers().firstValue("Location").isEmpty());
        String cookie = r.headers().firstValue("Set-Cookie").orElseThrow();
        assertTrue(cookie.contains("Secure"));
        assertTrue(cookie.contains("HttpOnly"));
        assertTrue(r.headers().firstValue("Strict-Transport-Security").isPresent());
    }

    @Test
    void accesoAnonimoRedirigeAlLoginPublicoHttps() throws Exception {
        var r = enviar("GET", "/perfil", "", "", "https");
        assertEquals(302, r.statusCode());
        assertEquals("https://" + HOST_PUBLICO + "/login", r.headers().firstValue("Location").orElseThrow());
    }

    @Test
    void csrfImpidePostDeLoginSinToken() throws Exception {
        assertEquals(403, enviar("POST", "/login", "username=prueba&password=prueba", "", "https").statusCode());
        verify(detalles, never()).loadUserByUsername(anyString());
    }

    @ParameterizedTest
    @EnumSource(Rol.class)
    void loginPerfilYPermisosDeCuatroRolesSeConservan(Rol rol) throws Exception {
        String cookie = ingresar(rol);
        assertEquals(200, enviar("GET", "/perfil", "", cookie, "https").statusCode());
        int esperado = rol == Rol.ADMINISTRADOR ? 200 : 403;
        assertEquals(esperado, enviar("GET", "/usuarios", "", cookie, "https").statusCode());
    }

    @Test
    void logoutExigeCsrfYCierraLaSesion() throws Exception {
        String cookie = ingresar(Rol.CLIENTE);
        assertEquals(403, enviar("POST", "/logout", "", cookie, "https").statusCode());
        var perfil = enviar("GET", "/perfil", "", cookie, "https");
        assertEquals(200, perfil.statusCode());
        var salida = enviar("POST", "/logout", "_csrf=" + codificar(perfil.body()), cookie, "https");
        assertEquals(302, salida.statusCode());
        assertTrue(salida.headers().firstValue("Location").orElseThrow().endsWith("/login?logout"));
        assertEquals(302, enviar("GET", "/perfil", "", cookie, "https").statusCode());
    }

    private String ingresar(Rol rol) throws Exception {
        var formulario = enviar("GET", "/login", "", "", "https");
        String cookie = formulario.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
        String correo = rol.name().toLowerCase() + "@seguridad.example.test";
        var respuesta = enviar("POST", "/login", "username=" + codificar(correo)
                + "&password=" + codificar(CLAVE_SINTETICA) + "&_csrf=" + codificar(formulario.body()), cookie, "https");
        assertEquals(302, respuesta.statusCode());
        assertEquals("/", URI.create(respuesta.headers().firstValue("Location").orElseThrow()).getPath());
        return respuesta.headers().firstValue("Set-Cookie").map(x -> x.split(";", 2)[0]).orElse(cookie);
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String cuerpo, String cookie, String proto) throws Exception {
        var request = HttpRequest.newBuilder(uri(ruta)).timeout(Duration.ofSeconds(10)).header("X-Forwarded-Proto", proto)
                .header("X-Forwarded-Host", HOST_PUBLICO).header("X-Forwarded-Port", proto.equals("https") ? "443" : "80");
        // Simula el salto interno HTTP del proxy: el navegador externo recibe la cookie por HTTPS.
        if (!cookie.isEmpty()) request.header("Cookie", cookie);
        if (metodo.equals("POST")) request.header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo));
        else request.GET();
        return cliente.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String ruta) { return URI.create("http://127.0.0.1:" + puerto + ruta); }
    private static String codificar(String valor) { return URLEncoder.encode(valor, StandardCharsets.UTF_8); }

    @Configuration(proxyBeanMethods = false)
    @Profile("produccion")
    @ConditionalOnProperty(name = "gym.test.seguridad-produccion", havingValue = "true")
    @EnableAutoConfiguration(excludeName = {
            "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
            "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
            "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration"})
    @Import({SecurityConfig.class, CambioPasswordFilter.class, Endpoints.class})
    static class ServidorSinBase {
        @Bean UsuarioRepository usuarios() { return mock(UsuarioRepository.class); }
        @Bean UsuarioDetailsService detalles() { return mock(UsuarioDetailsService.class); }
    }

    @RestController
    @Profile("produccion")
    @ConditionalOnProperty(name = "gym.test.seguridad-produccion", havingValue = "true")
    static class Endpoints {
        @GetMapping({"/login", "/perfil"}) String formulario(CsrfToken token) { return token.getToken(); }
        @GetMapping("/usuarios") String usuarios() { return "Administración de prueba"; }
    }
}
