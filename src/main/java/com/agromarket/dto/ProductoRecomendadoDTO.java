package com.agromarket.dto;

import java.math.BigDecimal;

/**
 * Tarjeta compacta de producto recomendado devuelta dentro de la respuesta del chat.
 */
public record ProductoRecomendadoDTO(
        Long id,
        String nombre,
        String categoria,
        BigDecimal precio,
        String unidadVenta,
        String ubicacion,
        Integer cantidadDisponible,
        String url) {
}
