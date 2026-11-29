package com.ironhousegym.dto;

import java.time.LocalDate;

/** Proyección sin operaciones de escritura; mantiene literalmente el estado legado. */
public interface SolicitudBajaHistorica {
    Long getId();
    String getCodigo();
    String getEstadoOriginal();
    String getMotivo();
    String getMembresiaCodigo();
    String getClienteNombre();
    String getRegistradaPor();
    String getDecididaPor();
    LocalDate getFechaRegistro();
    LocalDate getFechaDecision();
}
