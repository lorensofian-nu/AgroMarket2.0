package com.agromarket.dto;

import java.math.BigDecimal;

/**
 * Indicadores económicos de uno o varios ciclos de cosecha.
 * Los campos que dependen de un divisor en cero ({@code costoPorKg}, {@code precioPromedioKg},
 * {@code rentabilidadPorcentaje}, {@code margenPorcentaje}) son null cuando no se pueden calcular.
 */
public record IndicadoresCostoDTO(
        BigDecimal totalInversion,
        BigDecimal totalGastos,
        BigDecimal costoTotal,
        BigDecimal kgCosechados,
        BigDecimal costoPorKg,
        BigDecimal kgVendidos,
        BigDecimal ingresos,
        BigDecimal precioPromedioKg,
        BigDecimal ganancia,
        BigDecimal rentabilidadPorcentaje,
        BigDecimal margenPorcentaje) {

    public boolean isRentable() {
        return ganancia.signum() > 0;
    }
}
