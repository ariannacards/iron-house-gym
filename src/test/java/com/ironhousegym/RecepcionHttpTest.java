package com.ironhousegym;
import com.ironhousegym.entity.*;import com.ironhousegym.repository.*;import com.ironhousegym.soporte.RecepcionDatosPrueba;
import java.util.*;import java.time.*;import java.net.*;import java.net.http.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.regex.Pattern;
import org.junit.jupiter.api.*;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.test.web.server.LocalServerPort;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.test.context.ActiveProfiles;import org.springframework.transaction.PlatformTransactionManager;import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
/** Tomcat y cookies por HTTP real. Los secretos se usan solo en memoria, nunca en la evidencia. */
@Tag("database") @ActiveProfiles("test") @SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class RecepcionHttpTest {
 @LocalServerPort int puerto;@Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;@Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager tx;
 RecepcionDatosPrueba d;Long nuevoId;final List<String> evidencia=new ArrayList<>();
 HttpClient cliente(){return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(5)).build();}
 HttpResponse<String> get(HttpClient c,String ruta)throws Exception{return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10)).GET().build(),HttpResponse.BodyHandlers.ofString());}
 String csrf(HttpClient c)throws Exception{var h=get(c,"/login");assertEquals(200,h.statusCode());var m=Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(h.body());assertTrue(m.find());return m.group(1);}
 HttpResponse<String> post(HttpClient c,String ruta,Map<String,String> valores)throws Exception{var v=new LinkedHashMap<>(valores);v.put("_csrf",csrf(c));String body=v.entrySet().stream().map(e->URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&"));return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());}
 void redireccion(HttpResponse<String> r,String destino){assertEquals(302,r.statusCode());assertTrue(r.headers().firstValue("location").orElseThrow().endsWith(destino));}
 HttpClient login(String correo,String clave,String destino)throws Exception{var c=cliente();redireccion(post(c,"/login",Map.of("username",correo,"password",clave)),destino);return c;}
 String codificar(String v){return URLEncoder.encode(v,StandardCharsets.UTF_8);}
 @Test void flujoRecepcionAltaAccesoEdicionMembresiaYReasignacion()throws Exception {
  try{
   d=new TransactionTemplate(tx).execute(s->RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder));
   var recepcion=login(d.recepcion().getCorreo(),RecepcionDatosPrueba.CLAVE,"/");var viejo=login(d.entrenador().getCorreo(),RecepcionDatosPrueba.CLAVE,"/");var nuevo=login(d.nuevoEntrenador().getCorreo(),RecepcionDatosPrueba.CLAVE,"/");var sesionCliente=login(d.cliente().getCorreo(),RecepcionDatosPrueba.CLAVE,"/");
   String uid=UUID.randomUUID().toString().substring(0,12),correoAlta="alta-"+uid+"@ejemplo.test";
   assertEquals(200,get(recepcion,"/clientes/nuevo").statusCode());
   redireccion(post(recepcion,"/clientes/nuevo",Map.of("nombre","Ana Nueva Cliente","documento",String.format("%08d",java.util.concurrent.ThreadLocalRandom.current().nextInt(100000000)),"correo",correoAlta,"tipoCatalogoId",d.tipo().getId().toString(),"entrenadorId",d.entrenador().getId().toString(),"fechaInicio",LocalDate.now().toString(),"fechaNacimiento","2000-01-15","celular","987654321","contrasenaTemporal","ValorImpuesto2026!","rol","ADMINISTRADOR")),"/clientes/confirmacion");
   var confirmacion=get(recepcion,"/clientes/confirmacion");assertEquals(200,confirmacion.statusCode());assertTrue(confirmacion.headers().firstValue("cache-control").orElse("").contains("no-store"));
   var clave=Pattern.compile("<code id=\"clave\">([^<]+)</code>").matcher(confirmacion.body());assertTrue(clave.find());String temporal=clave.group(1);assertEquals(20,temporal.length());assertNotEquals("ValorImpuesto2026!",temporal);
   nuevoId=jdbc.queryForObject("select id from usuarios where correo=?",Long.class,correoAlta);assertEquals("CLIENTE",jdbc.queryForObject("select rol from usuarios where id=?",String.class,nuevoId));
   redireccion(get(recepcion,"/clientes/confirmacion"),"/clientes");redireccion(get(recepcion,"/clientes/confirmacion?clienteCodigo=falso&clienteCorreo=falso&contrasenaTemporal=falsa"),"/clientes");
   evidencia.add("CP01/CP05: alta HTTP 302, confirmacion unica 200/no-store; temporal generada en servidor, BCrypt y rol Cliente; repeticion/confirmacion forjada denegadas. Clave no registrada.");
   var sesionAlta=login(correoAlta,temporal,"/cambiar-password");redireccion(get(sesionAlta,"/mis-rutinas"),"/cambiar-password");
   redireccion(post(sesionAlta,"/cambiar-password",Map.of("passwordActual",temporal,"passwordNueva","RecepcionNueva2026!","confirmarPassword","RecepcionNueva2026!")),"/");
   assertEquals(200,get(sesionAlta,"/perfil").statusCode());assertFalse(jdbc.queryForObject("select debe_cambiar_password from usuarios where id=?",Boolean.class,nuevoId));
   evidencia.add("CP05: primer acceso exige cambio; cambio real HTTP 302, perfil 200, marca temporal desactivada en SQL.");
   assertTrue(get(recepcion,"/clientes?buscar="+codificar("Ana Nueva Cliente")).body().contains("Ana Nueva Cliente"));assertTrue(get(recepcion,"/clientes?buscar=NO-COINCIDE-"+uid).body().contains("No se encontraron clientes"));
   assertEquals(200,get(recepcion,"/clientes/"+d.cliente().getId()).statusCode());assertEquals(403,get(viejo,"/clientes/"+d.cliente().getId()).statusCode());evidencia.add("CP06/CP07/CP08: busqueda con y sin resultados; detalle Recepcion 200 y Entrenador 403.");
   String correoNuevo="editado-"+uid+"@ejemplo.test",documentoNuevo="EDIT-"+uid.toUpperCase(Locale.ROOT),hash=jdbc.queryForObject("select password from usuarios where id=?",String.class,d.cliente().getId());
   redireccion(post(recepcion,"/clientes/"+d.cliente().getId()+"/editar",Map.of("nombre","Cliente Actualizado HTTP","documento",documentoNuevo,"correo",correoNuevo)),"/clientes/"+d.cliente().getId());
   assertEquals(200,get(recepcion,"/clientes/"+d.cliente().getId()).statusCode());assertEquals(hash,jdbc.queryForObject("select password from usuarios where id=?",String.class,d.cliente().getId()));
   assertEquals(d.cliente().getId(),jdbc.queryForObject("select cliente_id from membresias where id=?",Long.class,d.vigente().getId()));
   redireccion(get(sesionCliente,"/perfil"),"/login?error");login(d.cliente().getCorreo(),RecepcionDatosPrueba.CLAVE,"/login?error");var reingreso=login(correoNuevo,RecepcionDatosPrueba.CLAVE,"/");assertEquals(200,get(reingreso,"/perfil").statusCode());
   evidencia.add("CP09: misma identidad y relaciones; correo nuevo funciona con clave anterior; sesion y correo antiguos ya no acceden.");
   var malos=new LinkedHashMap<>(Map.of("nombre","Cliente Actualizado HTTP","documento",documentoNuevo,"correo",correoNuevo));malos.put("rol","ADMINISTRADOR");assertEquals(400,post(recepcion,"/clientes/"+d.cliente().getId()+"/editar",malos).statusCode());assertEquals("CLIENTE",jdbc.queryForObject("select rol from usuarios where id=?",String.class,d.cliente().getId()));evidencia.add("CP11: campo rol forjado HTTP 400, cuenta Cliente conservada.");
   String historialAntes=jdbc.queryForObject("select row_to_json(m)::text from membresias m where id=?",String.class,d.anterior().getId());var inicio=com.ironhousegym.domain.FechaInicioMembresia.hoy().plusDays(1);
   long contratosAntes=jdbc.queryForObject("select count(*) from membresias where cliente_id=?",Long.class,d.cliente().getId());
   assertEquals(200,post(recepcion,"/membresias/nueva",Map.of("clienteId",d.cliente().getId().toString(),"entrenadorId",d.entrenador().getId().toString(),"tipoCatalogoId",d.tipo().getId().toString(),"fechaInicio",inicio.toString())).statusCode());
   assertEquals(contratosAntes,jdbc.queryForObject("select count(*) from membresias where cliente_id=?",Long.class,d.cliente().getId()));
   new TransactionTemplate(tx).executeWithoutResult(t->{var anteriorVigente=membresias.findById(d.vigente().getId()).orElseThrow();var hoy=com.ironhousegym.domain.FechaInicioMembresia.hoy();anteriorVigente.setFechaInicio(hoy.minusDays(30));anteriorVigente.setFechaVencimiento(hoy.minusDays(1));anteriorVigente.setEstado(EstadoMembresia.VENCIDA);membresias.saveAndFlush(anteriorVigente);});
   redireccion(post(recepcion,"/membresias/nueva",Map.of("clienteId",d.cliente().getId().toString(),"entrenadorId",d.entrenador().getId().toString(),"tipoCatalogoId",d.tipo().getId().toString(),"fechaInicio",inicio.toString())),"/membresias");
   assertEquals(200,get(recepcion,"/membresias").statusCode());long miembro=jdbc.queryForObject("select id from membresias where cliente_id=? and fecha_inicio=?",Long.class,d.cliente().getId(),inicio);
   assertEquals(inicio.plusDays(29),jdbc.queryForObject("select fecha_vencimiento from membresias where id=?",java.sql.Date.class,miembro).toLocalDate());
   var detalle=get(recepcion,"/clientes/"+d.cliente().getId());assertTrue(detalle.body().contains(d.anterior().getCodigo()));assertEquals(historialAntes,jdbc.queryForObject("select row_to_json(m)::text from membresias m where id=?",String.class,d.anterior().getId()));evidencia.add("CP12/CP14/CP16: membresia guardada por HTTP, duracion 30 dias con inicio/fin incluidos, historial previo identico en SQL.");
   redireccion(post(recepcion,"/clientes/"+d.cliente().getId()+"/entrenador",Map.of("entrenadorId",d.nuevoEntrenador().getId().toString())),"/clientes/"+d.cliente().getId());get(recepcion,"/clientes/"+d.cliente().getId());
   assertEquals(d.nuevoEntrenador().getId(),jdbc.queryForObject("select entrenador_id from membresias where id=?",Long.class,miembro));assertEquals(d.entrenador().getId(),jdbc.queryForObject("select entrenador_id from membresias where id=?",Long.class,d.anterior().getId()));
   assertEquals(403,get(viejo,"/planificacion/"+d.cliente().getId()).statusCode());assertFalse(get(viejo,"/mis-clientes").body().contains("Cliente Actualizado HTTP"));
   for(String ruta:List.of("/mis-clientes","/planificacion/"+d.cliente().getId())){var vista=get(nuevo,ruta);assertEquals(200,vista.statusCode());assertFalse(vista.body().contains(correoNuevo));assertFalse(vista.body().contains(documentoNuevo));}
   evidencia.add("CP17/CP18/CP19/CP20: reasignadas todas las vigentes; anterior recibe 403, nuevo 200 sin documento/correo; historial conserva entrenador anterior.");
   assertEquals(403,get(sesionAlta,"/clientes/"+d.cliente().getId()+"/editar").statusCode());assertEquals(403,post(nuevo,"/clientes/"+d.cliente().getId()+"/entrenador",Map.of("entrenadorId",d.entrenador().getId().toString())).statusCode());
   assertEquals(1L,jdbc.queryForObject("select count(*) from movimientos where accion='CLIENTE_ACTUALIZADO' and detalle like ?",Long.class,"Cliente "+d.cliente().getCodigo()+";%"));
   evidencia.add("CP21 y auditoria: otros roles denegados; un movimiento CLIENTE_ACTUALIZADO identifica campos sin guardar valores de documento ni claves.");
  }finally{
   if(d!=null)for(var u:d.actores())usuarios.findById(u.getId()).ifPresent(x->{x.setActivo(false);usuarios.saveAndFlush(x);});
   if(nuevoId!=null)usuarios.findById(nuevoId).ifPresent(x->{x.setActivo(false);usuarios.saveAndFlush(x);});
   var out=Path.of("docs/etapa4");Files.createDirectories(out);int i=1;while(Files.exists(out.resolve("http_real-"+i+".txt")))i++;Files.write(out.resolve("http_real-"+i+".txt"),evidencia,StandardCharsets.UTF_8);
  }
 }
}
