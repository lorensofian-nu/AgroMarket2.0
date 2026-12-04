package com.agromarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Formulario para crear o editar un producto agrícola.
 */
public class ProductoForm {

    @NotBlank(message = "El nombre del producto es obligatorio.")
    @Size(max = 120, message = "El nombre no puede superar los 120 caracteres.")
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria.")
    @Size(max = 1000, message = "La descripción no puede superar los 1000 caracteres.")
    private String descripcion;

    @NotNull(message = "Debes seleccionar una categoría.")
    private Long categoriaId;

    @NotNull(message = "El precio es obligatorio.")
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor que cero.")
    private BigDecimal precio;

    @NotBlank(message = "La unidad de venta es obligatoria.")
    @Size(max = 40, message = "La unidad de venta no puede superar los 40 caracteres.")
    private String unidadVenta;

    @Min(value = 0, message = "La cantidad disponible no puede ser negativa.")
    private Integer cantidadDisponible;

    @Min(value = 1, message = "El peso por unidad debe ser de al menos 1 gramo.")
    private Integer pesoUnidadVentaGramos;

    @DecimalMin(value = "0", message = "El peso disponible no puede ser negativo.")
    @Digits(integer = 12, fraction = 3, message = "Usa un peso en kg con hasta tres decimales.")
    private BigDecimal stockFisicoKg;

    @Min(value = 0, message = "El stock mínimo no puede ser negativo.")
    private Integer stockMinimo = 5;

    @NotBlank(message = "El departamento es obligatorio.")
    @Size(max = 80, message = "El departamento no puede superar los 80 caracteres.")
    private String departamento;

    @NotBlank(message = "El municipio es obligatorio.")
    @Size(max = 80, message = "El municipio no puede superar los 80 caracteres.")
    private String municipio;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public String getUnidadVenta() {
        return unidadVenta;
    }

    public void setUnidadVenta(String unidadVenta) {
        this.unidadVenta = unidadVenta;
    }

    public Integer getCantidadDisponible() {
        return cantidadDisponible;
    }

    public void setCantidadDisponible(Integer cantidadDisponible) {
        this.cantidadDisponible = cantidadDisponible;
    }

    public Integer getPesoUnidadVentaGramos() {
        return pesoUnidadVentaGramos;
    }

    public void setPesoUnidadVentaGramos(Integer pesoUnidadVentaGramos) {
        this.pesoUnidadVentaGramos = pesoUnidadVentaGramos;
    }

    public BigDecimal getStockFisicoKg() {
        return stockFisicoKg;
    }

    public void setStockFisicoKg(BigDecimal stockFisicoKg) {
        this.stockFisicoKg = stockFisicoKg;
    }

    public Integer getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(Integer stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    public String getDepartamento() {
        return departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
    }

    public String getMunicipio() {
        return municipio;
    }

    public void setMunicipio(String municipio) {
        this.municipio = municipio;
    }
}
