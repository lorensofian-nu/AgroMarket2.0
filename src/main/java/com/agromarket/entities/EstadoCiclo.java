package com.agromarket.entities;

/**
 * Estado de un ciclo de cosecha: abierto para registrar costos y ventas, o cerrado.
 */
public enum EstadoCiclo {
    ACTIVO("Activo"),
    CERRADO("Cerrado");

    private final String etiqueta;

    EstadoCiclo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
