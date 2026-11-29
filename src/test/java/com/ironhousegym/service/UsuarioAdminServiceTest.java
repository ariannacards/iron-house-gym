package com.ironhousegym.service;

import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioAdminServiceTest {
    @Test
    void restablecimientoConservaGeneracionSeguraYObligaCambioSinGuardarTextoPlano() {
        var repository = mock(UsuarioRepository.class);
        var encoder = new BCryptPasswordEncoder();
        var usuario = new Usuario();
        usuario.setId(1L);
        usuario.setActivo(true);
        usuario.setIntentosFallidos(3);
        usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(5));
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));

        String temporal = new UsuarioAdminService(repository, encoder)
                .restablecerContrasenaTemporal(1L);

        assertEquals(20, temporal.length());
        assertTrue(temporal.matches("[ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%]{20}"));
        assertNull(com.ironhousegym.validation.PoliticaPassword.error(temporal));
        assertNotEquals(temporal, usuario.getPassword());
        assertTrue(encoder.matches(temporal, usuario.getPassword()));
        assertTrue(usuario.isDebeCambiarPassword());
        assertEquals(0, usuario.getIntentosFallidos());
        assertNull(usuario.getBloqueadoHasta());
        verify(repository).save(usuario);
    }

    @Test
    void cuentaInactivaNoGeneraNiGuardaNuevaCredencial() {
        var repository = mock(UsuarioRepository.class);
        var encoder = mock(org.springframework.security.crypto.password.PasswordEncoder.class);
        var usuario = new Usuario();
        usuario.setActivo(false);
        usuario.setPassword("hash-anterior");
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThrows(IllegalArgumentException.class, () ->
                new UsuarioAdminService(repository, encoder).restablecerContrasenaTemporal(1L));

        assertEquals("hash-anterior", usuario.getPassword());
        verifyNoInteractions(encoder);
        verify(repository, never()).save(any());
    }
}
