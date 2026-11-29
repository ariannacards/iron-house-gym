package com.ironhousegym.service;

import com.ironhousegym.domain.VersionRutina;
import com.ironhousegym.entity.Rutina;
import com.ironhousegym.entity.Usuario;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VersionRutinaTest {
    private Rutina rutina(long id, long clienteId, Rutina origen) {
        var cliente = new Usuario(); cliente.setId(clienteId);
        var rutina = new Rutina(); rutina.setId(id); rutina.setCliente(cliente);
        rutina.setOrigen(origen); rutina.setEstructuraVersion(89);
        return rutina;
    }

    @Test void derivaVersionDeOrigenYNoDelIdNiDeEstructura() {
        var primera = rutina(7, 1, null);
        var segunda = rutina(93, 1, primera);
        var tercera = rutina(251, 1, segunda);
        assertEquals(1, VersionRutina.numero(primera));
        assertEquals(2, VersionRutina.numero(segunda));
        assertEquals(3, VersionRutina.numero(tercera));
    }

    @Test void rutinaIndependienteComienzaOtraCadenaReal() {
        assertEquals(1, VersionRutina.numero(rutina(900, 1, null)));
    }

    @Test void cicloNoInventaVersionNiEntraEnBucle() {
        var a = rutina(1, 1, null); var b = rutina(2, 1, a); a.setOrigen(b);
        assertNull(VersionRutina.numero(a));
    }

    @Test void origenDeOtroClienteNoSePresentaComoVersionValida() {
        assertNull(VersionRutina.numero(rutina(2, 1, rutina(1, 9, null))));
        assertNull(VersionRutina.numero(null));
    }

    @Test void servicioRecargaLosIdsAutorizadosAntesDeRecorrerUnOrigenSeparado() {
        var repositorio=mock(com.ironhousegym.repository.RutinaRepository.class);
        var separado=mock(Rutina.class);when(separado.getId()).thenReturn(3L);
        var manejado=rutina(3,1,rutina(2,1,rutina(1,1,null)));
        when(repositorio.findAllById(java.util.List.of(3L))).thenReturn(java.util.List.of(manejado));
        var servicio=new EntrenamientoService(null,null,repositorio,null,null,null,null,null,null);
        assertEquals(3,servicio.versionesRutinas(java.util.List.of(separado)).get(3L));
        verify(repositorio).findAllById(java.util.List.of(3L));
        verify(separado,never()).getOrigen();
    }
}
