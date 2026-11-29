package com.ironhousegym.domain;

import com.ironhousegym.entity.Rutina;
import java.util.HashSet;

/** Número de versión derivado únicamente de la cadena persistida de origen. */
public final class VersionRutina {
    private VersionRutina() { }

    public static Integer numero(Rutina rutina) {
        if (rutina == null || rutina.getCliente() == null) return null;
        var clienteId = rutina.getCliente().getId();
        var vistos = new HashSet<Long>();
        int numero = 0;
        for (var actual = rutina; actual != null; actual = actual.getOrigen()) {
            if (actual.getId() == null || !vistos.add(actual.getId())
                    || actual.getCliente() == null
                    || !java.util.Objects.equals(clienteId, actual.getCliente().getId())) return null;
            numero++;
        }
        return numero;
    }
}
