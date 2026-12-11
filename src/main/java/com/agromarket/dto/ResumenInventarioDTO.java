package com.agromarket.dto;

/**
 * Indicadores consolidados del inventario agrícola de un productor.
 */
public record ResumenInventarioDTO(
        long totalProductos,
        long unidadesTotales,
        long productosDisponibles,
        long productosStockBajo,
        long productosAgotados,
        long totalEntradas,
        long totalSalidas) {
}
