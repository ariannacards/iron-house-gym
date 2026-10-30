
package com.ironhousegym.entity;

public enum TipoMembresia {

    MENSUAL(1, "Plan Mensual"),
    TRIMESTRAL(3, "Plan Trimestral"),
    SEMESTRAL(6, "Plan Semestral"),
    ANUAL(12, "Plan Anual");

    private final int meses;
    private final String etiqueta;

    TipoMembresia(int meses, String etiqueta) {
        this.meses = meses;
        this.etiqueta = etiqueta;
    }

    public int getMeses() {
        return meses;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
