package com.agromarket.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Formulario para enviar una solicitud comercial sobre un producto.
 */
public class SolicitudForm {

    @NotNull(message = "El producto es obligatorio.")
    private Long productoId;

    @NotNull(message = "La cantidad solicitada es obligatoria.")
    @Min(value = 1, message = "La cantidad solicitada debe ser al menos 1.")
    private Integer cantidadSolicitada;

    @Size(max = 500, message = "El mensaje no puede superar los 500 caracteres.")
    private String mensaje;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public Integer getCantidadSolicitada() {
        return cantidadSolicitada;
    }

    public void setCantidadSolicitada(Integer cantidadSolicitada) {
        this.cantidadSolicitada = cantidadSolicitada;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }
}
