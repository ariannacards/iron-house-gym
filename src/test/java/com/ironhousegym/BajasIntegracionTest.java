package com.ironhousegym;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import com.ironhousegym.service.SolicitudBajaService;
import com.ironhousegym.soporte.BajasDatosPrueba;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Tag("database") @ActiveProfiles("test") @SpringBootTest @AutoConfigureMockMvc @Transactional
class BajasIntegracionTest {
    @Autowired MockMvc mvc; @Autowired UsuarioRepository usuarios; @Autowired MembresiaRepository membresias;
    @Autowired TipoMembresiaCatalogoRepository tipos; @Autowired SolicitudBajaRepository solicitudes;
    @Autowired SolicitudBajaService servicio; @Autowired PasswordEncoder encoder; @Autowired JdbcTemplate jdbc;
    BajasDatosPrueba datos;
    @BeforeEach void preparar(){datos=BajasDatosPrueba.crear(usuarios,membresias,tipos,encoder);}
    SolicitudBaja registrar(){return servicio.registrarSolicitud(datos.cliente().getId(),datos.membresia().getId(),"Cambio de horario",datos.recepcion().getCorreo());}
    org.springframework.test.web.servlet.request.RequestPostProcessor como(Usuario u){return user(u.getCorreo()).roles(u.getRol().name());}
    @Test void CP01_registroPendienteYConsultaNoModificanEstados() throws Exception {
        mvc.perform(post("/solicitudes-baja/nueva").with(como(datos.recepcion())).with(csrf())
            .param("clienteId",datos.cliente().getId().toString()).param("membresiaId",datos.membresia().getId().toString()).param("motivo","Cambio de horario"))
            .andExpect(redirectedUrl("/solicitudes-baja"));
        var s=solicitudes.findAllByOrderByIdDesc().stream().filter(x->x.getMembresia().getId().equals(datos.membresia().getId())).findFirst().orElseThrow();
        assertEquals(EstadoSolicitudBaja.PENDIENTE,s.getEstado());assertNull(s.getDecididaPor());assertNull(s.getFechaDecision());
        for(var actor:List.of(datos.recepcion(),datos.administrador())) {
            mvc.perform(get("/solicitudes-baja").with(como(actor))).andExpect(status().isOk());
            mvc.perform(get("/solicitudes-baja/"+s.getId()).with(como(actor))).andExpect(status().isOk());
        }
        assertEquals(EstadoSolicitudBaja.PENDIENTE,s.getEstado());assertEquals(EstadoMembresia.VIGENTE,datos.membresia().getEstado());
    }
    @ParameterizedTest @ValueSource(strings={"","   "})
    void CP02_motivoObligatorio(String motivo)throws Exception {
        mvc.perform(post("/solicitudes-baja/nueva").with(como(datos.recepcion())).with(csrf())
            .param("clienteId",datos.cliente().getId().toString()).param("membresiaId",datos.membresia().getId().toString()).param("motivo",motivo))
            .andExpect(status().isOk()).andExpect(model().attributeExists("error"));
        assertFalse(solicitudes.existsByMembresia_IdAndEstado(datos.membresia().getId(),EstadoSolicitudBaja.PENDIENTE));
    }
    @Test void CP02_camposAusentesMotivoLargoYClienteIncorrecto(){
        assertThrows(IllegalArgumentException.class,()->servicio.registrarSolicitud(null,datos.membresia().getId(),"Motivo",datos.recepcion().getCorreo()));
        assertThrows(IllegalArgumentException.class,()->servicio.registrarSolicitud(datos.cliente().getId(),null,"Motivo",datos.recepcion().getCorreo()));
        assertThrows(IllegalArgumentException.class,()->servicio.registrarSolicitud(datos.cliente().getId(),datos.membresia().getId(),"x".repeat(501),datos.recepcion().getCorreo()));
        assertThrows(IllegalArgumentException.class,()->servicio.registrarSolicitud(datos.otroCliente().getId(),datos.membresia().getId(),"Motivo",datos.recepcion().getCorreo()));
    }
    @Test void CP03_duplicadoPendienteSeRechazaSinCambios(){
        var s=registrar();assertThrows(IllegalArgumentException.class,this::registrar);
        assertEquals(EstadoSolicitudBaja.PENDIENTE,s.getEstado());assertEquals(EstadoMembresia.VIGENTE,datos.membresia().getEstado());
    }
    @Test void CP04_aprobacionAsociadaAdministradorFechaYConfirmacion() throws Exception {
        var s=registrar();var detalle=mvc.perform(get("/solicitudes-baja/"+s.getId()).with(como(datos.administrador())))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(detalle.contains("data-confirm-title=\"Aprobar solicitud de baja\""));assertTrue(detalle.contains("data-confirm-message="));assertTrue(detalle.contains("data-confirm-control"));assertFalse(detalle.contains("RECHAZAR"));assertFalse(detalle.contains(">Rechazar<"));
        mvc.perform(post("/solicitudes-baja/"+s.getId()+"/aprobar").with(como(datos.administrador())).with(csrf())
            .param("membresiaId",datos.otraMembresia().getId().toString())).andExpect(redirectedUrl("/solicitudes-baja"));
        assertEquals(EstadoSolicitudBaja.APROBADA,s.getEstado());assertEquals(EstadoMembresia.DADA_DE_BAJA,datos.membresia().getEstado());
        assertEquals(EstadoMembresia.VIGENTE,datos.otraMembresia().getEstado());assertEquals(datos.administrador().getId(),s.getDecididaPor().getId());assertEquals(LocalDate.now(),s.getFechaDecision());
        mvc.perform(get("/solicitudes-baja/"+s.getId()).with(como(datos.administrador()))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Aprobar solicitud</button>"))));
        datos.membresia().setFechaVencimiento(LocalDate.now().minusDays(1));membresias.saveAndFlush(datos.membresia());
        mvc.perform(get("/membresias").with(como(datos.recepcion()))).andExpect(status().isOk());
        assertEquals(EstadoMembresia.DADA_DE_BAJA,membresias.findById(datos.membresia().getId()).orElseThrow().getEstado());
    }
    @ParameterizedTest @EnumSource(value=Rol.class,names={"RECEPCION","ENTRENADOR","CLIENTE"})
    void CP05_CP06_soloAdministradorPuedeAprobar(Rol rol)throws Exception {
        var s=registrar();var actor=switch(rol){case RECEPCION->datos.recepcion();case ENTRENADOR->datos.entrenador();default->datos.cliente();};
        mvc.perform(post("/solicitudes-baja/"+s.getId()+"/aprobar").with(como(actor)).with(csrf())).andExpect(status().isForbidden());
        assertThrows(org.springframework.security.access.AccessDeniedException.class,()->servicio.aprobarSolicitud(s.getId(),actor.getCorreo()));
        assertEquals(EstadoSolicitudBaja.PENDIENTE,s.getEstado());assertEquals(EstadoMembresia.VIGENTE,datos.membresia().getEstado());
    }
    @Test void CP07_dobleAprobacionNoDuplicaAuditoria() {
        var s=registrar();servicio.aprobarSolicitud(s.getId(),datos.administrador().getCorreo());
        assertThrows(IllegalArgumentException.class,()->servicio.aprobarSolicitud(s.getId(),datos.administrador().getCorreo()));
        assertEquals(1L,jdbc.queryForObject("select count(*) from movimientos where accion='BAJA_APROBADA' and detalle like ?",Long.class,"Solicitud "+s.getCodigo()+";%"));
    }
    @Test void CP08_solicitudInexistenteSeInforma()throws Exception {
        mvc.perform(post("/solicitudes-baja/9223372036854775806/aprobar").with(como(datos.administrador())).with(csrf()))
            .andExpect(redirectedUrl("/solicitudes-baja")).andExpect(flash().attributeExists("mensajeError"));
        assertEquals(EstadoMembresia.VIGENTE,datos.membresia().getEstado());
    }
    @Test void CP11_auditoriaIdentificaActorOperacionYMembresia(){
        var s=registrar();servicio.aprobarSolicitud(s.getId(),datos.administrador().getCorreo());
        var acciones=jdbc.queryForList("select actor,accion,detalle from movimientos where detalle like ? order by id","Solicitud "+s.getCodigo()+";%");
        assertEquals(2,acciones.size());assertEquals(datos.recepcion().getCorreo(),acciones.get(0).get("actor"));
        assertEquals("BAJA_SOLICITADA",acciones.get(0).get("accion"));assertEquals(datos.administrador().getCorreo(),acciones.get(1).get("actor"));assertEquals("BAJA_APROBADA",acciones.get(1).get("accion"));
        assertTrue(acciones.get(1).get("detalle").toString().contains(datos.membresia().getCodigo()));
    }
    @Test void CP12_operacionesAntiguasInaccesiblesYCsrfObligatorio()throws Exception {
        var s=registrar();for(String ruta:List.of("decision","rechazar"))mvc.perform(post("/solicitudes-baja/"+s.getId()+"/"+ruta).with(como(datos.administrador())).with(csrf()).param("decision","RECHAZAR")).andExpect(status().isForbidden());
        mvc.perform(post("/solicitudes-baja/"+s.getId()+"/aprobar").with(como(datos.administrador()))).andExpect(status().isForbidden());
        assertEquals(EstadoSolicitudBaja.PENDIENTE,s.getEstado());
    }
    @ParameterizedTest @EnumSource(value=Rol.class,names={"ENTRENADOR","CLIENTE"})
    void consultaAdministrativaDenegada(Rol rol)throws Exception {
        var s=registrar();var actor=rol==Rol.ENTRENADOR?datos.entrenador():datos.cliente();
        for(var ruta:List.of("/solicitudes-baja","/solicitudes-baja/"+s.getId(),"/solicitudes-baja/nueva"))mvc.perform(get(ruta).with(como(actor))).andExpect(status().isForbidden());
    }
    @Test void historicoOriginalSeConservaYNoEsOperativo()throws Exception {
        // Fixture legado preparado por el DBA del laboratorio antes de instalar los triggers exactos.
        // No desactiva triggers, no requiere DDL ni privilegios de propietario durante la prueba.
        Long id=jdbc.queryForObject("select id from solicitudes_baja where codigo='LEG-HIST-BAJA' and estado='RECHAZADA'",Long.class);
        assertNotNull(id,"El laboratorio debe preparar el fixture histórico de forma separada");
        String antes=jdbc.queryForObject("select row_to_json(s)::text from solicitudes_baja s where id=?",String.class,id);
        assertTrue(servicio.listarHistoricas().stream().anyMatch(h->h.getId().equals(id)&&h.getEstadoOriginal().equals("RECHAZADA")));
        entityManager.clear();assertThrows(IllegalArgumentException.class,()->servicio.aprobarSolicitud(id,datos.administrador().getCorreo()));
        mvc.perform(get("/solicitudes-baja").with(como(datos.administrador()))).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Registros históricos de solo lectura")));
        assertEquals(antes,jdbc.queryForObject("select row_to_json(s)::text from solicitudes_baja s where id=?",String.class,id));
    }
    @Autowired jakarta.persistence.EntityManager entityManager;
    @Test void baseRechazaNuevosEstadosFueraDelAlcance() {
        var s=registrar();solicitudes.flush();
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->jdbc.update("update solicitudes_baja set estado='RECHAZADA' where id=?",s.getId()));
    }
    @Test void baseRechazaNuevoEstadoPendienteBajaEnMembresia() {
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->jdbc.update("update membresias set estado='PENDIENTE_BAJA' where id=?",datos.membresia().getId()));
    }

}
