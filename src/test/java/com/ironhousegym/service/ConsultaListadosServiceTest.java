package com.ironhousegym.service;
import com.ironhousegym.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsultaListadosServiceTest {
    UsuarioRepository usuarios;ConsultaListadosService service;
    @BeforeEach @SuppressWarnings("unchecked") void preparar(){
        usuarios=mock(UsuarioRepository.class);
        when(usuarios.findAll(any(Specification.class),any(Pageable.class))).thenReturn(Page.empty());
        service=new ConsultaListadosService(usuarios,mock(MembresiaRepository.class),mock(SolicitudBajaRepository.class),mock(TipoMembresiaCatalogoRepository.class));
    }
    @Test void RF06_sinFiltrosNoConvierteEstadoNuloEnBooleano(){assertNotNull(service.usuarios(null,null,null,0,20));}
    @Test void RF15_todosLosEstadosSeAceptanSinFiltroBooleano(){assertNotNull(service.clientes("","TODOS",0,20));}
    @Test void RF15_filtroDeCuentaInactivaConservaConsulta(){assertNotNull(service.clientes("Ana","INACTIVO",0,20));}
    @Test void tamanoExcesivoNoConsultaRepositorio(){clearInvocations(usuarios);assertThrows(IllegalArgumentException.class,()->service.usuarios("","TODOS","TODOS",0,101));verifyNoInteractions(usuarios);}
}
