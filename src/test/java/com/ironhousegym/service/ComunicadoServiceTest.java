package com.ironhousegym.service;
import com.ironhousegym.dto.ComunicadoForm;
import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ComunicadoServiceTest {
    ComunicadoRepository repository; UsuarioRepository usuarios; MovimientoService movimientos;
    ComunicadoService service; Usuario admin,cliente;
    @BeforeEach void preparar(){
        repository=mock(ComunicadoRepository.class);usuarios=mock(UsuarioRepository.class);movimientos=mock(MovimientoService.class);
        service=new ComunicadoService(repository,usuarios,movimientos);
        admin=usuario(1L,Rol.ADMINISTRADOR);cliente=usuario(2L,Rol.CLIENTE);
        when(usuarios.findByCorreo(admin.getCorreo())).thenReturn(Optional.of(admin));
        when(usuarios.findByCorreo(cliente.getCorreo())).thenReturn(Optional.of(cliente));
    }
    Usuario usuario(Long id,Rol rol){var u=new Usuario();u.setId(id);u.setCorreo("actor"+id+"@ejemplo.test");u.setRol(rol);u.setActivo(true);return u;}
    ComunicadoForm datos(){var f=new ComunicadoForm();f.setTitulo("Horario de feriado");f.setContenido("Atención de 8 a 12 horas.");f.setFechaReferencia(LocalDate.now().plusDays(10));return f;}
    @Test void RF48_clienteNoPublica(){assertThrows(AccessDeniedException.class,()->service.publicar(datos(),cliente.getCorreo()));verifyNoInteractions(repository,movimientos);}
    @Test void RF48_tituloVacioNoGuarda(){var f=datos();f.setTitulo(" ");assertThrows(IllegalArgumentException.class,()->service.publicar(f,admin.getCorreo()));verifyNoInteractions(repository,movimientos);}
    @Test void RF48_fechaFuturaSePublicaSinPush(){var c=service.publicar(datos(),admin.getCorreo());assertEquals(EstadoComunicado.PUBLICADO,c.getEstado());assertSame(admin,c.getAutor());assertTrue(c.getFechaReferencia().isAfter(LocalDate.now()));assertNotNull(c.getFechaPublicacion());verify(repository).saveAndFlush(c);verify(movimientos).registrarComo(eq(admin.getCorreo()),eq("COMUNICADO_PUBLICADO"),anyString());}
    @Test void RF48_falloDeEscrituraNoRegistraExito(){doThrow(new org.springframework.dao.DataIntegrityViolationException("fallo sintético")).when(repository).saveAndFlush(any());assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->service.publicar(datos(),admin.getCorreo()));verifyNoInteractions(movimientos);}
    Comunicado existente(EstadoComunicado estado){var c=new Comunicado();c.setAutor(admin);c.setTitulo("Anterior");c.setContenido("Contenido anterior");c.setEstado(estado);c.setFechaPublicacion(LocalDateTime.of(2026,1,1,8,0));when(repository.findById(9L)).thenReturn(Optional.of(c));return c;}
    @Test void RF49_retiroConservaRegistroYAudita(){var c=existente(EstadoComunicado.PUBLICADO);service.retirar(9L,admin.getCorreo());assertEquals(EstadoComunicado.RETIRADO,c.getEstado());assertNotNull(c.getRetiradoEn());verify(repository,never()).delete(any());verify(movimientos).registrarComo(admin.getCorreo(),"COMUNICADO_RETIRADO","Comunicado #9");}
    @Test void RF49_editarNoRepublicaRetiradoNiCambiaAutorFechaInicial(){var c=existente(EstadoComunicado.RETIRADO);var fecha=c.getFechaPublicacion();service.actualizar(9L,datos(),admin.getCorreo());assertEquals(EstadoComunicado.RETIRADO,c.getEstado());assertEquals(fecha,c.getFechaPublicacion());assertSame(admin,c.getAutor());}
    @Test void RF50_clienteNoLeeRetiradoPorId(){existente(EstadoComunicado.RETIRADO);var ex=assertThrows(ResponseStatusException.class,()->service.consultar(9L,cliente.getCorreo()));assertEquals(404,ex.getStatusCode().value());}
    @Test void RF50_clienteListaSoloPublicados(){when(repository.findByEstadoOrderByFechaPublicacionDescIdDesc(eq(EstadoComunicado.PUBLICADO),any())).thenReturn(Page.empty());service.listar(cliente.getCorreo(),0,20);verify(repository,never()).findAllByOrderByFechaPublicacionDescIdDesc(any());}
    @Test void RF50_paginaInvalidaNoConsulta(){assertThrows(IllegalArgumentException.class,()->service.listar(cliente.getCorreo(),-1,20));verifyNoInteractions(repository);}
}
