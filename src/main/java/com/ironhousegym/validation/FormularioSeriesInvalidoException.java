package com.ironhousegym.validation;

public class FormularioSeriesInvalidoException extends IllegalArgumentException {
    public FormularioSeriesInvalidoException() {
        super("No pudimos leer las filas de series del formulario. Vuelve a abrir el registro de entrenamiento y agrega o quita las series con sus botones antes de enviarlo.");
    }
}
