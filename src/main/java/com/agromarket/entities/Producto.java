package com.agromarket.entities;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.hibernate.annotations.BatchSize;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Producto agrícola publicado por un productor en Agromarket.
 */
@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    @Column(name = "unidad_venta", nullable = false, length = 40)
    private String unidadVenta;

    @Column(name = "cantidad_disponible", nullable = false)
    private Integer cantidadDisponible;

    @Column(name = "peso_unidad_venta_gramos")
    private Integer pesoUnidadVentaGramos;

    @Column(name = "stock_fisico_gramos")
    private Long stockFisicoGramos;

    @Column(name = "stock_minimo")
    private Integer stockMinimo = 5;

    @Column(nullable = false, length = 80)
    private String departamento;

    @Column(nullable = false, length = 80)
    private String municipio;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "productor_id", nullable = false)
    private Usuario productor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoProducto estado = EstadoProducto.PENDIENTE_APROBACION;

    @Column(name = "motivo_rechazo", length = 300)
    private String motivoRechazo;

    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC, id ASC")
    @BatchSize(size = 20)
    private List<ImagenProducto> imagenes = new ArrayList<>();

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    protected void onCreate() {
        LocalDateTime ahora = LocalDateTime.now();
        if (fechaCreacion == null) {
            fechaCreacion = ahora;
        }
        fechaActualizacion = ahora;
    }

    @PreUpdate
    protected void onUpdate() {
        fechaActualizacion = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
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

    public Long getStockFisicoGramos() {
        return stockFisicoGramos;
    }

    @Transient
    public BigDecimal getStockFisicoKg() {
        return stockFisicoGramos == null ? null : BigDecimal.valueOf(stockFisicoGramos, 3).stripTrailingZeros();
    }

    @Transient
    public Existencias getExistencias() {
        return new Existencias(cantidadDisponible, stockFisicoGramos, unidadVenta);
    }

    public record Existencias(int unidades, Long gramos, String unidad) {
    }

    public void establecerStockPorPeso(int pesoUnidadGramos, long stockGramos) {
        if (pesoUnidadGramos <= 0 || stockGramos < 0) {
            throw new IllegalArgumentException("Indica un peso por unidad positivo y un peso disponible de cero o más.");
        }
        long unidades = stockGramos / pesoUnidadGramos;
        if (unidades > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("La cantidad supera el máximo de unidades de venta permitido.");
        }
        pesoUnidadVentaGramos = pesoUnidadGramos;
        stockFisicoGramos = stockGramos;
        cantidadDisponible = (int) unidades;
    }

    public void actualizarStockEnUnidades(long unidades) {
        if (unidades < 0 || unidades > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("La cantidad de unidades disponibles está fuera del rango permitido.");
        }
        if (pesoUnidadVentaGramos == null) {
            cantidadDisponible = (int) unidades;
            return;
        }
        long diferencia = unidades - cantidadDisponible;
        establecerStockPorPeso(pesoUnidadVentaGramos, stockFisicoGramos + diferencia * pesoUnidadVentaGramos);
    }

    public static long convertirKgAGramos(BigDecimal pesoKg) {
        try {
            long gramos = pesoKg.movePointRight(3).longValueExact();
            if (gramos >= 0) {
                return gramos;
            }
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Ingresa un peso válido en kg, con hasta tres decimales.", ex);
        }
        throw new IllegalArgumentException("El peso en kg debe ser de cero o más.");
    }

    public Integer getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(Integer stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    @Transient
    public int getStockMinimoEfectivo() {
        return stockMinimo != null ? stockMinimo : 5;
    }

    @Transient
    public boolean isStockBajo() {
        int disponible = cantidadDisponible != null ? cantidadDisponible : 0;
        return disponible > 0
                && disponible <= getStockMinimoEfectivo()
                && estado != EstadoProducto.INACTIVO
                && estado != EstadoProducto.RECHAZADO;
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

    public Usuario getProductor() {
        return productor;
    }

    public void setProductor(Usuario productor) {
        this.productor = productor;
    }

    public EstadoProducto getEstado() {
        return estado;
    }

    public void setEstado(EstadoProducto estado) {
        this.estado = estado;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public void setMotivoRechazo(String motivoRechazo) {
        this.motivoRechazo = motivoRechazo;
    }

    public List<ImagenProducto> getImagenes() {
        return imagenes;
    }

    public void setImagenes(List<ImagenProducto> imagenes) {
        this.imagenes = imagenes;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }
}
