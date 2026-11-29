package com.ironhousegym.domain;

import java.time.LocalDate;
import java.time.Period;

/** Datos administrativos del cliente; la edad se calcula, nunca se almacena. */
public final class DatosPersonalesCliente {
    public static final String FECHA_INVALIDA = "La fecha de nacimiento debe ser válida y no puede ser futura.";
    public static final String CELULAR_INVALIDO = "El celular debe tener 9 dígitos y comenzar con 9, sin espacios ni símbolos.";
    private DatosPersonalesCliente() { }

    public static void validar(LocalDate nacimiento, String celular, boolean obligatorio) {
        if (obligatorio && nacimiento == null)
            throw new IllegalArgumentException("Ingresa la fecha de nacimiento.");
        if (nacimiento != null && (nacimiento.getYear() < 1 || nacimiento.isAfter(FechaInicioMembresia.hoy())))
            throw new IllegalArgumentException(FECHA_INVALIDA);
        if (obligatorio && (celular == null || celular.isEmpty()))
            throw new IllegalArgumentException("Ingresa el celular.");
        if (celular != null && !celular.isEmpty() && !celular.matches("9[0-9]{8}"))
            throw new IllegalArgumentException(CELULAR_INVALIDO);
    }

    public static Integer edad(LocalDate nacimiento) {
        return edad(nacimiento, FechaInicioMembresia.hoy());
    }

    public static Integer edad(LocalDate nacimiento, LocalDate hoy) {
        if (nacimiento == null || nacimiento.isAfter(hoy)) return null;
        return Period.between(nacimiento, hoy).getYears();
    }
}
