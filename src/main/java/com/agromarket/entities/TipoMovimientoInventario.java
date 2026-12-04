package com.agromarket.entities;

/**
 * Tipos de movimiento en el inventario agrícola del productor.
 */
public enum TipoMovimientoInventario {
    ENTRADA("Entrada"),
    SALIDA("Salida"),
    AJUSTE("Ajuste");

    private final String etiqueta;

    TipoMovimientoInventario(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
