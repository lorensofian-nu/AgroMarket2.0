package com.agromarket.dto;

/**
 * Resumen global de costos y rentabilidad de todos los ciclos de un productor.
 */
public record ResumenCostosDTO(long ciclosActivos, long ciclosCerrados, IndicadoresCostoDTO indicadores) {
}
