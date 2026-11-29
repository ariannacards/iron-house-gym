package com.ironhousegym.service;

import com.ironhousegym.controller.ModulosController;
import com.ironhousegym.dto.PaginaAuditoria;
import com.ironhousegym.entity.Movimiento;
import com.ironhousegym.repository.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Page;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditoriaPresentacionTest {
    @Test void consultaAdministrativaMantieneBajasYExcluyeEntrenamientos() {
        var repo = mock(MovimientoRepository.class);
        var servicio = new AuditoriaConsultaService(repo);
        when(repo.ultimoId()).thenReturn(50L);
        when(repo.buscarHistoricoPorAcciones(anyString(), isNull(), isNull(), eq(50L), anyList(), any()))
                .thenReturn(Page.empty());
        servicio.consultar("", null, null, 0, 20, null, "administrativas", "");
        verify(repo).buscarHistoricoPorAcciones(eq("%%"), isNull(), isNull(), eq(50L),
                argThat(a -> a.containsAll(List.of("BAJA_SOLICITADA", "BAJA_APROBADA", "COMUNICADO_PUBLICADO", "TIPO_ACTIVADO"))
                        && !a.contains("ENTRENAMIENTO_CONFIRMADO") && !a.contains("RUTINA_PUBLICADA")), any());
        verify(repo, never()).buscarHistorico(anyString(), any(), any(), anyLong(), any());
        verify(repo, never()).deleteAll();
    }

    @Test void filtroDeOperacionNoPuedeReabrirEventosTecnicos() {
        var repo = mock(MovimientoRepository.class);
        when(repo.buscarHistoricoPorAcciones(anyString(), isNull(), isNull(), eq(10L), anyList(), any()))
                .thenReturn(Page.empty());
        new AuditoriaConsultaService(repo).consultar("", null, null, 0, 20, 10L,
                "administrativas", "RUTINA_PUBLICADA");
        verify(repo).buscarHistoricoPorAcciones(eq("%%"), isNull(), isNull(), eq(10L),
                eq(List.of("SIN_COINCIDENCIAS")), any());
    }

    @ParameterizedTest @ValueSource(strings={"todas","operativas","administrativas","otro"})
    void enlacesAntiguosYManipuladosConservanFiltroAdministrativo(String ambito) {
        var servicio = mock(AuditoriaConsultaService.class);
        when(servicio.consultar("",null,null,0,20,null,"administrativas",""))
                .thenReturn(new PaginaAuditoria(Page.empty(), 50L));
        var controlador = new ModulosController(null,null,null,servicio);
        var modelo = new ExtendedModelMap();
        assertEquals("movimientos",controlador.movimientos("",null,null,0,20,null,ambito,"",modelo));
        assertEquals("administrativas", modelo.get("ambito"));
    }

    @Test void detalleTecnicoNoSePresentaNiSeElimina() {
        var repo = mock(MovimientoRepository.class);
        when(repo.findById(9L)).thenReturn(Optional.of(new Movimiento("Actor", "RUTINA_PUBLICADA", "Histórico")));
        var controlador = new ModulosController(null,null,repo,new AuditoriaConsultaService(repo));
        assertThrows(ResponseStatusException.class, () -> controlador.movimiento(9L,new ExtendedModelMap()));
        verify(repo, never()).deleteById(anyLong());
    }

    @Test void consultaTecnicaExistenteSigueDisponibleEnServicio() {
        var repo = mock(MovimientoRepository.class);
        when(repo.buscarHistorico(anyString(), isNull(), isNull(), eq(7L), any())).thenReturn(Page.empty());
        new AuditoriaConsultaService(repo).consultar("",null,null,0,20,7L);
        verify(repo).buscarHistorico(eq("%%"), isNull(), isNull(), eq(7L), any());
    }
}
