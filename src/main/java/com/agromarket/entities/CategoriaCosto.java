package com.agromarket.entities;

/**
 * Categorías de inversión y gasto de producción agrícola.
 */
public enum CategoriaCosto {
    TERRENO("Terreno y adecuación"),
    MAQUINARIA("Maquinaria y herramientas"),
    INFRAESTRUCTURA("Infraestructura y riego"),
    SEMILLAS("Semillas y plántulas"),
    FERTILIZANTES("Fertilizantes y abonos"),
    AGROQUIMICOS("Control de plagas y enfermedades"),
    MANO_DE_OBRA("Mano de obra"),
    SERVICIOS("Agua, energía y servicios"),
    TRANSPORTE("Transporte"),
    EMPAQUE("Empaque y poscosecha"),
    OTROS("Otros");

    private final String etiqueta;

    CategoriaCosto(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
