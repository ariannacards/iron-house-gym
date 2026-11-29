package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.soporte.BajasDatosPrueba;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

/** Ensayo por sockets HTTP con Tomcat, cookies, formulario y CSRF reales; no navegador. */
@Tag("database") @ActiveProfiles("test") @SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class BajasHttpTest {
    @LocalServerPort int puerto; @Autowired UsuarioRepository usuarios; @Autowired MembresiaRepository membresias;
    @Autowired TipoMembresiaCatalogoRepository tipos; @Autowired PasswordEncoder encoder; @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;
    BajasDatosPrueba datos;final List<String> evidencia=new ArrayList<>();
    HttpClient cliente(){return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(5)).build();}
    HttpResponse<String> get(HttpClient c,String ruta)throws Exception{return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10)).GET().build(),HttpResponse.BodyHandlers.ofString());}
    String csrf(HttpClient c)throws Exception{var html=get(c,"/login");assertEquals(200,html.statusCode());var m=Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(html.body());assertTrue(m.find());return m.group(1);}
    HttpResponse<String> post(HttpClient c,String ruta,Map<String,String> valores,boolean token)throws Exception {
        var campos=new LinkedHashMap<>(valores);if(token)campos.put("_csrf",csrf(c));
        String body=campos.entrySet().stream().map(e->URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&"));
        return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
    void redireccion(HttpResponse<String> response){assertEquals(302,response.statusCode());assertTrue(response.headers().firstValue("location").orElseThrow().endsWith("/solicitudes-baja"));}
    HttpClient login(Usuario u)throws Exception {
        var c=cliente();var response=post(c,"/login",Map.of("username",u.getCorreo(),"password",BajasDatosPrueba.CLAVE),true);
        assertEquals(302,response.statusCode());assertEquals(200,get(c,"/perfil").statusCode());return c;
    }
    String estadoSolicitud(long id){return jdbc.queryForObject("select estado from solicitudes_baja where id=?",String.class,id);}
    String estadoMembresia(long id){return jdbc.queryForObject("select estado from membresias where id=?",String.class,id);}
    @Test void CP01_CP04_CP05_CP06_CP07_CP08_CP11_CP12_flujoRealPorHttpYSQl()throws Exception {
        try {
            datos=new TransactionTemplate(transactionManager).execute(s->BajasDatosPrueba.crear(usuarios,membresias,tipos,encoder));
            var admin=login(datos.administrador());var recepcion=login(datos.recepcion());var entrenador=login(datos.entrenador());var cliente=login(datos.cliente());
            assertEquals(200,get(recepcion,"/solicitudes-baja/nueva").statusCode());
            var registro=new LinkedHashMap<>(Map.of("clienteId",datos.cliente().getId().toString(),"membresiaId",datos.membresia().getId().toString(),"motivo","Cambio de horario"));
            var invalido=new LinkedHashMap<>(registro);invalido.put("motivo","");assertEquals(200,post(recepcion,"/solicitudes-baja/nueva",invalido,true).statusCode());
            assertEquals(0L,jdbc.queryForObject("select count(*) from solicitudes_baja where membresia_id=?",Long.class,datos.membresia().getId()));evidencia.add("CP02: HTTP 200 con error por motivo vacio, cero solicitudes creadas");
            redireccion(post(recepcion,"/solicitudes-baja/nueva",registro,true));
            long id=jdbc.queryForObject("select id from solicitudes_baja where membresia_id=?",Long.class,datos.membresia().getId());
            String codigo=jdbc.queryForObject("select codigo from solicitudes_baja where id=?",String.class,id);
            assertEquals("PENDIENTE",estadoSolicitud(id));assertEquals("VIGENTE",estadoMembresia(datos.membresia().getId()));evidencia.add("CP01: registro HTTP 302; SQL PENDIENTE/VIGENTE, solicitud "+codigo);
            assertEquals(200,post(recepcion,"/solicitudes-baja/nueva",registro,true).statusCode());assertEquals(1L,jdbc.queryForObject("select count(*) from solicitudes_baja where membresia_id=?",Long.class,datos.membresia().getId()));evidencia.add("CP03: duplicado muestra error y mantiene una sola solicitud");
            for(var c:List.of(recepcion,admin)){assertEquals(200,get(c,"/solicitudes-baja").statusCode());assertEquals(200,get(c,"/solicitudes-baja/"+id).statusCode());}
            assertEquals("PENDIENTE",estadoSolicitud(id));assertEquals("VIGENTE",estadoMembresia(datos.membresia().getId()));evidencia.add("Consulta Recepcion/Administrador HTTP 200 sin cambio de estados");
            for(var c:List.of(recepcion,entrenador,cliente))assertEquals(403,post(c,"/solicitudes-baja/"+id+"/aprobar",Map.of(),true).statusCode());evidencia.add("CP05/CP06: aprobacion por Recepcion, Entrenador y Cliente HTTP 403");
            for(var c:List.of(entrenador,cliente))assertEquals(403,get(c,"/solicitudes-baja/"+id).statusCode());
            for(String ruta:List.of("decision","rechazar"))assertEquals(403,post(admin,"/solicitudes-baja/"+id+"/"+ruta,Map.of("decision","RECHAZAR"),true).statusCode());
            assertEquals("PENDIENTE",estadoSolicitud(id));evidencia.add("CP12: rutas antiguas decision/rechazar HTTP 403, estado intacto");
            assertEquals(403,post(admin,"/solicitudes-baja/"+id+"/aprobar",Map.of(),false).statusCode());evidencia.add("CSRF: aprobar sin token HTTP 403");
            var pagina=get(admin,"/solicitudes-baja/"+id);assertTrue(pagina.body().contains("data-confirm-title=\"Aprobar solicitud de baja\""));assertTrue(pagina.body().contains("data-confirm-message="));assertTrue(pagina.body().contains("data-confirm-control"));assertFalse(pagina.body().contains("RECHAZAR"));assertFalse(pagina.body().contains(">Rechazar<"));
            redireccion(post(admin,"/solicitudes-baja/"+id+"/aprobar",Map.of("membresiaId",datos.otraMembresia().getId().toString()),true));
            assertEquals("APROBADA",estadoSolicitud(id));assertEquals("DADA_DE_BAJA",estadoMembresia(datos.membresia().getId()));assertEquals("VIGENTE",estadoMembresia(datos.otraMembresia().getId()));
            assertEquals(datos.administrador().getId(),jdbc.queryForObject("select decidida_por from solicitudes_baja where id=?",Long.class,id));assertNotNull(jdbc.queryForObject("select fecha_decision from solicitudes_baja where id=?",java.sql.Date.class,id));
            var listadoTrasAprobar=get(admin,"/solicitudes-baja");assertEquals(200,listadoTrasAprobar.statusCode());assertTrue(listadoTrasAprobar.body().contains("Solicitud aprobada"));
            evidencia.add("CP04/CP10: HTTP 302 y GET de destino 200, SQL APROBADA/DADA_DE_BAJA; otra membresia VIGENTE; administrador y fecha persistidos");
            assertEquals(1L,jdbc.queryForObject("select count(*) from movimientos where actor=? and accion='BAJA_APROBADA' and detalle like ?",Long.class,datos.administrador().getCorreo(),"Solicitud "+codigo+";%"));evidencia.add("CP11: exactamente una auditoria BAJA_APROBADA con administrador validado y solicitud asociada");
            redireccion(post(admin,"/solicitudes-baja/"+id+"/aprobar",Map.of(),true));assertTrue(get(admin,"/solicitudes-baja").body().contains("ya fue aprobada"));
            assertEquals(1L,jdbc.queryForObject("select count(*) from movimientos where accion='BAJA_APROBADA' and detalle like ?",Long.class,"Solicitud "+codigo+";%"));evidencia.add("CP07: repetir devuelve mensaje de error y no duplica auditoria");
            redireccion(post(admin,"/solicitudes-baja/9223372036854775806/aprobar",Map.of(),true));assertTrue(get(admin,"/solicitudes-baja").body().contains("No se encontr"));evidencia.add("CP08: solicitud inexistente informa error sin cambios");
            assertFalse(get(admin,"/solicitudes-baja/"+id).body().contains("Aprobar solicitud</button>"));
            assertEquals(200,get(recepcion,"/membresias").statusCode());assertEquals("DADA_DE_BAJA",estadoMembresia(datos.membresia().getId()));
            evidencia.add("GET posterior conserva DADA_DE_BAJA; boton Aprobar ausente en aprobada");
        } finally {
            if(datos!=null)for(var u:datos.actores())usuarios.findById(u.getId()).ifPresent(actor->{actor.setActivo(false);usuarios.saveAndFlush(actor);});
            var carpeta=Path.of("docs/etapa3");Files.createDirectories(carpeta);int n=1;while(Files.exists(carpeta.resolve("http_real-"+n+".txt")))n++;
            Files.write(carpeta.resolve("http_real-"+n+".txt"),evidencia,StandardCharsets.UTF_8);
        }
    }
}
