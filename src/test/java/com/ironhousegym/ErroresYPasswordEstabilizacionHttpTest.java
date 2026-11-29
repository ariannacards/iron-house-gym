package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.UsuarioRepository;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("database") @ActiveProfiles("test")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ErroresYPasswordEstabilizacionHttpTest.FalloSoloPruebas.class)
class ErroresYPasswordEstabilizacionHttpTest {
 @RestController static class FalloSoloPruebas {
  @GetMapping("/fallo-exclusivo-del-test") String fallo(){throw new IllegalStateException("SELECT password FROM usuarios; C:/privado; secreto-interno");}
 }
 @LocalServerPort int puerto;
 @Autowired UsuarioRepository usuarios;
 @Autowired PasswordEncoder encoder;
 final String clave="ErrorHttpSoloPrueba2026!";
 Usuario cuenta;
 @BeforeEach void preparar(){
  cuenta=new Usuario();String id=UUID.randomUUID().toString().substring(0,12);
  cuenta.setCodigo("ERR-"+id);cuenta.setNombre("Cliente Prueba Errores");cuenta.setCorreo(id+"@example.test");
  cuenta.setRol(Rol.CLIENTE);cuenta.setActivo(true);cuenta.setDebeCambiarPassword(false);cuenta.setPassword(encoder.encode(clave));cuenta=usuarios.saveAndFlush(cuenta);
 }
 @AfterEach void cerrar(){if(cuenta!=null)usuarios.findById(cuenta.getId()).ifPresent(u->{u.setActivo(false);usuarios.saveAndFlush(u);});}
 HttpClient actor(){return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).followRedirects(HttpClient.Redirect.NEVER).build();}
 HttpResponse<String> get(HttpClient c,String ruta)throws Exception{return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).timeout(Duration.ofSeconds(15)).GET().build(),HttpResponse.BodyHandlers.ofString());}
 HttpResponse<String> post(HttpClient c,String ruta,Map<String,String> campos,String csrf)throws Exception{
  var datos=new LinkedHashMap<>(campos);if(csrf!=null)datos.put("_csrf",csrf);
  String cuerpo=datos.entrySet().stream().map(e->URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&"));
  return c.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+puerto+ruta)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(cuerpo)).build(),HttpResponse.BodyHandlers.ofString());
 }
 String token(HttpResponse<String> pagina){var m=Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(pagina.body());assertTrue(m.find());return m.group(1);}
 void login(HttpClient c,String password,String destino)throws Exception{var r=post(c,"/login",Map.of("username",cuenta.getCorreo(),"password",password),token(get(c,"/login")));assertEquals(302,r.statusCode());assertTrue(r.headers().firstValue("location").orElseThrow().endsWith(destino));}
 void errorSeguro(HttpResponse<String> r,int estado){
  assertEquals(estado,r.statusCode());assertTrue(r.body().contains("IRON HOUSE"));assertTrue(r.body().contains("Volver"));
  for(String privado:List.of("Whitelabel","SELECT password","secreto-interno","C:/privado","IllegalStateException"))assertFalse(r.body().contains(privado));
 }
 @Test void filtrosMvcRecursosYFallo500TienenPaginaInstitucional()throws Exception{
  var c=actor();login(c,clave,"/");
  for(String ruta:List.of("/clientes/nuevo","/seguimiento/1","/usuarios"))errorSeguro(get(c,ruta),403);
  errorSeguro(get(c,"/pagina-inexistente-estabilizacion"),404);
  errorSeguro(get(c,"/fallo-exclusivo-del-test"),500);
  errorSeguro(get(actor(),"/css/archivo-inexistente.css"),404);
  errorSeguro(post(actor(),"/login",Map.of("username",cuenta.getCorreo(),"password",clave),null),403);
 }
 @Test void cambioObligatorioErroresSinEcoYExitoVisible()throws Exception{
  cuenta.setDebeCambiarPassword(true);usuarios.saveAndFlush(cuenta);var c=actor();login(c,clave,"/cambiar-password");
  assertTrue(get(c,"/perfil").headers().firstValue("location").orElseThrow().endsWith("/cambiar-password"));
  String hash=usuarios.findById(cuenta.getId()).orElseThrow().getPassword();String debil="1234567890";
  var rechazado=post(c,"/cambiar-password",Map.of("passwordActual",clave,"passwordNueva",debil,"confirmarPassword",debil),token(get(c,"/cambiar-password")));
  assertEquals(200,rechazado.statusCode());assertFalse(rechazado.body().contains(clave));assertFalse(rechazado.body().contains(debil));assertEquals(hash,usuarios.findById(cuenta.getId()).orElseThrow().getPassword());
  String nueva="RocaAzul"+UUID.randomUUID().toString().replace("-","");
  var cambiado=post(c,"/cambiar-password",Map.of("passwordActual",clave,"passwordNueva",nueva,"confirmarPassword",nueva),token(get(c,"/cambiar-password")));
  assertEquals(302,cambiado.statusCode());assertTrue(get(c,"/").body().contains("Tu contraseña se actualizó correctamente."));
  assertTrue(encoder.matches(nueva,usuarios.findById(cuenta.getId()).orElseThrow().getPassword()));
  assertFalse(usuarios.findById(cuenta.getId()).orElseThrow().isDebeCambiarPassword());
  login(actor(),clave,"/login?error");login(actor(),nueva,"/");
 }
}
