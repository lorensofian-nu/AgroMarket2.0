package com.agromarket.dto;

import com.agromarket.entities.HistorialPrecio;
import com.agromarket.entities.PrediccionPrecio;
import java.util.List;

/**
 * Resultado completo de una predicción orientativa junto con su serie histórica y estadísticas.
 */
public record PrediccionResultadoDTO(
        PrediccionPrecio prediccion,
        EstadisticasHistorialDTO estadisticas,
        List<HistorialPrecio> historial) {
}
