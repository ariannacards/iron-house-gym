
package com.ironhousegym.service;

import com.ironhousegym.entity.EstadoMembresia;
import com.ironhousegym.entity.Membresia;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.TipoMembresia;
import com.ironhousegym.entity.TipoMembresiaCatalogo;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.MembresiaRepository;
import com.ironhousegym.repository.TipoMembresiaCatalogoRepository;
import com.ironhousegym.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MembresiaServiceTest {

    private MembresiaRepository membresiaRepository;
    private UsuarioRepository usuarioRepository;
    private TipoMembresiaCatalogoRepository tipoMembresiaCatalogoRepository;
    private MembresiaService membresiaService;

    @BeforeEach
    void setUp() {
        membresiaRepository = mock(MembresiaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        tipoMembresiaCatalogoRepository =
                mock(TipoMembresiaCatalogoRepository.class);

        membresiaService = new MembresiaService(
                membresiaRepository,
                usuarioRepository,
                tipoMembresiaCatalogoRepository, mock(MovimientoService.class), mock(com.ironhousegym.repository.AsignacionClienteRepository.class)
        );
    }

    private Usuario crearUsuario(Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setCodigo("USR-001");
        usuario.setNombre("Ana Torres");
        usuario.setCorreo("ana@ironhousegym.com");
        usuario.setRol(rol);
        usuario.setActivo(true);
        return usuario;
    }

    private TipoMembresiaCatalogo crearCatalogo(TipoMembresia tipo) {
        TipoMembresiaCatalogo catalogo = new TipoMembresiaCatalogo();
        catalogo.setId(1L);
        catalogo.setNombre(tipo.getEtiqueta());
        catalogo.setDuracionDias(tipo.getMeses() * 30);
        catalogo.setPrecio(new BigDecimal("100.00"));
        catalogo.setActivo(true);
        return catalogo;
    }

    @Test
    void CP01_registrarMembresiaMensualCorrectamente() {
        Usuario cliente = crearUsuario(Rol.CLIENTE);
        Usuario entrenador = crearUsuario(Rol.ENTRENADOR);
        TipoMembresiaCatalogo catalogo =
                crearCatalogo(TipoMembresia.MENSUAL);

        LocalDate inicio = com.ironhousegym.domain.FechaInicioMembresia.hoy();

        when(usuarioRepository.bloquearCliente(1L))
                .thenReturn(Optional.of(cliente));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(entrenador));

        when(tipoMembresiaCatalogoRepository.findByNombreIgnoreCase(
                "Plan Mensual"))
                .thenReturn(Optional.of(catalogo));

        when(tipoMembresiaCatalogoRepository.findById(1L)).thenReturn(Optional.of(catalogo));
        when(membresiaRepository.siguienteNumeroCodigo()).thenReturn(1L);
        when(membresiaRepository.existsByCodigo("MEM-001"))
                .thenReturn(false);

        when(membresiaRepository.save(any(Membresia.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Membresia resultado = membresiaService.registrarMembresia(
                1L,
                2L,
                TipoMembresia.MENSUAL,
                inicio
        );

        assertEquals("MEM-001", resultado.getCodigo());
        assertEquals(cliente, resultado.getCliente());
        assertEquals(entrenador, resultado.getEntrenador());
        assertEquals(TipoMembresia.MENSUAL, resultado.getTipo());
        assertEquals(catalogo, resultado.getTipoCatalogo());
        assertEquals(inicio, resultado.getFechaInicio());
        assertEquals(
                inicio.plusDays(catalogo.getDuracionDias()-1L),
                resultado.getFechaVencimiento()
        );
        assertEquals(EstadoMembresia.VIGENTE, resultado.getEstado());

        verify(membresiaRepository).save(any(Membresia.class));
    }

    @Test
    void CP02_rechazarFechaDeInicioPasada() {
        LocalDate fechaFutura = com.ironhousegym.domain.FechaInicioMembresia.hoy().minusDays(1);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> membresiaService.registrarMembresia(
                        1L, 2L, TipoMembresia.MENSUAL, fechaFutura
                )
        );

        assertEquals(
                "La fecha de inicio no puede ser anterior a hoy.",
                error.getMessage()
        );

        verify(usuarioRepository, never()).findById(any());
        verify(membresiaRepository, never()).save(any());
    }

    @Test
    void CP03_rechazarUsuarioQueNoEsClienteActivoValido() {
        Usuario usuario = crearUsuario(Rol.RECEPCION);

        when(usuarioRepository.bloquearCliente(1L))
                .thenReturn(Optional.of(usuario));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> membresiaService.registrarMembresia(
                        1L, 2L, TipoMembresia.MENSUAL,
                        com.ironhousegym.domain.FechaInicioMembresia.hoy()
                )
        );

        assertEquals(
                "El usuario seleccionado no es un cliente activo.",
                error.getMessage()
        );

        verify(membresiaRepository, never()).save(any());
    }

    @Test
    void CP04_rechazarClienteInexistente() {
        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> membresiaService.registrarMembresia(
                        99L, 2L, TipoMembresia.MENSUAL,
                        com.ironhousegym.domain.FechaInicioMembresia.hoy()
                )
        );

        assertEquals(
                "No se encontró el cliente seleccionado.",
                error.getMessage()
        );

        verify(membresiaRepository, never()).save(any());
    }

    @Test
    void CP05_rechazarTipoDeMembresiaNulo() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> membresiaService.registrarMembresia(
                        1L, 2L, null, LocalDate.now()
                )
        );

        assertEquals(
                "Debe seleccionar un tipo de membresía.",
                error.getMessage()
        );

        verify(membresiaRepository, never()).save(any());
    }
}
