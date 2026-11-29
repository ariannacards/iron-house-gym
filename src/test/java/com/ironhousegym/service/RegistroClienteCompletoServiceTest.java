package com.ironhousegym.service;

import com.ironhousegym.dto.RegistroClienteWizardDTO;
import com.ironhousegym.dto.RegistroUsuarioDTO;
import com.ironhousegym.entity.EstadoMembresia;
import com.ironhousegym.entity.Membresia;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.TipoMembresia;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistroClienteCompletoServiceTest {

    @Mock private UsuarioService usuarioService;
    @Mock private MembresiaService membresiaService;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private MovimientoService movimientos;

    @InjectMocks private RegistroClienteCompletoService service;

    private RegistroClienteWizardDTO datos;
    private Usuario cliente;
    private Membresia membresia;

    @BeforeEach
    void setUp() {
        datos = new RegistroClienteWizardDTO();
        datos.setNombre("Mariana López");
        datos.setDocumento("12345678");
        datos.setCorreo("Mariana@correo.com");
        datos.setTipo(TipoMembresia.MENSUAL);
        datos.setFechaInicio(LocalDate.now());datos.setFechaNacimiento(LocalDate.of(2000,1,15));datos.setCelular("987654321");
        datos.setEntrenadorId(2L);
        datos.setContrasenaTemporal("Abcdef123!XYZ");

        cliente = new Usuario();
        cliente.setId(1L);
        cliente.setCodigo("USR-001");
        cliente.setNombre("Mariana López");
        cliente.setDocumento("12345678");
        cliente.setCorreo("mariana@correo.com");
        cliente.setRol(Rol.CLIENTE);
        cliente.setActivo(true);

        Usuario entrenador = new Usuario();
        entrenador.setId(2L);
        entrenador.setCodigo("USR-002");
        entrenador.setNombre("Carlos Entrenador");
        entrenador.setCorreo("entrenador@correo.com");
        entrenador.setRol(Rol.ENTRENADOR);
        entrenador.setActivo(true);

        membresia = new Membresia();
        membresia.setCodigo("MEM-001");
        membresia.setCliente(cliente);
        membresia.setEntrenador(entrenador);
        membresia.setTipo(TipoMembresia.MENSUAL);
        membresia.setFechaInicio(LocalDate.now());
        membresia.setFechaVencimiento(LocalDate.now().plusMonths(1));
        membresia.setEstado(EstadoMembresia.VIGENTE);
    }

    @Test
    void registraCuentaYMembresiaConTemporalGeneradaServidor() {
        when(usuarioService.registrarCliente(any(RegistroUsuarioDTO.class)))
                .thenReturn("Abcdef123!XYZ");
        when(usuarioRepository.findByCorreo("mariana@correo.com"))
                .thenReturn(Optional.of(cliente));
        when(membresiaService.registrarMembresia(
                1L, 2L, TipoMembresia.MENSUAL, datos.getFechaInicio()))
                .thenReturn(membresia);

        var recepcion=new Usuario();recepcion.setRol(Rol.RECEPCION);recepcion.setCorreo("recepcion@ejemplo.test");
        when(usuarioRepository.findByCorreo(recepcion.getCorreo())).thenReturn(Optional.of(recepcion));
        RegistroClienteCompletoResultado resultado = service.registrar(datos,recepcion.getCorreo());

        assertEquals("USR-001", resultado.clienteCodigo());
        assertEquals("Mariana López", resultado.clienteNombre());
        assertEquals("MEM-001", resultado.membresiaCodigo());
        assertEquals("Plan Mensual", resultado.membresiaTipo());
        assertEquals("Abcdef123!XYZ", resultado.contrasenaTemporal());

        ArgumentCaptor<RegistroUsuarioDTO> captor = ArgumentCaptor.forClass(RegistroUsuarioDTO.class);
        verify(usuarioService).registrarCliente(captor.capture());
        assertEquals(Rol.CLIENTE, captor.getValue().getRol());
        assertEquals("12345678", captor.getValue().getDocumento());
        verify(membresiaService).registrarMembresia(
                1L, 2L, TipoMembresia.MENSUAL, datos.getFechaInicio());
    }
}
