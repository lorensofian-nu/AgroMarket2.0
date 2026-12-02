package com.agromarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Formulario para registrar un precio histórico agrícola.
 */
public class HistorialPrecioForm {

    @NotNull(message = "Selecciona un producto.")
    private Long productoId;

    @NotNull(message = "Ingresa el precio.")
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor que cero.")
    private BigDecimal precio;

    @NotBlank(message = "Indica la unidad de medida.")
    @Size(max = 40, message = "La unidad de medida no puede superar 40 caracteres.")
    private String unidadMedida;

    @NotBlank(message = "Indica la región de referencia.")
    @Size(max = 100, message = "La región no puede superar 100 caracteres.")
    private String region;

    @NotNull(message = "Ingresa la fecha del precio.")
    @PastOrPresent(message = "La fecha del precio no puede ser futura.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaPrecio;

    @NotBlank(message = "Indica la fuente del dato.")
    @Size(max = 150, message = "La fuente no puede superar 150 caracteres.")
    private String fuente;

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public String getUnidadMedida() {
        return unidadMedida;
    }

    public void setUnidadMedida(String unidadMedida) {
        this.unidadMedida = unidadMedida;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public LocalDate getFechaPrecio() {
        return fechaPrecio;
    }

    public void setFechaPrecio(LocalDate fechaPrecio) {
        this.fechaPrecio = fechaPrecio;
    }

    public String getFuente() {
        return fuente;
    }

    public void setFuente(String fuente) {
        this.fuente = fuente;
    }
}
