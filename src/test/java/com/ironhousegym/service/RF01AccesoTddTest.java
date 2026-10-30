package com.ironhousegym.service;
import com.ironhousegym.dao.UsuarioDAOFalso;
import com.ironhousegym.entity.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
class RF01AccesoTddTest {
 private UsuarioDAOFalso dao;
 private Usuario usuario;
 private UsuarioDetailsService service;
 private DaoAuthenticationProvider provider;
 @BeforeEach void preparar(){
  dao=new UsuarioDAOFalso();var encoder=new BCryptPasswordEncoder();
  usuario=new Usuario();usuario.setId(1L);usuario.setCorreo("ana@ironhousegym.local");usuario.setNombre("Ana Prueba");
  usuario.setCodigo("USR-TDD-01");usuario.setRol(Rol.CLIENTE);usuario.setActivo(true);usuario.setDebeCambiarPassword(false);
  usuario.setPassword(encoder.encode("ClaveDePrueba2026!"));dao.save(usuario);
  service=new UsuarioDetailsService(dao);provider=new DaoAuthenticationProvider(service);provider.setPasswordEncoder(encoder);
 }
 @Test void RF01_CP01_accesoValido(){
  // ARRANGE: cuenta activa en el DAO falso, correo y contraseña correctos.
  var credenciales=new UsernamePasswordAuthenticationToken("ana@ironhousegym.local","ClaveDePrueba2026!");
  // ACT
  var resultado=provider.authenticate(credenciales);
  // ASSERT
  assertTrue(resultado.isAuthenticated());assertEquals("ana@ironhousegym.local",resultado.getName());
  assertTrue(resultado.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_CLIENTE")));
 }
 @Test void RF01_CP02_cuentaNoRegistrada(){
  // ARRANGE
  var credenciales=new UsernamePasswordAuthenticationToken("noexiste@ironhousegym.local","ClaveDePrueba2026!");
  // ACT
  var error=assertThrows(BadCredentialsException.class,()->provider.authenticate(credenciales));
  // ASSERT
  assertNotNull(error);assertTrue(dao.findByCorreo("noexiste@ironhousegym.local").isEmpty());
 }
 @Test void RF01_CP03_cuentaInactiva(){
  // ARRANGE
  usuario.setActivo(false);
  // ACT
  assertThrows(DisabledException.class,()->provider.authenticate(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"ClaveDePrueba2026!")));
  // ASSERT
  assertFalse(usuario.isActivo());
 }
 @Test void RF01_CP04_cuentaBloqueada(){
  // ARRANGE
  usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(15));
  // ACT
  assertThrows(LockedException.class,()->provider.authenticate(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"ClaveDePrueba2026!")));
  // ASSERT
  assertTrue(usuario.getBloqueadoHasta().isAfter(LocalDateTime.now()));
 }
 @Test void RF01_CP05_bloqueoVencido(){
  // ARRANGE
  usuario.setBloqueadoHasta(LocalDateTime.now().minusMinutes(1));usuario.setIntentosFallidos(3);
  // ACT
  var resultado=provider.authenticate(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"ClaveDePrueba2026!"));
  // ASSERT
  assertTrue(resultado.isAuthenticated());assertNull(usuario.getBloqueadoHasta());assertEquals(0,usuario.getIntentosFallidos());
  assertSame(usuario,dao.findByCorreo(usuario.getCorreo()).orElseThrow());
 }
 @Test void RF01_CP06_claveIncorrecta(){
  // ARRANGE
  var credenciales=new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"OtraClave2026!");
  // ACT
  assertThrows(BadCredentialsException.class,()->provider.authenticate(credenciales));
  // ASSERT
  assertTrue(usuario.isActivo());assertNotEquals("OtraClave2026!",usuario.getPassword());
 }
 @Test void RF01_CP07_falloDeInfraestructura(){
  // ARRANGE
  dao.simularFallo();
  // ACT
  assertThrows(InternalAuthenticationServiceException.class,()->provider.authenticate(new UsernamePasswordAuthenticationToken(usuario.getCorreo(),"ClaveDePrueba2026!")));
  // ASSERT: no se concedió acceso; el proveedor propagó el fallo como autenticación fallida.
  assertTrue(usuario.isActivo());
 }
 @Test void RF01_CP08_normalizaCorreo(){
  // ARRANGE
  String correo="  ANA@IRONHOUSEGYM.LOCAL  ";
  // ACT
  var details=service.loadUserByUsername(correo);
  // ASSERT
  assertEquals(usuario.getCorreo(),details.getUsername());assertTrue(details.isEnabled());
 }
}
