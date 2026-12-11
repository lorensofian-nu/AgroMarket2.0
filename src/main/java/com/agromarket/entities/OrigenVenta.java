package com.agromarket.entities;

/**
 * Origen de una venta asociada a un ciclo de cosecha.
 */
public enum OrigenVenta {
    MANUAL("Manual"),
    SOLICITUD("Solicitud aceptada");

    private final String etiqueta;

    OrigenVenta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
