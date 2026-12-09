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
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Venta asociada a un ciclo de cosecha. Puede registrarse manualmente o crearse al aceptar una solicitud.
 */
@Entity
@Table(name = "ventas_ciclo")
public class VentaCiclo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ciclo_id", nullable = false)
    private CicloProduccion ciclo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrigenVenta origen;

    /** Kg vendidos; null en ventas automáticas de productos sin peso por unidad configurado. */
    @Column(name = "kg_vendidos", precision = 25, scale = 3)
    private BigDecimal kgVendidos;

    @Column(name = "precio_por_kg", precision = 25, scale = 2)
    private BigDecimal precioPorKg;

    @Column(name = "monto_total", nullable = false, precision = 25, scale = 2)
    private BigDecimal montoTotal;

    @Column(length = 120)
    private String comprador;

    @Column(nullable = false)
    private LocalDate fecha;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitud_id", unique = true)
    private Solicitud solicitud;

    public boolean isManual() {
        return origen == OrigenVenta.MANUAL;
    }

    public Long getId() {
        return id;
    }

    public CicloProduccion getCiclo() {
        return ciclo;
    }

    public void setCiclo(CicloProduccion ciclo) {
        this.ciclo = ciclo;
    }

    public OrigenVenta getOrigen() {
        return origen;
    }

    public void setOrigen(OrigenVenta origen) {
        this.origen = origen;
    }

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

    public BigDecimal getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(BigDecimal montoTotal) {
        this.montoTotal = montoTotal;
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

    public Solicitud getSolicitud() {
        return solicitud;
    }

    public void setSolicitud(Solicitud solicitud) {
        this.solicitud = solicitud;
    }
}
