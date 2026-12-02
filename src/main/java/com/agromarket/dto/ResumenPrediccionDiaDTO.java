package com.agromarket.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Tarjeta resumen con la estimación orientativa calculada para el día actual.
 */
public record ResumenPrediccionDiaDTO(
        Long productoId,
        String nombreProducto,
        String region,
        String unidadMedida,
        LocalDate fechaHoy,
        BigDecimal precioReciente,
        BigDecimal precioEstimadoHoy,
        BigDecimal variacionPorcentual,
        String tendencia,
        int cantidadDatos,
        boolean datosSuficientes) {
}
