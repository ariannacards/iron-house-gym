package com.ironhousegym.service;

import java.time.LocalDate;

public record RegistroClienteCompletoResultado(
        String clienteCodigo,
        String clienteNombre,
        String clienteCorreo,
        String membresiaCodigo,
        String membresiaTipo,
        LocalDate fechaVencimiento,
        String contrasenaTemporal) {
}
