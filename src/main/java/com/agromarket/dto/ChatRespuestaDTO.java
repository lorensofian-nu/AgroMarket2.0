package com.agromarket.dto;

import java.util.List;

/**
 * Respuesta estructurada de AgroBot con texto, productos recomendados y sugerencias rápidas.
 */
public record ChatRespuestaDTO(
        String respuesta,
        List<ProductoRecomendadoDTO> productos,
        List<String> sugerencias,
        String proveedor) {
}
