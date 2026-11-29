
package com.ironhousegym.service;

import com.ironhousegym.dto.RegistroUsuarioDTO;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class UsuarioServiceRegistroTest {

    private UsuarioRepository usuarioRepository;
    private PasswordEncoder passwordEncoder;
    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);

        usuarioService = new UsuarioService(
                usuarioRepository,
                passwordEncoder
        );
    }

    private RegistroUsuarioDTO datosUsuario(
            String nombre, String correo, Rol rol) {

        RegistroUsuarioDTO datos = new RegistroUsuarioDTO();
        datos.setNombre(nombre);
        datos.setCorreo(correo);
        datos.setRol(rol);
        return datos;
    }

    @Test
    void CP01_registrarUsuarioCorrectamente() {
        // ARRANGE
        String correo = "recepcion@ironhousegym.com";

        when(usuarioRepository.existsByCorreo(correo))
                .thenReturn(false);

        when(usuarioRepository.siguienteNumeroCodigo()).thenReturn(1L);
        when(usuarioRepository.existsByCodigo("USR-001"))
                .thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenAnswer(invocacion ->
                        "HASH-" + invocacion.getArgument(0));

        RegistroUsuarioDTO datos = datosUsuario(
                "  Ana Torres  ",
                "RECEPCION@IRONHOUSEGYM.COM",
                Rol.RECEPCION
        );

        // ACT
        String passwordTemporal =
                usuarioService.registrarUsuario(datos);

        // ASSERT
        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository).save(captor.capture());

        Usuario guardado = captor.getValue();

        assertEquals(20, passwordTemporal.length());
        assertEquals("Ana Torres", guardado.getNombre());
        assertEquals(correo, guardado.getCorreo());
        assertEquals(Rol.RECEPCION, guardado.getRol());
        assertTrue(guardado.isActivo());
        assertTrue(guardado.isDebeCambiarPassword());
        assertEquals(0, guardado.getIntentosFallidos());
        assertEquals(
                "HASH-" + passwordTemporal,
                guardado.getPassword()
        );
    }

    @Test
    void CP02_rechazarCorreoDuplicado() {
        // ARRANGE
        String correo = "recepcion@ironhousegym.com";

        when(usuarioRepository.existsByCorreo(correo))
                .thenReturn(true);

        RegistroUsuarioDTO datos = datosUsuario(
                "Ana Torres",
                correo,
                Rol.RECEPCION
        );

        // ACT y ASSERT
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.registrarUsuario(datos)
        );

        assertEquals(
                "Ya existe un usuario con ese correo electrónico.",
                error.getMessage()
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void CP03_rechazarRolNoPermitido() {
        // ARRANGE
        RegistroUsuarioDTO datos = datosUsuario(
                "Ana Torres",
                "admin@ironhousegym.com",
                Rol.ADMINISTRADOR
        );

        // ACT y ASSERT
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.registrarUsuario(datos)
        );

        assertEquals(
                "Solo se permite registrar usuarios de Recepción o Entrenador.",
                error.getMessage()
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(passwordEncoder, never()).encode(anyString());
    }
}
