package com.ironhousegym.validation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Errores de resultados reales asociados a los campos del formulario. */
public class SeriesRealesInvalidasException extends IllegalArgumentException {
    private final Map<String, String> errores;

    public SeriesRealesInvalidasException(Map<String, String> errores) {
        super("Revisa los campos indicados.");
        this.errores = Collections.unmodifiableMap(new LinkedHashMap<>(errores));
    }

    public Map<String, String> getErrores() { return errores; }
}
