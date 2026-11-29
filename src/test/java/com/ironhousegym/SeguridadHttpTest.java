package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.UsuarioRepository;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

/** HTTP por socket contra Tomcat real. No automatiza un navegador. */
@Tag("database") @ActiveProfiles("test")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class SeguridadHttpTest {
    @LocalServerPort int puerto;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    final List<Usuario> fixtures=new ArrayList<>();
    final List<String> evidencia=new ArrayList<>();
    final String clave="HttpSoloPrueba2026!";
    HttpClient cliente() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL))
                .followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(5)).build();
    }
    HttpResponse<String> get(HttpClient c,String ruta) throws Exception {
        return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10)).GET().build(),HttpResponse.BodyHandlers.ofString());
    }
    HttpResponse<String> post(HttpClient c,String ruta,Map<String,String> datos,String token) throws Exception {
        var campos=new LinkedHashMap<>(datos);if(token!=null)campos.put("_csrf",token);
        String body=campos.entrySet().stream().map(e->URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&"));
        return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10))
                .header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
    String csrf(HttpResponse<String> html) {
        var m=Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(html.body());
        assertTrue(m.find(),"Token CSRF renderizado");return m.group(1);
    }
    void redireccion(HttpResponse<String> r,String destino) {
        assertEquals(302,r.statusCode());assertTrue(r.headers().firstValue("location").orElseThrow().endsWith(destino));
    }
    HttpClient login(Usuario u) throws Exception {
        var c=cliente();var pagina=get(c,"/login");assertEquals(200,pagina.statusCode());
        redireccion(post(c,"/login",Map.of("username",u.getCorreo(),"password",clave),csrf(pagina)),"/");
        return c;
    }
    @Test void autenticacionPermisosBloqueoYRevocacionPorHttpReal() throws Exception {
        try {
            Map<Rol,Usuario> cuentas=new EnumMap<>(Rol.class);
            Map<Rol,HttpClient> sesiones=new EnumMap<>(Rol.class);
            for(var rol:Rol.values()) {
                var u=new Usuario();String id=UUID.randomUUID().toString().substring(0,12);
                u.setCodigo("HTTP-"+id);u.setNombre("Fixture HTTP "+rol);u.setCorreo(id+"@ejemplo.test");
                u.setRol(rol);u.setActivo(true);u.setDebeCambiarPassword(false);u.setPassword(encoder.encode(clave));
                u=usuarios.saveAndFlush(u);fixtures.add(u);cuentas.put(rol,u);
                var c=login(u);sesiones.put(rol,c);assertEquals(200,get(c,"/perfil").statusCode());
                assertEquals(rol==Rol.ADMINISTRADOR?200:403,get(c,"/usuarios").statusCode());
                String propia=switch(rol){case ADMINISTRADOR->"/movimientos";case RECEPCION->"/clientes/nuevo";case ENTRENADOR->"/mis-clientes";case CLIENTE->"/mis-rutinas";};
                assertEquals(200,get(c,propia).statusCode());evidencia.add(rol+": login 302, perfil y funcion propia 200, /usuarios segun rol");
            }
            var u=cuentas.get(Rol.CLIENTE);var c=cliente();
            for(int i=1;i<=3;i++) {
                var pagina=get(c,"/login");redireccion(post(c,"/login",Map.of("username",u.getCorreo(),"password","Incorrecta2026!"),csrf(pagina)),"/login?error");
                var actual=usuarios.findById(u.getId()).orElseThrow();assertEquals(i,actual.getIntentosFallidos());
                if(i<3)assertNull(actual.getBloqueadoHasta());else assertNotNull(actual.getBloqueadoHasta());
            }
            evidencia.add("RF03 HTTP: fallos 1-2 sin bloqueo; tercero bloquea, contador persistido 3");
            redireccion(post(c,"/login",Map.of("username",u.getCorreo(),"password",clave),csrf(get(c,"/login"))),"/login?error");
            evidencia.add("RF03 HTTP: clave correcta durante bloqueo denegada");
            u=usuarios.findById(u.getId()).orElseThrow();u.setBloqueadoHasta(LocalDateTime.now().minusSeconds(1));usuarios.saveAndFlush(u);
            c=login(u);assertEquals(200,get(c,"/perfil").statusCode());assertEquals(0,usuarios.findById(u.getId()).orElseThrow().getIntentosFallidos());
            evidencia.add("RF03 HTTP: vencimiento simulado mediante fecha pasada, login valido y contador 0; no espera real de 5 minutos");
            var admin=sesiones.get(Rol.ADMINISTRADOR);var pantalla=get(admin,"/usuarios");
            redireccion(post(admin,"/usuarios/"+u.getId()+"/estado",Map.of("activo","false"),csrf(pantalla)),"/usuarios?aviso=desactivado");
            redireccion(get(c,"/perfil"),"/login?error");
            redireccion(post(c,"/login",Map.of("username",u.getCorreo(),"password",clave),csrf(get(c,"/login"))),"/login?error");
            evidencia.add("HTTP: Administrador desactiva Cliente; siguiente acceso de sesion anterior revocado y nuevo login denegado");
            var sinCsrf=cliente();assertEquals(403,post(sinCsrf,"/login",Map.of("username",u.getCorreo(),"password",clave),null).statusCode());
            evidencia.add("HTTP: POST login sin CSRF devuelve 403");
        } finally {
            // Conserva evidencia sintética sin borrar filas ni tocar registros ajenos.
            for(var fixture:fixtures)usuarios.findById(fixture.getId()).ifPresent(u->{u.setActivo(false);usuarios.saveAndFlush(u);});
            var carpeta=Path.of("docs/etapa2");Files.createDirectories(carpeta);
            int intento=1;
            while(Files.exists(carpeta.resolve("http_real-"+intento+".txt")))intento++;
            Files.write(carpeta.resolve("http_real-"+intento+".txt"),evidencia,StandardCharsets.UTF_8);
        }
    }
}
