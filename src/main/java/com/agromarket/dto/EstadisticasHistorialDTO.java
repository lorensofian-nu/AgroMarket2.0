package com.agromarket.dto;

import java.math.BigDecimal;

/**
 * Resumen estadístico de una serie histórica comparable de precios.
 */
public record EstadisticasHistorialDTO(
        int cantidadRegistros,
        BigDecimal precioReciente,
        BigDecimal precioPromedio,
        BigDecimal precioMinimo,
        BigDecimal precioMaximo,
        BigDecimal variacionPorcentual,
        String tendencia) {
}
