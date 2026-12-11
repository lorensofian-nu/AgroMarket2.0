package com.agromarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Formulario para registrar manualmente una venta de un ciclo (kg vendidos × precio por kg).
 */
public class VentaForm {

    @NotNull(message = "Debes indicar los kg vendidos.")
    @DecimalMin(value = "0.001", message = "Los kg vendidos deben ser mayores que cero.")
    @Digits(integer = 12, fraction = 3, message = "Usa kg con hasta tres decimales.")
    private BigDecimal kgVendidos;

    @NotNull(message = "Debes indicar el precio por kg.")
    @DecimalMin(value = "0.01", message = "El precio por kg debe ser mayor que cero.")
    @Digits(integer = 13, fraction = 2, message = "Usa un precio con hasta dos decimales.")
    private BigDecimal precioPorKg;

    @Size(max = 120, message = "El comprador no puede superar los 120 caracteres.")
    private String comprador;

    @NotNull(message = "Debes indicar la fecha.")
    @PastOrPresent(message = "La fecha no puede ser futura.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha = LocalDate.now();

    public BigDecimal getKgVendidos() {
        return kgVendidos;
    }

    public void setKgVendidos(BigDecimal kgVendidos) {
        this.kgVendidos = kgVendidos;
    }

    public BigDecimal getPrecioPorKg() {
        return precioPorKg;
    }

    public void setPrecioPorKg(BigDecimal precioPorKg) {
        this.precioPorKg = precioPorKg;
    }

    public String getComprador() {
        return comprador;
    }

    public void setComprador(String comprador) {
        this.comprador = comprador;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }
}
