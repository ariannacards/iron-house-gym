package com.ironhousegym.validation;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/** Evita crecimiento por índices dispersos; el presupuesto se deriva de filas recibidas. */
public final class IndicesSeries {
    private static final Pattern FILA = Pattern.compile("^series\\[([^]]*)]\\..+$");

    private IndicesSeries() { }

    public static int limite(Set<String> nombres) {
        Set<Integer> indices = new HashSet<>();
        for (String nombre : nombres) {
            var matcher = FILA.matcher(nombre);
            if (!matcher.matches()) continue;
            String valor = matcher.group(1);
            try {
                if (!valor.matches("0|[1-9][0-9]*")) throw new NumberFormatException();
                indices.add(Integer.parseInt(valor));
            } catch (NumberFormatException ex) {
                throw new FormularioSeriesInvalidoException();
            }
        }
        // Un índice enorme nunca puede pedir una lista enorme: solo se admiten 0..n-1.
        for (int i = 0; i < indices.size(); i++) {
            if (!indices.contains(i)) throw new FormularioSeriesInvalidoException();
        }
        return Math.max(1, indices.size());
    }
}
