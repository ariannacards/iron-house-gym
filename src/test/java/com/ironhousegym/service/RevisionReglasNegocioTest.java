package com.ironhousegym.service;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RevisionReglasNegocioTest {
    private Usuario usuario(long id, Rol rol) {
        var u = new Usuario(); u.setId(id); u.setRol(rol); u.setActivo(true);
        u.setCorreo("cuenta" + id + "@ejemplo.test"); u.setCodigo("USR-" + id); return u;
    }
    private TipoMembresiaCatalogo plan(long id) {
        var p = new TipoMembresiaCatalogo(); p.setId(id); p.setNombre("Plan " + id);
        p.setActivo(true); p.setDuracionDias(30); p.setPrecio(new java.math.BigDecimal("90.00")); return p;
    }
    @Test void RF18_rechazaOtraVigenteAunqueCambiePlanYPeriodo() {
        var m = mock(MembresiaRepository.class); var u = mock(UsuarioRepository.class);
        var t = mock(TipoMembresiaCatalogoRepository.class); var cliente = usuario(10, Rol.CLIENTE);
        var anterior = new Membresia(); anterior.setCliente(cliente); anterior.setTipoCatalogo(plan(1));
        anterior.setFechaInicio(LocalDate.now().minusDays(2)); anterior.setFechaVencimiento(LocalDate.now().plusDays(27));
        when(m.findAllByOrderByIdDesc()).thenReturn(List.of(anterior));
        when(u.bloquearCliente(10L)).thenReturn(Optional.of(cliente));
        when(u.findById(20L)).thenReturn(Optional.of(usuario(20, Rol.ENTRENADOR)));
        when(t.findById(2L)).thenReturn(Optional.of(plan(2)));
        when(m.save(any())).thenAnswer(i -> i.getArgument(0));
        var service = new MembresiaService(m, u, t, mock(MovimientoService.class),mock(AsignacionClienteRepository.class));
        assertThrows(IllegalArgumentException.class, () -> service.registrarDesdeCatalogo(10L,20L,2L,LocalDate.now().plusDays(40)));
        verify(m, never()).save(any());
    }
    @Test void RF18_rechazaSolapamientoConContratacionFutura() {
        var m = mock(MembresiaRepository.class); var u = mock(UsuarioRepository.class);
        var t = mock(TipoMembresiaCatalogoRepository.class); var cliente = usuario(10, Rol.CLIENTE);
        var anterior = new Membresia(); anterior.setCliente(cliente); anterior.setTipoCatalogo(plan(1));
        anterior.setFechaInicio(LocalDate.now().plusDays(10)); anterior.setFechaVencimiento(LocalDate.now().plusDays(39));
        when(m.findAllByOrderByIdDesc()).thenReturn(List.of(anterior));
        when(u.bloquearCliente(10L)).thenReturn(Optional.of(cliente));
        when(u.findById(20L)).thenReturn(Optional.of(usuario(20, Rol.ENTRENADOR)));
        when(t.findById(2L)).thenReturn(Optional.of(plan(2)));
        when(m.save(any())).thenAnswer(i -> i.getArgument(0));
        assertThrows(IllegalArgumentException.class, () -> new MembresiaService(m,u,t,mock(MovimientoService.class),mock(AsignacionClienteRepository.class))
                .registrarDesdeCatalogo(10L,20L,2L,LocalDate.now().plusDays(20)));
        verify(m, never()).save(any());
    }
    @Test void RF20_administradorNoPuedeReasignarPorServicio() {
        var m = mock(MembresiaRepository.class); var u = mock(UsuarioRepository.class);
        var actor = usuario(1, Rol.ADMINISTRADOR); var cliente = usuario(10, Rol.CLIENTE);
        when(u.findByCorreo(actor.getCorreo())).thenReturn(Optional.of(actor));
        when(u.bloquearCliente(10L)).thenReturn(Optional.of(cliente));
        when(u.findById(30L)).thenReturn(Optional.of(usuario(30, Rol.ENTRENADOR)));
        var anterior = new Membresia(); anterior.setCliente(cliente); anterior.setEntrenador(usuario(20,Rol.ENTRENADOR));
        when(m.findAllByOrderByIdDesc()).thenReturn(List.of(anterior));
        assertThrows(AccessDeniedException.class, () -> new MembresiaService(m,u,mock(TipoMembresiaCatalogoRepository.class),mock(MovimientoService.class),mock(AsignacionClienteRepository.class))
                .reasignarEntrenador(10L,30L,actor.getCorreo()));
        verify(m,never()).save(any());
    }
}
