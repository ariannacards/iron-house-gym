package com.ironhousegym;
import com.ironhousegym.entity.*;import com.ironhousegym.dto.*;import com.ironhousegym.repository.*;import com.ironhousegym.service.*;import com.ironhousegym.soporte.*;
import org.junit.jupiter.api.*;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.test.context.ActiveProfiles;import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;import org.springframework.transaction.PlatformTransactionManager;import org.springframework.transaction.support.TransactionTemplate;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest
class SeriesPersistenciaEtapa8Test {
 @Autowired UsuarioRepository usuarios;@Autowired MembresiaRepository membresias;@Autowired TipoMembresiaCatalogoRepository tipos;@Autowired PasswordEncoder encoder;
 @Autowired EvaluacionClienteService evaluaciones;@Autowired CatalogoEjercicioService catalogo;@Autowired PlanificacionRutinaService planes;@Autowired BitacoraClienteService bitacora;
 @MockitoSpyBean ResultadoSerieRepository resultados;@MockitoSpyBean MovimientoRepository movimientos;
 @Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager tx;@Autowired jakarta.persistence.EntityManager em;
 RecepcionDatosPrueba d;Rutina r;EjercicioRutina e;
 @BeforeEach void preparar(){d=new TransactionTemplate(tx).execute(s->RecepcionDatosPrueba.crear(usuarios,membresias,tipos,encoder));var ev=evaluaciones.guardar(d.cliente().getId(),EntrenadorFormularios.evaluacion(),d.entrenador().getCorreo());var cat=catalogo.registrar(EntrenadorFormularios.ejercicio(),d.entrenador().getCorreo());r=planes.guardar(d.entrenador(),d.cliente().getId(),EntrenadorFormularios.rutina(ev.getId(),cat.getId()));planes.publicar(d.entrenador(),r.getId());e=planes.ejerciciosActuales(r).getFirst();}
 SesionForm form(){return ClienteFormularios.realizado(e);}

 SesionForm grande(SesionForm f){f.getSeries().clear();for(int i=1;i<=257;i++){var x=new SerieRealForm();x.setEjercicioId(e.getId());x.setNumero(i);x.setRepeticiones(1);f.getSeries().add(x);}return f;}
 java.util.concurrent.atomic.AtomicInteger fallarEnSerie200(){var count=new java.util.concurrent.atomic.AtomicInteger();doAnswer(i->{ResultadoSerie x=i.getArgument(0);em.persist(x);em.flush();if(count.incrementAndGet()==200)throw new org.springframework.dao.DataIntegrityViolationException("Fallo provocado después de 200 series reales");return x;}).when(resultados).saveAndFlush(any(ResultadoSerie.class));return count;}
 @Test void H01_falloEnEntradaGrandeRevierteTodo(){var f=grande(form());var count=fallarEnSerie200();assertThrows(RuntimeException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));assertEquals(200,count.get());assertEquals(0L,jdbc.queryForObject("select count(*) from gym_sesiones where cliente_id=?",Long.class,d.cliente().getId()));}
 @Test void H01_edicionGrandeFallidaConservaRevisionAnterior(){var f=form();f.setFinalizar(false);var anterior=bitacora.guardar(d.cliente(),r.getId(),f);f.setId(anterior.getId());grande(f);f.setFinalizar(true);var count=fallarEnSerie200();assertThrows(RuntimeException.class,()->bitacora.guardar(d.cliente(),r.getId(),f));assertEquals(200,count.get());assertEquals(1,jdbc.queryForObject("select revision from gym_sesiones where id=?",Integer.class,anterior.getId()));assertEquals("BORRADOR",jdbc.queryForObject("select estado from gym_sesiones where id=?",String.class,anterior.getId()));assertEquals(1L,jdbc.queryForObject("select count(*) from gym_resultados_serie where sesion_id=?",Long.class,anterior.getId()));}
 @AfterEach void desactivar(){if(d!=null)for(var actor:d.actores())usuarios.findById(actor.getId()).ifPresent(u->{u.setActivo(false);usuarios.saveAndFlush(u);});}
}
