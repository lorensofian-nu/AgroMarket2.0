package com.agromarket.entities;

/**
 * Clasifica un costo como inversión de capital o gasto de producción del ciclo.
 */
public enum TipoCosto {
    INVERSION("Inversión"),
    GASTO("Gasto de producción");

    private final String etiqueta;

    TipoCosto(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
