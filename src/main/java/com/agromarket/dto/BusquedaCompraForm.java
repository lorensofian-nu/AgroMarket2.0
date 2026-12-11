package com.agromarket.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Formulario con el que un comprador cuenta qué producto necesita.
 */
public class BusquedaCompraForm {

    @NotBlank(message = "Escribe el producto que buscas.")
    @Size(max = 80, message = "El producto no puede superar los 80 caracteres.")
    private String producto;

    @NotNull(message = "La cantidad es obligatoria.")
    @Min(value = 1, message = "La cantidad debe ser al menos 1.")
    private Integer cantidad;

    @NotBlank(message = "La unidad es obligatoria.")
    @Size(max = 40, message = "La unidad no puede superar los 40 caracteres.")
    private String unidad = "kg";

    @Size(max = 80, message = "El departamento no puede superar los 80 caracteres.")
    private String departamento;

    public String getProducto() {
        return producto;
    }

    public void setProducto(String producto) {
        this.producto = producto;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public String getUnidad() {
        return unidad;
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }

    public String getDepartamento() {
        return departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
    }
}
