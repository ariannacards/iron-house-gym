package com.ironhousegym.service;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BajasReglasTest {
    SolicitudBajaRepository solicitudes; MembresiaRepository membresias; UsuarioRepository usuarios;
    SolicitudBajaService servicio; Usuario cliente,recepcion,admin; Membresia membresia; SolicitudBaja solicitud;
    @BeforeEach void preparar() {
        solicitudes=mock(SolicitudBajaRepository.class);membresias=mock(MembresiaRepository.class);usuarios=mock(UsuarioRepository.class);
        servicio=new SolicitudBajaService(solicitudes,membresias,usuarios,mock(MovimientoService.class));
        cliente=actor(1L,Rol.CLIENTE);recepcion=actor(2L,Rol.RECEPCION);admin=actor(3L,Rol.ADMINISTRADOR);
        when(usuarios.findById(1L)).thenReturn(Optional.of(cliente));
        for(var u:List.of(cliente,recepcion,admin))when(usuarios.findByCorreo(u.getCorreo())).thenReturn(Optional.of(u));
        membresia=new Membresia();membresia.setId(10L);membresia.setCodigo("MEM-TEST-10");membresia.setCliente(cliente);membresia.setFechaVencimiento(LocalDate.now().plusDays(30));
        when(membresias.bloquearParaBaja(10L)).thenReturn(Optional.of(membresia));
        when(solicitudes.save(any())).thenAnswer(i->i.getArgument(0));when(membresias.save(any())).thenAnswer(i->i.getArgument(0));
        when(solicitudes.siguienteNumeroCodigo()).thenReturn(1L);
        solicitud=new SolicitudBaja();solicitud.setId(20L);solicitud.setCodigo("SOL-0020");solicitud.setMembresia(membresia);
        when(solicitudes.buscarConDetallesPorId(20L)).thenReturn(Optional.of(solicitud));
    }
    Usuario actor(Long id,Rol rol){var u=new Usuario();u.setId(id);u.setRol(rol);u.setCorreo(rol.name().toLowerCase()+"@ejemplo.test");return u;}
    @Test void CP01_registraPendienteSinCancelarMembresia() {
        var s=servicio.registrarSolicitud(1L,10L,"Cambio de horario",recepcion.getCorreo());
        assertEquals(EstadoSolicitudBaja.PENDIENTE,s.getEstado());assertEquals(EstadoMembresia.VIGENTE,membresia.getEstado());assertNull(s.getDecididaPor());assertNull(s.getFechaDecision());
    }
    @Test void CP02_motivoObligatorio() {
        assertThrows(IllegalArgumentException.class,()->servicio.registrarSolicitud(1L,10L,"  ",recepcion.getCorreo()));verify(solicitudes,never()).save(any());
    }
    @Test void CP03_duplicadoPendienteNoSeGuarda() {
        when(solicitudes.existsByMembresia_IdAndEstado(10L,EstadoSolicitudBaja.PENDIENTE)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,()->servicio.registrarSolicitud(1L,10L,"Cambio horario",recepcion.getCorreo()));verify(solicitudes,never()).save(any());
    }
    @Test void soloRecepcionActivaPuedeRegistrar() {
        assertThrows(org.springframework.security.access.AccessDeniedException.class,()->servicio.registrarSolicitud(1L,10L,"Cambio horario",cliente.getCorreo()));
    }
    @Test void CP12_rechazarNoEsOperacionDelSistema() {
        assertTrue(Arrays.stream(SolicitudBajaService.class.getMethods()).noneMatch(m->m.getName().equals("decidirSolicitud")));
        assertEquals(EstadoSolicitudBaja.PENDIENTE,solicitud.getEstado());assertEquals(EstadoMembresia.VIGENTE,membresia.getEstado());
    }
    @Test void soloDosEstadosOperativos(){assertEquals(Set.of("PENDIENTE","APROBADA"),Arrays.stream(EstadoSolicitudBaja.values()).map(Enum::name).collect(java.util.stream.Collectors.toSet()));}
}
