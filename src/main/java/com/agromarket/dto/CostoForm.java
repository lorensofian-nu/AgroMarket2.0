package com.agromarket.dto;

import com.agromarket.entities.CategoriaCosto;
import com.agromarket.entities.TipoCosto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Formulario para registrar una inversión o un gasto de producción en un ciclo.
 */
public class CostoForm {

    @NotNull(message = "Debes indicar si es inversión o gasto.")
    private TipoCosto tipo = TipoCosto.GASTO;

    @NotNull(message = "Debes seleccionar una categoría.")
    private CategoriaCosto categoria;

    @NotBlank(message = "Describe el costo.")
    @Size(max = 150, message = "La descripción no puede superar los 150 caracteres.")
    private String descripcion;

    @NotNull(message = "Debes indicar el monto.")
    @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero.")
    @Digits(integer = 13, fraction = 2, message = "Usa un monto con hasta dos decimales.")
    private BigDecimal monto;

    @NotNull(message = "Debes indicar la fecha.")
    @PastOrPresent(message = "La fecha no puede ser futura.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha = LocalDate.now();

    public TipoCosto getTipo() {
        return tipo;
    }

    public void setTipo(TipoCosto tipo) {
        this.tipo = tipo;
    }

    public CategoriaCosto getCategoria() {
        return categoria;
    }

    public void setCategoria(CategoriaCosto categoria) {
        this.categoria = categoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }
}
