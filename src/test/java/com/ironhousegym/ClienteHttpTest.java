package com.ironhousegym;
import com.ironhousegym.service.*;import com.ironhousegym.soporte.EntrenadorFormularios;import com.ironhousegym.entity.*;import com.ironhousegym.repository.*;import com.ironhousegym.soporte.RecepcionDatosPrueba;
import java.net.*;import java.net.http.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.time.Duration;import java.util.*;import java.util.regex.Pattern;
import org.junit.jupiter.api.*;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.test.context.ActiveProfiles;import org.springframework.transaction.PlatformTransactionManager;import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

/** Tomcat, formularios, cookies, CSRF y SQL reales. No automatiza un navegador. */
@Tag("database") @ActiveProfiles("test") @SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class ClienteHttpTest {
 @LocalServerPort int puerto;@Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;@Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager tx;
 RecepcionDatosPrueba d;final List<String> evidencia=new ArrayList<>();Long rutinaId,evaluacionId,catalogoId;
 HttpClient cliente(){return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(5)).build();}
 HttpResponse<String> get(HttpClient c,String ruta)throws Exception{return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10)).GET().build(),HttpResponse.BodyHandlers.ofString());}
 String csrf(HttpClient c)throws Exception{var html=get(c,"/login");assertEquals(200,html.statusCode());var m=Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(html.body());assertTrue(m.find());return m.group(1);}
 HttpResponse<String> post(HttpClient c,String ruta,Map<String,String> valores,boolean conCsrf)throws Exception{var p=new LinkedHashMap<>(valores);if(conCsrf)p.put("_csrf",csrf(c));String body=p.entrySet().stream().map(e->URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&"));return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());}
 void redirect(HttpResponse<String> r,String destino){assertEquals(302,r.statusCode());assertTrue(r.headers().firstValue("location").orElseThrow().endsWith(destino));}
 HttpClient login(Usuario u)throws Exception{var c=cliente();redirect(post(c,"/login",Map.of("username",u.getCorreo(),"password",RecepcionDatosPrueba.CLAVE),true),"/");return c;}

 @Autowired EvaluacionClienteService evaluaciones;@Autowired CatalogoEjercicioService catalogo;@Autowired PlanificacionRutinaService planes;
 @Test void recorridoClienteConPostgreSQL()throws Exception{
  try{
   d=new TransactionTemplate(tx).execute(t->RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder));
   var ev=evaluaciones.guardar(d.cliente().getId(),EntrenadorFormularios.evaluacion(),d.entrenador().getCorreo());var cat=catalogo.registrar(EntrenadorFormularios.ejercicio(),d.entrenador().getCorreo());
   var r=planes.guardar(d.entrenador(),d.cliente().getId(),EntrenadorFormularios.rutina(ev.getId(),cat.getId()));rutinaId=r.getId();
   var cliente=login(d.cliente());var ajeno=login(d.otroCliente());var entrenador=login(d.entrenador());var recepcion=login(d.recepcion());
   assertEquals(403,get(cliente,"/mis-rutinas/"+rutinaId).statusCode());planes.publicar(d.entrenador(),rutinaId);
   assertEquals(200,get(cliente,"/mis-rutinas/"+rutinaId).statusCode());assertEquals(403,get(ajeno,"/mis-rutinas/"+rutinaId).statusCode());
   long plan=jdbc.queryForObject("select id from gym_sesiones_planificadas where rutina_id=?",Long.class,rutinaId);long ejercicio=jdbc.queryForObject("select id from gym_ejercicios_rutina where rutina_id=?",Long.class,rutinaId);
   var form=get(cliente,"/mis-rutinas/"+rutinaId+"/registrar?sesionPlanId="+plan);assertEquals(200,form.statusCode());assertTrue(form.body().contains("data-field=\"repeticiones\""));assertTrue(form.body().contains("data-plan-ejercicio"));
   var tokenMatcher=Pattern.compile("name=\"tokenRegistro\"[^>]*value=\"([^\"]+)\"").matcher(form.body());assertTrue(tokenMatcher.find());String token=tokenMatcher.group(1);
   var datos=new LinkedHashMap<String,String>();datos.put("fecha",java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")).toString());datos.put("sesionPlanId",Long.toString(plan));datos.put("tokenRegistro",token);datos.put("finalizar","true");datos.put("observaciones","Registro HTTP real");
   for(int i=0;i<2;i++){String pref="series["+i+"].";datos.put(pref+"ejercicioId",Long.toString(ejercicio));datos.put(pref+"numero",Integer.toString(i+1));datos.put(pref+"repeticiones",i==0?"10":"8");datos.put(pref+"peso",i==0?"20.125":"22.500");}
   var invalido=new LinkedHashMap<>(datos);invalido.put("series[0].peso","abc");assertEquals(200,post(cliente,"/mis-rutinas/"+rutinaId+"/registrar",invalido,true).statusCode());
   assertEquals(403,post(cliente,"/mis-rutinas/"+rutinaId+"/registrar",datos,false).statusCode());
   var ejercicioAjeno=new LinkedHashMap<>(datos);ejercicioAjeno.put("series[0].ejercicioId","-1");assertEquals(403,post(cliente,"/mis-rutinas/"+rutinaId+"/registrar",ejercicioAjeno,true).statusCode());
   redirect(post(cliente,"/mis-rutinas/"+rutinaId+"/registrar",datos,true),"/mi-historial");redirect(post(cliente,"/mis-rutinas/"+rutinaId+"/registrar",datos,true),"/mi-historial");
   long sid=jdbc.queryForObject("select id from gym_sesiones where cliente_id=?",Long.class,d.cliente().getId());assertEquals(1L,jdbc.queryForObject("select count(*) from gym_sesiones where cliente_id=?",Long.class,d.cliente().getId()));
   assertEquals(2L,jdbc.queryForObject("select count(*) from gym_resultados_serie where sesion_id=?",Long.class,sid));assertEquals(0,new java.math.BigDecimal("20.125").compareTo(jdbc.queryForObject("select peso from gym_resultados_serie where sesion_id=? and numero=1",java.math.BigDecimal.class,sid)));
   var detalle=get(cliente,"/mi-historial/"+sid);assertEquals(200,detalle.statusCode());assertTrue(detalle.body().contains("20.125"));assertEquals(403,get(ajeno,"/mi-historial/"+sid).statusCode());
   var calendario=get(cliente,"/mi-calendario");assertEquals(200,calendario.statusCode());assertTrue(calendario.body().contains("calendar-count"));assertTrue(calendario.body().contains("/mi-historial/"+sid));assertEquals(200,get(cliente,"/mi-calendario?mes=2024-02").statusCode());
   var progreso=get(cliente,"/mi-progreso");assertEquals(200,progreso.statusCode());assertTrue(java.util.regex.Pattern.compile("22\\.5(?:0*)").matcher(progreso.body()).find());assertEquals(0,new java.math.BigDecimal("22.5").compareTo(jdbc.queryForObject("select peso from gym_resultados_serie where sesion_id=? and numero=2",java.math.BigDecimal.class,sid)));assertEquals(200,get(entrenador,"/seguimiento/"+sid).statusCode());assertEquals(200,get(entrenador,"/seguimiento/progreso/"+d.cliente().getId()).statusCode());
   assertEquals(403,get(recepcion,"/mi-progreso").statusCode());assertEquals(403,get(ajeno,"/seguimiento/"+sid).statusCode());
   for(String estado:List.of("VENCIDA","DADA_DE_BAJA")){jdbc.update("update membresias set estado=? where id=?",estado,d.vigente().getId());assertEquals(200,get(cliente,"/mi-historial/"+sid).statusCode());assertEquals(200,get(cliente,"/mi-calendario").statusCode());assertEquals(200,get(cliente,"/mi-progreso").statusCode());var nuevo=new LinkedHashMap<>(datos);nuevo.put("tokenRegistro",UUID.randomUUID().toString());var denegado=post(cliente,"/mis-rutinas/"+rutinaId+"/registrar",nuevo,true);assertEquals(200,denegado.statusCode());assertTrue(denegado.body().contains("membresía Vigente"));assertEquals(1L,jdbc.queryForObject("select count(*) from gym_sesiones where cliente_id=?",Long.class,d.cliente().getId()));}
   assertEquals(200,get(cliente,"/mi-membresia").statusCode());assertEquals(200,get(cliente,"/perfil").statusCode());
   evidencia.add("CP01-04: Publicada propia 200; Borrador y ajena 403; formulario con prescripción y resultados separados.");
   evidencia.add("CP05-10/14: dos series guardadas; peso SQL exacto 20.125 kg; texto inválido rechazado; ejercicio ajeno y sin CSRF 403; reenvío deja una sola sesión.");
   evidencia.add("CP12-13/16-22: detalle propio, calendario y resumen 200; lectura conservada con VENCIDA y DADA_DE_BAJA; nuevas escrituras impedidas sin filas adicionales.");
   evidencia.add("CP23-25/27: seguimiento autorizado 200, ajenos/otros roles 403; membresía y perfil 200.");
   Path out=Path.of("docs/etapa6");Files.createDirectories(out);Files.write(out.resolve("http_real.txt"),evidencia,StandardCharsets.UTF_8);Files.writeString(out.resolve("http_identificadores.json"),"{\"clienteId\":"+d.cliente().getId()+",\"rutinaId\":"+rutinaId+",\"sesionId\":"+sid+",\"series\":2}",StandardCharsets.UTF_8);
  }finally{if(d!=null)for(var u:d.actores())usuarios.findById(u.getId()).ifPresent(x->{x.setActivo(false);usuarios.saveAndFlush(x);});}
 }
}
