package com.agromarket.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Registro de entradas, salidas y ajustes sobre las existencias de un producto agrícola.
 */
@Entity
@Table(name = "movimientos_inventario")
public class MovimientoInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "productor_id", nullable = false)
    private Usuario productor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimientoInventario tipo;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "stock_anterior", nullable = false)
    private Integer stockAnterior;

    @Column(name = "stock_resultante", nullable = false)
    private Integer stockResultante;

    @Column(length = 40)
    private String unidad;

    @Column(name = "unidad_anterior", length = 40)
    private String unidadAnterior;

    @Column(name = "peso_anterior_gramos")
    private Long pesoAnteriorGramos;

    @Column(name = "peso_resultante_gramos")
    private Long pesoResultanteGramos;

    @Column(nullable = false, length = 250)
    private String motivo;

    @Column(length = 80)
    private String referencia;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fecha;

    @PrePersist
    protected void onCreate() {
        if (fecha == null) {
            fecha = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public Usuario getProductor() {
        return productor;
    }

    public void setProductor(Usuario productor) {
        this.productor = productor;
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

    public Integer getStockAnterior() {
        return stockAnterior;
    }

    public void setStockAnterior(Integer stockAnterior) {
        this.stockAnterior = stockAnterior;
    }

    public Integer getStockResultante() {
        return stockResultante;
    }

    public void setStockResultante(Integer stockResultante) {
        this.stockResultante = stockResultante;
    }

    public String getUnidad() {
        return unidad != null ? unidad : producto.getUnidadVenta();
    }

    public void setUnidad(String unidad) {
        this.unidad = unidad;
    }

    public String getUnidadAnterior() {
        return unidadAnterior != null ? unidadAnterior : getUnidad();
    }

    public void setUnidadAnterior(String unidadAnterior) {
        this.unidadAnterior = unidadAnterior;
    }

    public void registrarPeso(Long pesoAnteriorGramos, Long pesoResultanteGramos) {
        this.pesoAnteriorGramos = pesoAnteriorGramos;
        this.pesoResultanteGramos = pesoResultanteGramos;
    }

    @Transient
    public BigDecimal getPesoAnteriorKg() {
        return pesoAnteriorGramos == null ? null : BigDecimal.valueOf(pesoAnteriorGramos, 3).stripTrailingZeros();
    }

    @Transient
    public BigDecimal getPesoResultanteKg() {
        return pesoResultanteGramos == null ? null : BigDecimal.valueOf(pesoResultanteGramos, 3).stripTrailingZeros();
    }

    @Transient
    public BigDecimal getCambioPesoKg() {
        if (pesoAnteriorGramos == null || pesoResultanteGramos == null) {
            return null;
        }
        return BigDecimal.valueOf(Math.abs(pesoResultanteGramos - pesoAnteriorGramos), 3).stripTrailingZeros();
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String referencia) {
        this.referencia = referencia;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
