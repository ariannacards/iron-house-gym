package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.soporte.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Sin @Transactional de test: cada operación HTTP debe revertir su propia transacción. */
@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc
class PersonalTransaccionEtapa8Test {
 @MockitoSpyBean UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;
 @MockitoSpyBean MovimientoRepository movimientos;
 @Autowired MockMvc mvc;@Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager tx;@Autowired jakarta.persistence.EntityManager em;
 RecepcionDatosPrueba d;
 @BeforeEach void preparar(){d=new TransactionTemplate(tx).execute(s->RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder));}
 void fallo(){doAnswer(i->{em.flush();throw new org.springframework.dao.DataIntegrityViolationException("Fallo de auditoría provocado");}).when(movimientos).save(any(Movimiento.class));}
 String fila(){return jdbc.queryForObject("select row_to_json(u)::text from usuarios u where id=?",String.class,d.recepcion().getId());}
 @Test void H03_altaRevierteSiFallaAuditoria()throws Exception{
  fallo();String correo="personal-"+java.util.UUID.randomUUID()+"@ejemplo.test";
  mvc.perform(post("/usuarios/nuevo").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf()).param("nombre","Personal Revision").param("correo",correo).param("rol","RECEPCION")).andExpect(status().isConflict());
  assertFalse(usuarios.existsByCorreo(correo));
 }
 @Test void H03_edicionRevierteSiFallaAuditoria()throws Exception{
  String antes=fila();fallo();mvc.perform(post("/usuarios/"+d.recepcion().getId()+"/editar").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf()).param("nombre","Nombre Modificado").param("correo",d.recepcion().getCorreo())).andExpect(status().isConflict());assertEquals(antes,fila());
 }
 @Test void H03_estadoRevierteSiFallaAuditoria()throws Exception{
  String antes=fila();fallo();mvc.perform(post("/usuarios/"+d.recepcion().getId()+"/estado").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf()).param("activo","false")).andExpect(status().isConflict());assertEquals(antes,fila());
 }
 @Test void H03_resetRevierteSiFallaAuditoria()throws Exception{
  String antes=fila();fallo();mvc.perform(post("/usuarios/"+d.recepcion().getId()+"/restablecer").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf())).andExpect(status().isConflict());assertEquals(antes,fila());
 }
 void falloUsuario(){doAnswer(i->{Usuario u=i.getArgument(0);if(u.getId()==null)em.persist(u);em.flush();throw new org.springframework.dao.DataIntegrityViolationException("Fallo de escritura de usuario provocado");}).when(usuarios).save(any(Usuario.class));}
 @Test void H03_falloUsuarioNoDejaAltaNiAuditoria()throws Exception{
  String correo="fallo-"+java.util.UUID.randomUUID()+"@ejemplo.test";long antes=movimientos.count();falloUsuario();
  mvc.perform(post("/usuarios/nuevo").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf()).param("nombre","Personal Revision").param("correo",correo).param("rol","RECEPCION")).andExpect(status().isConflict());assertFalse(usuarios.existsByCorreo(correo));assertEquals(antes,movimientos.count());
 }
 @Test void H03_falloEdicionNoGeneraAuditoriaEnganosa()throws Exception{
  String antes=fila();long eventos=movimientos.count();falloUsuario();mvc.perform(post("/usuarios/"+d.recepcion().getId()+"/editar").with(user(d.admin().getCorreo()).roles("ADMINISTRADOR")).with(csrf()).param("nombre","Nombre Modificado").param("correo",d.recepcion().getCorreo())).andExpect(status().isConflict());assertEquals(antes,fila());assertEquals(eventos,movimientos.count());
 }
 @AfterEach void desactivar(){if(d!=null)for(var actor:d.actores())usuarios.findById(actor.getId()).ifPresent(u->{u.setActivo(false);usuarios.saveAndFlush(u);});}
}
