package com.agromarket.dto;

import com.agromarket.entities.CicloProduccion;

/**
 * Ciclo de cosecha junto con sus indicadores de costos y rentabilidad.
 */
public record ResumenCicloDTO(CicloProduccion ciclo, IndicadoresCostoDTO indicadores) {
}
