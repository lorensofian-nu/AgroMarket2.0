package com.agromarket.dto;

import com.agromarket.entities.TipoMovimientoInventario;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Formulario para registrar entradas, salidas o ajustes de existencias.
 */
public class MovimientoInventarioForm {

    @NotNull(message = "Debes seleccionar un producto.")
    private Long productoId;

    @NotNull(message = "Debes seleccionar el tipo de movimiento.")
    private TipoMovimientoInventario tipo = TipoMovimientoInventario.ENTRADA;

    @Min(value = 0, message = "La cantidad no puede ser negativa.")
    private Integer cantidad;

    @DecimalMin(value = "0", message = "El peso no puede ser negativo.")
    @Digits(integer = 12, fraction = 3, message = "Usa un peso en kg con hasta tres decimales.")
    private BigDecimal pesoKg;

    @NotBlank(message = "Debes indicar el motivo del movimiento.")
    @Size(max = 250, message = "El motivo no puede superar los 250 caracteres.")
    private String motivo;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public TipoMovimientoInventario getTipo() {
        return tipo;
    }

    public void setTipo(TipoMovimientoInventario tipo) {
        this.tipo = tipo;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getPesoKg() {
        return pesoKg;
    }

    public void setPesoKg(BigDecimal pesoKg) {
        this.pesoKg = pesoKg;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}
