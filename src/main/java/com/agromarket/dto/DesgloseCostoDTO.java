package com.agromarket.dto;

import com.agromarket.entities.CategoriaCosto;
import java.math.BigDecimal;

/**
 * Monto acumulado de una categoría de costo y su participación porcentual en el costo total.
 */
public record DesgloseCostoDTO(CategoriaCosto categoria, BigDecimal monto, BigDecimal porcentaje) {
}
