package com.agromarket.dto;

import java.math.BigDecimal;

/**
 * Punto de la gráfica de resultados: fecha del registro histórico y su precio.
 * Se construye en el controlador porque Spring EL no permite instanciar tipos desde la plantilla.
 */
public record PuntoPrecioDTO(String fecha, BigDecimal precio) {
}
