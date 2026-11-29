package com.ironhousegym;
import com.ironhousegym.entity.*;import com.ironhousegym.repository.*;import com.ironhousegym.soporte.RecepcionDatosPrueba;
import java.net.*;import java.net.http.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.time.Duration;import java.util.*;import java.util.regex.Pattern;
import org.junit.jupiter.api.*;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.test.context.ActiveProfiles;import org.springframework.transaction.PlatformTransactionManager;import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

/** Tomcat, formularios, cookies, CSRF y SQL reales. No automatiza un navegador. */
@Tag("database") @ActiveProfiles("test") @SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class EntrenadorHttpTest {
 @LocalServerPort int puerto;@Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;@Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager tx;
 RecepcionDatosPrueba d;final List<String> evidencia=new ArrayList<>();Long rutinaId,evaluacionId,catalogoId;
 HttpClient cliente(){return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(5)).build();}
 HttpResponse<String> get(HttpClient c,String ruta)throws Exception{return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10)).GET().build(),HttpResponse.BodyHandlers.ofString());}
 String csrf(HttpClient c)throws Exception{var html=get(c,"/login");assertEquals(200,html.statusCode());var m=Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(html.body());assertTrue(m.find());return m.group(1);}
 HttpResponse<String> post(HttpClient c,String ruta,Map<String,String> valores,boolean conCsrf)throws Exception{var p=new LinkedHashMap<>(valores);if(conCsrf)p.put("_csrf",csrf(c));String body=p.entrySet().stream().map(e->URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&"));return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(10)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());}
 void redirect(HttpResponse<String> r,String destino){assertEquals(302,r.statusCode());assertTrue(r.headers().firstValue("location").orElseThrow().endsWith(destino));}
 HttpClient login(Usuario u)throws Exception{var c=cliente();redirect(post(c,"/login",Map.of("username",u.getCorreo(),"password",RecepcionDatosPrueba.CLAVE),true),"/");return c;}
 Map<String,String> formulario(String titulo){var p=new LinkedHashMap<String,String>();p.put("titulo",titulo);p.put("evaluacionId",evaluacionId.toString());p.put("programa","BUILD");p.put("publicar","false");p.put("sesiones[0].nombre","Sesión de fuerza");prescripcion(p,0,3);return p;}
 void prescripcion(Map<String,String> p,int dia,int series){String prefijo="sesiones["+dia+"].ejercicios[0].";p.put(prefijo+"catalogoId",catalogoId.toString());p.put(prefijo+"series",String.valueOf(series));p.put(prefijo+"repeticiones","12");p.put(prefijo+"descansoSegundos","60");p.put(prefijo+"instrucciones","Mantener técnica controlada");}
 String estado(Long id){return jdbc.queryForObject("select estado from gym_rutinas where id=?",String.class,id);}
 @Test void flujoCompletoEntrenadorConPublicacionYCliente()throws Exception {
  try{
   d=new TransactionTemplate(tx).execute(s->RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder));
   var entrenador=login(d.entrenador());var otroEntrenador=login(d.nuevoEntrenador());var cliente=login(d.cliente());var clienteAjeno=login(d.otroCliente());var recepcion=login(d.recepcion());
   var asignados=get(entrenador,"/mis-clientes");assertEquals(200,asignados.statusCode());assertTrue(asignados.body().contains(d.cliente().getNombre()));assertFalse(asignados.body().contains(d.cliente().getCorreo()));assertFalse(asignados.body().contains(d.cliente().getDocumento()));
   assertEquals(403,get(entrenador,"/planificacion/"+d.otroCliente().getId()).statusCode());evidencia.add("CP01/CP02: Mis clientes 200 sin correo/documento, URL de cliente ajeno 403.");
   String nombre="Press banca "+UUID.randomUUID();var ejercicio=Map.of("nombre",nombre,"descripcion","Ejercicio general de fuerza","instrucciones","Movimiento controlado sin impulso");
   assertEquals(200,get(entrenador,"/ejercicios-catalogo?buscar=NO-EXISTE").statusCode());redirect(post(entrenador,"/ejercicios-catalogo/nuevo",ejercicio,true),"/ejercicios-catalogo");get(entrenador,"/ejercicios-catalogo");
   catalogoId=jdbc.queryForObject("select id from gym_catalogo_ejercicios where nombre=?",Long.class,nombre);
   assertTrue(get(otroEntrenador,"/ejercicios-catalogo").body().contains(nombre));
   var duplicado=new LinkedHashMap<>(ejercicio);duplicado.put("nombre","  "+nombre.toUpperCase(Locale.ROOT)+"  ");assertEquals(200,post(entrenador,"/ejercicios-catalogo/nuevo",duplicado,true).statusCode());
   assertEquals(403,get(cliente,"/ejercicios-catalogo").statusCode());assertEquals(403,post(entrenador,"/ejercicios-catalogo/nuevo",ejercicio,false).statusCode());evidencia.add("CP09/CP11/CP12/CP22: catálogo creado, compartido con otro entrenador, duplicado impedido; Cliente y petición sin CSRF 403.");
   var evaluacion=new LinkedHashMap<>(Map.of("objetivos","Mejorar fuerza y técnica","experiencia","Principiante","observaciones","Progresión gradual"));
   var incompleta=new LinkedHashMap<>(evaluacion);incompleta.put("objetivos","");assertEquals(200,post(entrenador,"/planificacion/"+d.cliente().getId()+"/evaluacion",incompleta,true).statusCode());
   assertEquals(0L,jdbc.queryForObject("select count(*) from gym_evaluaciones where cliente_id=?",Long.class,d.cliente().getId()));
   redirect(post(entrenador,"/planificacion/"+d.cliente().getId()+"/evaluacion",evaluacion,true),"/planificacion/"+d.cliente().getId());
   var plan=get(entrenador,"/planificacion/"+d.cliente().getId());assertEquals(200,plan.statusCode());var inicioAsistente=get(entrenador,"/planificacion/"+d.cliente().getId()+"/asistente");assertEquals(302,inicioAsistente.statusCode());
   String paso1=java.net.URI.create(inicioAsistente.headers().firstValue("location").orElseThrow()).getRawPath(),paso2=paso1.replace("/paso/1","/paso/2");
   redirect(post(entrenador,paso1,Map.of("titulo","Plan de prueba HTTP","objetivo","Mejorar fuerza","accion","continuar"),true),paso2);
   var seleccionPrograma=get(entrenador,paso2);assertEquals(200,seleccionPrograma.statusCode());
   for(String programa:List.of("BUILD","BALANCE","BURN","BREATHE"))assertTrue(seleccionPrograma.body().contains("value=\""+programa+"\""));
   evaluacionId=jdbc.queryForObject("select id from gym_evaluaciones where cliente_id=?",Long.class,d.cliente().getId());evidencia.add("CP04/CP05/CP07: evaluación propia estructurada en SQL; objetivos vacíos no crean fila; cuatro programas disponibles.");
   var invalido=formulario("Programa inválido HTTP");invalido.put("programa","Inventado");assertEquals(200,post(entrenador,"/planificacion/"+d.cliente().getId()+"/rutinas",invalido,true).statusCode());
   var directo=formulario("Publicación directa HTTP");directo.put("publicar","true");assertEquals(200,post(entrenador,"/planificacion/"+d.cliente().getId()+"/rutinas",directo,true).statusCode());
   assertEquals(0L,jdbc.queryForObject("select count(*) from gym_rutinas where cliente_id=?",Long.class,d.cliente().getId()));evidencia.add("CP08/CP13: programa arbitrario y creación directamente Publicada rechazados sin filas de rutina.");
   String titulo="Rutina HTTP "+UUID.randomUUID();var datos=formulario(titulo);
   redirect(post(entrenador,"/planificacion/"+d.cliente().getId()+"/rutinas",datos,true),"/rutinas");get(entrenador,"/rutinas");
   rutinaId=jdbc.queryForObject("select id from gym_rutinas where cliente_id=? and titulo=?",Long.class,d.cliente().getId(),titulo);assertEquals("BORRADOR",estado(rutinaId));
   assertEquals(403,get(cliente,"/mis-rutinas/"+rutinaId).statusCode());assertFalse(get(cliente,"/mis-rutinas").body().contains(titulo));evidencia.add("CP13/CP20: rutina guardada en BORRADOR; Cliente no accede al detalle ni la ve publicada.");
   redirect(get(entrenador,"/planificacion/"+d.cliente().getId()+"?rutinaId="+rutinaId),"/planificacion/"+d.cliente().getId()+"/asistente?rutinaId="+rutinaId);
   datos.put("id",rutinaId.toString());datos.put("sesiones[1].nombre","Sesión complementaria");prescripcion(datos,0,4);prescripcion(datos,1,2);
   redirect(post(entrenador,"/planificacion/"+d.cliente().getId()+"/rutinas",datos,true),"/rutinas");get(entrenador,"/rutinas");
   assertEquals(2,jdbc.queryForObject("select estructura_version from gym_rutinas where id=?",Integer.class,rutinaId));
   assertEquals(3L,jdbc.queryForObject("select count(*) from gym_sesiones_planificadas where rutina_id=?",Long.class,rutinaId));evidencia.add("CP15/CP16/CP24: edición crea versión 2 con dos sesiones; sesión y prescripción de versión 1 conservadas.");
   var numero=formulario("Valor inválido HTTP");numero.put("sesiones[0].ejercicios[0].series","0");assertEquals(200,post(entrenador,"/planificacion/"+d.cliente().getId()+"/rutinas",numero,true).statusCode());
   var borrador=new LinkedHashMap<String,String>();borrador.put("titulo","Incompleta HTTP");borrador.put("evaluacionId",evaluacionId.toString());borrador.put("programa","BALANCE");borrador.put("publicar","false");
   redirect(post(entrenador,"/planificacion/"+d.cliente().getId()+"/rutinas",borrador,true),"/rutinas");get(entrenador,"/rutinas");long idIncompleta=jdbc.queryForObject("select id from gym_rutinas where cliente_id=? and titulo='Incompleta HTTP'",Long.class,d.cliente().getId());
   redirect(post(entrenador,"/rutinas/"+idIncompleta+"/publicar",Map.of("confirmar","true"),true),"/rutinas");get(entrenador,"/rutinas");assertEquals("BORRADOR",estado(idIncompleta));evidencia.add("CP17/CP19: series cero rechazadas; rutina sin sesiones permanece BORRADOR tras intento de publicación.");
   assertEquals(403,post(recepcion,"/rutinas/"+rutinaId+"/publicar",Map.of("confirmar","true"),true).statusCode());assertEquals(403,post(otroEntrenador,"/rutinas/"+rutinaId+"/publicar",Map.of("confirmar","true"),true).statusCode());
   redirect(post(entrenador,"/rutinas/"+rutinaId+"/publicar",Map.of("confirmar","true"),true),"/rutinas");get(entrenador,"/rutinas");assertEquals("PUBLICADA",estado(rutinaId));
   var visible=get(cliente,"/mis-rutinas/"+rutinaId);assertEquals(200,visible.statusCode());assertTrue(visible.body().contains("Sesión complementaria"));assertTrue(visible.body().contains("Movimiento controlado sin impulso"));assertEquals(403,get(clienteAjeno,"/mis-rutinas/"+rutinaId).statusCode());
   assertEquals(1L,jdbc.queryForObject("select count(*) from movimientos where accion='RUTINA_PUBLICADA' and detalle like ?",Long.class,"Rutina #"+rutinaId+";%"));evidencia.add("CP18/CP21/CP22: Publicada por propietario; Cliente propio 200 con sesiones e instrucciones; ajenos 403 y una sola auditoría.");
   datos.put("titulo","Cambio no autorizado");assertEquals(200,post(entrenador,"/planificacion/"+d.cliente().getId()+"/rutinas",datos,true).statusCode());assertEquals(titulo,jdbc.queryForObject("select titulo from gym_rutinas where id=?",String.class,rutinaId));
   String original=jdbc.queryForObject("select row_to_json(e)::text from gym_evaluaciones e where id=?",String.class,evaluacionId);evaluacion.put("id",evaluacionId.toString());evaluacion.put("objetivos","Mejorar movilidad");
   redirect(post(entrenador,"/planificacion/"+d.cliente().getId()+"/evaluacion",evaluacion,true),"/planificacion/"+d.cliente().getId());get(entrenador,"/planificacion/"+d.cliente().getId());
   assertEquals(original,jdbc.queryForObject("select row_to_json(e)::text from gym_evaluaciones e where id=?",String.class,evaluacionId));assertEquals(evaluacionId,jdbc.queryForObject("select evaluacion_id from gym_rutinas where id=?",Long.class,rutinaId));evidencia.add("RF31/CP24: actualización crea otra evaluación; evaluación original y referencia de rutina publicada conservadas; edición de Publicada impedida.");
   redirect(post(recepcion,"/clientes/"+d.cliente().getId()+"/entrenador",Map.of("entrenadorId",d.nuevoEntrenador().getId().toString()),true),"/clientes/"+d.cliente().getId());get(recepcion,"/clientes/"+d.cliente().getId());
   assertEquals(403,get(entrenador,"/planificacion/"+d.cliente().getId()).statusCode());var nuevaVista=get(otroEntrenador,"/planificacion/"+d.cliente().getId());assertEquals(200,nuevaVista.statusCode());assertTrue(nuevaVista.body().contains("/planificacion/"+d.cliente().getId()+"/evaluacion"));
   var nuevaEvaluacion=get(otroEntrenador,"/planificacion/"+d.cliente().getId()+"/evaluacion");assertEquals(200,nuevaEvaluacion.statusCode());assertTrue(nuevaEvaluacion.body().contains("Mejorar movilidad"));
   assertEquals(403,get(entrenador,"/planificacion/"+d.cliente().getId()+"/evaluacion").statusCode());
   for(var vistaAutorizada:List.of(nuevaVista,nuevaEvaluacion)){assertFalse(vistaAutorizada.body().contains(d.cliente().getCorreo()));assertFalse(vistaAutorizada.body().contains(d.cliente().getDocumento()));}
   assertEquals(200,get(cliente,"/mis-rutinas/"+rutinaId).statusCode());evidencia.add("CP03/CP24: reasignación revoca planificación anterior; nuevo entrenador ve objetivos sin contacto; Cliente conserva consulta de su Publicada.");
   var metadata=new LinkedHashMap<String,Object>();metadata.put("clienteId",d.cliente().getId());metadata.put("rutinaId",rutinaId);metadata.put("evaluacionOriginalId",evaluacionId);metadata.put("catalogoId",catalogoId);metadata.put("estado","PUBLICADA");metadata.put("version",2);metadata.put("programa","BUILD");
   var ruta=Path.of("docs/etapa5/http_flujo_identificadores.properties");var propiedades=new Properties();metadata.forEach((k,v)->propiedades.setProperty(k,String.valueOf(v)));try(var w=Files.newBufferedWriter(ruta,StandardCharsets.UTF_8)){propiedades.store(w,"Solo identificadores de datos sinteticos, sin credenciales ni contactos");}
  }finally{if(d!=null)for(var actor:d.actores())usuarios.findById(actor.getId()).ifPresent(u->{u.setActivo(false);usuarios.saveAndFlush(u);});var carpeta=Path.of("docs/etapa5");Files.createDirectories(carpeta);int n=1;while(Files.exists(carpeta.resolve("http_real-"+n+".txt")))n++;Files.write(carpeta.resolve("http_real-"+n+".txt"),evidencia,StandardCharsets.UTF_8);}
 }
}
