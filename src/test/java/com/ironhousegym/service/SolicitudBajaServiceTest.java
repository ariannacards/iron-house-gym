package com.ironhousegym.service;

import com.ironhousegym.entity.EstadoMembresia;
import com.ironhousegym.entity.EstadoSolicitudBaja;
import com.ironhousegym.entity.Membresia;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.SolicitudBaja;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.MembresiaRepository;
import com.ironhousegym.repository.SolicitudBajaRepository;
import com.ironhousegym.repository.UsuarioRepository;
import jakarta.persistence.Column;
import jakarta.persistence.JoinColumn;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SolicitudBajaServiceTest {

    @Test
    void registrarSolicitudAsignaAmbosUsuariosYFechas() {
        SolicitudBajaRepository solicitudRepository = mock(SolicitudBajaRepository.class);
        MembresiaRepository membresiaRepository = mock(MembresiaRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        SolicitudBajaService service = new SolicitudBajaService(
                solicitudRepository, membresiaRepository, usuarioRepository, mock(MovimientoService.class));

        Usuario cliente = new Usuario();
        cliente.setId(1L);
        cliente.setRol(Rol.CLIENTE);
        cliente.setActivo(true);

        Usuario recepcion = new Usuario();
        recepcion.setId(2L);
        recepcion.setRol(Rol.RECEPCION);
        recepcion.setCorreo("recepcion@ironhousegym.com");
        Membresia membresia = new Membresia();
        membresia.setId(3L);
        membresia.setCliente(cliente);
        membresia.setEstado(EstadoMembresia.VIGENTE);
        membresia.setFechaVencimiento(LocalDate.now().plusDays(1));

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(usuarioRepository.findByCorreo("recepcion@ironhousegym.com"))
                .thenReturn(Optional.of(recepcion));
        when(membresiaRepository.bloquearParaBaja(3L)).thenReturn(Optional.of(membresia));
        when(solicitudRepository.siguienteNumeroCodigo()).thenReturn(1L);
        when(solicitudRepository.save(any(SolicitudBaja.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        LocalDate antes = LocalDate.now();
        SolicitudBaja solicitud = service.registrarSolicitud(
                1L, 3L, "Motivo de baja", "recepcion@ironhousegym.com");
        LocalDate despues = LocalDate.now();

        assertEquals("SOL-0001", solicitud.getCodigo());
        assertSame(membresia, solicitud.getMembresia());
        assertEquals(EstadoSolicitudBaja.PENDIENTE, solicitud.getEstado());
        assertSame(recepcion, solicitud.getSolicitadoPor());
        assertSame(recepcion, solicitud.getRegistradaPor());
        assertEquals(solicitud.getFechaSolicitud(), solicitud.getFechaRegistro());
        assertTrue(!solicitud.getFechaSolicitud().isBefore(antes)
                && !solicitud.getFechaSolicitud().isAfter(despues));
        verify(solicitudRepository).save(solicitud);
    }

    @Test
    void mapeaLasCuatroColumnasObligatorias() throws NoSuchFieldException {
        assertEquals("solicitado_por", SolicitudBaja.class.getDeclaredField("solicitadoPor")
                .getAnnotation(JoinColumn.class).name());
        assertEquals("registrada_por", SolicitudBaja.class.getDeclaredField("registradaPor")
                .getAnnotation(JoinColumn.class).name());
        assertEquals("fecha_solicitud", SolicitudBaja.class.getDeclaredField("fechaSolicitud")
                .getAnnotation(Column.class).name());
        assertEquals("fecha_registro", SolicitudBaja.class.getDeclaredField("fechaRegistro")
                .getAnnotation(Column.class).name());
    }

    @Test
    void inicializaAmbasFechasAlPersistir() {
        SolicitudBaja solicitud = new SolicitudBaja();
        solicitud.inicializarFechaRegistro();

        assertEquals(LocalDate.now(), solicitud.getFechaSolicitud());
        assertEquals(solicitud.getFechaSolicitud(), solicitud.getFechaRegistro());
    }
}
