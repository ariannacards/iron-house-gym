package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.SolicitudBajaService;
import com.ironhousegym.soporte.BajasDatosPrueba;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Las verificaciones posteriores consultan SQL en otra transacción, no la caché JPA. */
@Tag("database") @ActiveProfiles("test") @SpringBootTest
class BajasTransaccionTest {
    @Autowired UsuarioRepository usuarios; @Autowired TipoMembresiaCatalogoRepository tipos;
    @MockitoSpyBean MembresiaRepository membresias; @MockitoSpyBean SolicitudBajaRepository solicitudes;
    @MockitoSpyBean MovimientoRepository movimientos;
    @Autowired SolicitudBajaService servicio; @Autowired PasswordEncoder encoder; @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager; @Autowired jakarta.persistence.EntityManager entityManager;
    BajasDatosPrueba datos;long solicitudId;String codigo;
    @BeforeEach void preparar(){datos=new TransactionTemplate(transactionManager).execute(s->BajasDatosPrueba.crear(usuarios,membresias,tipos,encoder));}
    void registrar(){var s=servicio.registrarSolicitud(datos.cliente().getId(),datos.membresia().getId(),"Cambio de horario",datos.recepcion().getCorreo());solicitudId=s.getId();codigo=s.getCodigo();}
    void aprobar(){servicio.aprobarSolicitud(solicitudId,datos.administrador().getCorreo());}
    void comprobarSinAprobacion(){
        assertEquals("PENDIENTE",jdbc.queryForObject("select estado from solicitudes_baja where id=?",String.class,solicitudId));
        assertEquals("VIGENTE",jdbc.queryForObject("select estado from membresias where id=?",String.class,datos.membresia().getId()));
        assertNull(jdbc.queryForObject("select decidida_por from solicitudes_baja where id=?",Long.class,solicitudId));
        assertNull(jdbc.queryForObject("select fecha_decision from solicitudes_baja where id=?",java.sql.Date.class,solicitudId));
        assertEquals(0L,jdbc.queryForObject("select count(*) from movimientos where accion='BAJA_APROBADA' and detalle like ?",Long.class,"Solicitud "+codigo+";%"));
    }
    @Test void CP09_errorMembresiaRevierteAprobacion(){
        registrar();doThrow(new org.springframework.dao.DataIntegrityViolationException("Fallo simulado de membresía")).when(membresias).save(any(Membresia.class));
        assertThrows(RuntimeException.class,this::aprobar);comprobarSinAprobacion();
    }
    @Test void CP10_errorSolicitudDespuesDeFlushMembresiaRevierteAmbas(){
        registrar();doAnswer(i->{entityManager.flush();throw new org.springframework.dao.DataIntegrityViolationException("Fallo simulado de solicitud tras flush");}).when(solicitudes).save(any(SolicitudBaja.class));
        assertThrows(RuntimeException.class,this::aprobar);comprobarSinAprobacion();
    }
    @Test void CP10_CP11_errorAuditoriaRevierteEstadosYaEnviadosASql(){
        registrar();doAnswer(i->{entityManager.flush();throw new org.springframework.dao.DataIntegrityViolationException("Fallo simulado de auditoría tras flush");}).when(movimientos).save(any(Movimiento.class));
        assertThrows(RuntimeException.class,this::aprobar);comprobarSinAprobacion();
    }
    @Test void falloAuditoriaRegistroNoDejaSolicitudHuerfana(){
        doAnswer(i->{entityManager.flush();throw new org.springframework.dao.DataIntegrityViolationException("Fallo simulado de auditoría del registro");}).when(movimientos).save(any(Movimiento.class));
        assertThrows(RuntimeException.class,this::registrar);
        assertEquals(0L,jdbc.queryForObject("select count(*) from solicitudes_baja where membresia_id=?",Long.class,datos.membresia().getId()));
        assertEquals("VIGENTE",jdbc.queryForObject("select estado from membresias where id=?",String.class,datos.membresia().getId()));
    }
    @Test void CP04_CP10_CP11_aprobacionConfirmadaEnSqlConservaOtraMembresia(){
        registrar();aprobar();
        assertEquals("APROBADA",jdbc.queryForObject("select estado from solicitudes_baja where id=?",String.class,solicitudId));
        assertEquals("DADA_DE_BAJA",jdbc.queryForObject("select estado from membresias where id=?",String.class,datos.membresia().getId()));
        assertEquals("VIGENTE",jdbc.queryForObject("select estado from membresias where id=?",String.class,datos.otraMembresia().getId()));
        assertEquals(datos.administrador().getId(),jdbc.queryForObject("select decidida_por from solicitudes_baja where id=?",Long.class,solicitudId));
        assertEquals(1L,jdbc.queryForObject("select count(*) from movimientos where actor=? and accion='BAJA_APROBADA' and detalle like ?",Long.class,datos.administrador().getCorreo(),"Solicitud "+codigo+";%"));
    }
    void concurrencia(Runnable accion)throws Exception {
        var listos=new CountDownLatch(2);var inicio=new CountDownLatch(1);var exitos=new AtomicInteger();var repetidos=new AtomicInteger();
        try(var executor=Executors.newFixedThreadPool(2)) {
            List<Future<?>> futuros=new ArrayList<>();
            for(int n=0;n<2;n++)futuros.add(executor.submit(()->{listos.countDown();try{if(!inicio.await(5,TimeUnit.SECONDS))throw new AssertionError("Barrera agotada");accion.run();exitos.incrementAndGet();}catch(IllegalArgumentException e){repetidos.incrementAndGet();}catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException(e);}}));
            assertTrue(listos.await(5,TimeUnit.SECONDS));inicio.countDown();for(var f:futuros)f.get(15,TimeUnit.SECONDS);
        }
        assertEquals(1,exitos.get());assertEquals(1,repetidos.get());
    }
    @Test void CP07_dosAprobacionesConcurrentesSoloConfirmanUna()throws Exception {
        registrar();concurrencia(this::aprobar);
        assertEquals(1L,jdbc.queryForObject("select count(*) from movimientos where accion='BAJA_APROBADA' and detalle like ?",Long.class,"Solicitud "+codigo+";%"));
    }
    @Test void CP03_dosRegistrosConcurrentesSoloCreanUnPendiente()throws Exception {
        concurrencia(()->servicio.registrarSolicitud(datos.cliente().getId(),datos.membresia().getId(),"Cambio de horario",datos.recepcion().getCorreo()));
        assertEquals(1L,jdbc.queryForObject("select count(*) from solicitudes_baja where membresia_id=? and estado='PENDIENTE'",Long.class,datos.membresia().getId()));
    }
    @AfterEach void conservarFixturesInactivas(){
        // Sin borrar filas: conserva pruebas de transacciones confirmadas solo en el laboratorio.
        for(var actor:datos.actores())usuarios.findById(actor.getId()).ifPresent(u->{u.setActivo(false);usuarios.saveAndFlush(u);});
    }
}
