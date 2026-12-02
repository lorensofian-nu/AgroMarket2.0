package com.agromarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Parámetros para solicitar una estimación de precio futuro.
 */
public class PrediccionSolicitudForm {

    @NotNull(message = "Selecciona un producto.")
    private Long productoId;

    @NotBlank(message = "Selecciona una región.")
    private String region;

    @NotBlank(message = "Selecciona una unidad de medida.")
    private String unidadMedida;

    @NotNull(message = "Selecciona un horizonte de estimación.")
    private Integer horizonteDias = 15;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getUnidadMedida() {
        return unidadMedida;
    }

    public void setUnidadMedida(String unidadMedida) {
        this.unidadMedida = unidadMedida;
    }

    public Integer getHorizonteDias() {
        return horizonteDias;
    }

    public void setHorizonteDias(Integer horizonteDias) {
        this.horizonteDias = horizonteDias;
    }
}
