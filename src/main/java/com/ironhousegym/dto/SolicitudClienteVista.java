package com.ironhousegym.dto;
import java.time.LocalDate;
/** Datos de la solicitud propia; no transporta actores internos ni cuentas ajenas. */
public record SolicitudClienteVista(String codigo, Long membresiaId, String membresiaCodigo,
        String estado, LocalDate fechaRegistro, LocalDate fechaDecision) { }
