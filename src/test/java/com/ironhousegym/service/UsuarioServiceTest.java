
package com.ironhousegym.service;

import com.ironhousegym.dto.CambiarPasswordDTO;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioServiceTest {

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

    private Usuario crearUsuario() {
        Usuario usuario = new Usuario();
        usuario.setCodigo("USR-001");
        usuario.setNombre("Persona Fixture");
        usuario.setCorreo("persona.fixture@example.test");
        usuario.setPassword("hash-temporal");
        usuario.setDebeCambiarPassword(true);
        usuario.setIntentosFallidos(2);

        return usuario;
    }

    private CambiarPasswordDTO crearDatos(
            String actual,
            String nueva,
            String confirmar) {

        CambiarPasswordDTO datos = new CambiarPasswordDTO();
        datos.setPasswordActual(actual);
        datos.setPasswordNueva(nueva);
        datos.setConfirmarPassword(confirmar);

        return datos;
    }

    @Test
    void CP01_cambiarPasswordCorrectamente() {
        // ARRANGE: preparar los datos
        Usuario usuario = crearUsuario();

        when(usuarioRepository.findByCorreo(
                "persona.fixture@example.test"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches(
                "Temporal123!", "hash-temporal"))
                .thenReturn(true);

        when(passwordEncoder.matches(
                "NuevaSegura123!", "hash-temporal"))
                .thenReturn(false);

        when(passwordEncoder.encode("NuevaSegura123!"))
                .thenReturn("hash-nueva");

        CambiarPasswordDTO datos = crearDatos(
                "Temporal123!",
                "NuevaSegura123!",
                "NuevaSegura123!"
        );

        // ACT: ejecutar la operación
        usuarioService.cambiarPassword(
                "persona.fixture@example.test", datos
        );

        // ASSERT: comprobar cada resultado
        assertEquals("hash-nueva", usuario.getPassword());
        assertFalse(usuario.isDebeCambiarPassword());
        assertEquals(0, usuario.getIntentosFallidos());

        verify(usuarioRepository).save(usuario);
        verify(passwordEncoder).encode("NuevaSegura123!");
    }

    @Test
    void CP02_rechazarPasswordActualIncorrecta() {
        // ARRANGE
        Usuario usuario = crearUsuario();

        when(usuarioRepository.findByCorreo(
                "persona.fixture@example.test"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches(
                "Incorrecta123!", "hash-temporal"))
                .thenReturn(false);

        CambiarPasswordDTO datos = crearDatos(
                "Incorrecta123!",
                "NuevaSegura123!",
                "NuevaSegura123!"
        );

        // ACT y ASSERT
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.cambiarPassword(
                        "persona.fixture@example.test", datos)
        );

        assertEquals(
                "La contraseña actual es incorrecta.",
                error.getMessage()
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void CP03_rechazarConfirmacionDiferente() {
        // ARRANGE
        Usuario usuario = crearUsuario();

        when(usuarioRepository.findByCorreo(
                "persona.fixture@example.test"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches(
                "Temporal123!", "hash-temporal"))
                .thenReturn(true);

        CambiarPasswordDTO datos = crearDatos(
                "Temporal123!",
                "NuevaSegura123!",
                "OtraSegura123!"
        );

        // ACT y ASSERT
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.cambiarPassword(
                        "persona.fixture@example.test", datos)
        );

        assertEquals(
                "Las contraseñas nuevas no coinciden.",
                error.getMessage()
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void CP04_rechazarPasswordIgualALaActual() {
        // ARRANGE
        Usuario usuario = crearUsuario();

        when(usuarioRepository.findByCorreo(
                "persona.fixture@example.test"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches(
                "TemporalDeNube!7", "hash-temporal"))
                .thenReturn(true);

        CambiarPasswordDTO datos = crearDatos(
                "TemporalDeNube!7",
                "TemporalDeNube!7",
                "TemporalDeNube!7"
        );

        // ACT y ASSERT
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.cambiarPassword(
                        "persona.fixture@example.test", datos)
        );

        assertEquals(
                "La nueva contraseña debe ser diferente de la actual.",
                error.getMessage()
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void CP05_rechazarUsuarioInexistente() {
        // ARRANGE
        when(usuarioRepository.findByCorreo(
                "persona.fixture@example.test"))
                .thenReturn(Optional.empty());

        CambiarPasswordDTO datos = crearDatos(
                "Temporal123!",
                "NuevaSegura123!",
                "NuevaSegura123!"
        );

        // ACT y ASSERT
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.cambiarPassword(
                        "persona.fixture@example.test", datos)
        );

        assertEquals(
                "No se encontró el usuario.",
                error.getMessage()
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }
}
