package com.agromarket.entities;

/**
 * Motivos por los que Agromarket avisa a un usuario.
 */
public enum TipoAlerta {
    COMPRADOR_INTERESADO("Comprador interesado"),
    OPORTUNIDAD_VENTA("Oportunidad de venta"),
    SOLICITUD_RESPONDIDA("Respuesta a tu solicitud"),
    SOLICITUD_CANCELADA("Solicitud cancelada");

    private final String etiqueta;

    TipoAlerta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
