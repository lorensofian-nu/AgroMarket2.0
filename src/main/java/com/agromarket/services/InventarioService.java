package com.agromarket.services;

import com.agromarket.dto.MovimientoInventarioForm;
import com.agromarket.dto.ResumenInventarioDTO;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.MovimientoInventario;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Producto.Existencias;
import com.agromarket.entities.TipoMovimientoInventario;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.MovimientoInventarioRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.UsuarioRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio para el control de inventario agrícola: existencias, entradas, salidas y alertas.
 */
@Service
public class InventarioService {

    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final UsuarioRepository usuarioRepository;

    public InventarioService(
            ProductoRepository productoRepository,
            MovimientoInventarioRepository movimientoRepository,
            UsuarioRepository usuarioRepository) {
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<Producto> listarProductosProductor(String correoProductor) {
        Usuario productor = buscarUsuario(correoProductor);
        return productoRepository.findByProductorIdOrderByFechaCreacionDesc(productor.getId());
    }

    @Transactional(readOnly = true)
    public List<Producto> filtrarInventario(
            List<Producto> productos,
            Long categoriaId,
            String nivelStock,
            String busqueda) {
        String termino = busqueda == null ? "" : busqueda.trim().toLowerCase(Locale.ROOT);
        String nivel = nivelStock == null ? "" : nivelStock.trim().toUpperCase(Locale.ROOT);

        return productos.stream()
                .filter(p -> categoriaId == null || p.getCategoria().getId().equals(categoriaId))
                .filter(p -> termino.isEmpty() || p.getNombre().toLowerCase(Locale.ROOT).contains(termino))
                .filter(p -> coincideNivelStock(p, nivel))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumenInventarioDTO obtenerResumen(String correoProductor, List<Producto> productos) {
        Usuario productor = buscarUsuario(correoProductor);
        long totalProductos = productos.size();
        long unidadesTotales = productos.stream()
                .mapToLong(p -> p.getCantidadDisponible() != null ? p.getCantidadDisponible() : 0)
                .sum();
        long disponibles = productos.stream()
                .filter(p -> p.getEstado() == EstadoProducto.DISPONIBLE && p.getCantidadDisponible() > 0)
                .count();
        long stockBajo = productos.stream()
                .filter(Producto::isStockBajo)
                .count();
        long agotados = productos.stream()
                .filter(p -> p.getCantidadDisponible() == 0 || p.getEstado() == EstadoProducto.AGOTADO)
                .count();
        long totalEntradas = movimientoRepository.countByProductorIdAndTipo(
                productor.getId(), TipoMovimientoInventario.ENTRADA);
        long totalSalidas = movimientoRepository.countByProductorIdAndTipo(
                productor.getId(), TipoMovimientoInventario.SALIDA);

        return new ResumenInventarioDTO(
                totalProductos,
                unidadesTotales,
                disponibles,
                stockBajo,
                agotados,
                totalEntradas,
                totalSalidas);
    }

    @Transactional(readOnly = true)
    public List<MovimientoInventario> listarMovimientos(
            String correoProductor,
            Long productoId,
            TipoMovimientoInventario tipo) {
        Usuario productor = buscarUsuario(correoProductor);
        if (productoId != null) {
            productoRepository.findByIdAndProductorId(productoId, productor.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado o sin permisos."));
        }
        return movimientoRepository.buscarPorProductorConFiltros(productor.getId(), productoId, tipo);
    }

    /**
     * Registra una entrada, salida o ajuste manual sobre las existencias de un producto del productor.
     */
    @Transactional
    public MovimientoInventario registrarMovimiento(String correoProductor, MovimientoInventarioForm form) {
        Usuario productor = buscarUsuario(correoProductor);
        Producto producto = productoRepository.buscarPropioParaActualizar(form.getProductoId(), productor.getId())
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado o sin permisos para modificarlo."));

        if (form.getTipo() == null) {
            throw new IllegalArgumentException("Debes seleccionar el tipo de movimiento.");
        }
        String motivo = form.getMotivo() != null ? form.getMotivo().trim() : "";
        if (motivo.isEmpty()) {
            throw new IllegalArgumentException("Debes indicar el motivo del movimiento.");
        }

        Existencias anterior = producto.getExistencias();
        boolean enKg = form.getPesoKg() != null;
        if (enKg == (form.getCantidad() != null)) {
            throw new IllegalArgumentException("Indica una cantidad en unidades de venta o un peso en kg.");
        }
        if (enKg && anterior.gramos() == null) {
            throw new IllegalArgumentException("Configura el peso por unidad del producto para registrar movimientos en kg.");
        }

        long stockActual = enKg ? anterior.gramos() : anterior.unidades();
        long cantidad = enKg ? Producto.convertirKgAGramos(form.getPesoKg()) : form.getCantidad();
        String unidad = enKg ? "kg" : producto.getUnidadVenta();
        long stockNuevo = calcularStockResultante(form.getTipo(), stockActual, cantidad, unidad, enKg);
        if (enKg) {
            producto.establecerStockPorPeso(producto.getPesoUnidadVentaGramos(), stockNuevo);
        } else {
            producto.actualizarStockEnUnidades(stockNuevo);
        }
        sincronizarEstadoPorStock(producto, producto.getCantidadDisponible());
        productoRepository.save(producto);
        return registrarMovimientoSistema(producto, form.getTipo(), anterior, motivo, "MANUAL");
    }

    /**
     * Actualiza el umbral de stock mínimo de un producto del productor.
     */
    @Transactional
    public Producto actualizarStockMinimo(Long productoId, String correoProductor, Integer stockMinimo) {
        if (stockMinimo == null || stockMinimo < 0) {
            throw new IllegalArgumentException("El stock mínimo no puede ser negativo.");
        }
        Usuario productor = buscarUsuario(correoProductor);
        Producto producto = productoRepository.buscarPropioParaActualizar(productoId, productor.getId())
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado o sin permisos para modificarlo."));
        producto.setStockMinimo(stockMinimo);
        return productoRepository.save(producto);
    }

    /**
     * Registra movimientos generados automáticamente por flujos del sistema (publicación, edición o solicitudes).
     */
    @Transactional
    public MovimientoInventario registrarMovimientoSistema(
            Producto producto,
            TipoMovimientoInventario tipo,
            Existencias anterior,
            String motivo,
            String referencia) {
        Existencias actual = producto.getExistencias();
        if (anterior.equals(actual)) {
            return null;
        }
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto);
        movimiento.setProductor(producto.getProductor());
        movimiento.setTipo(tipo);
        movimiento.setCantidad(Math.abs(actual.unidades() - anterior.unidades()));
        movimiento.setStockAnterior(anterior.unidades());
        movimiento.setStockResultante(actual.unidades());
        movimiento.setUnidad(producto.getUnidadVenta());
        movimiento.setUnidadAnterior(anterior.unidad());
        movimiento.registrarPeso(anterior.gramos(), actual.gramos());
        movimiento.setMotivo(motivo);
        movimiento.setReferencia(referencia);
        return movimientoRepository.save(movimiento);
    }

    @Transactional
    public void conservarUnidadHistorica(Producto producto) {
        movimientoRepository.conservarUnidadHistorica(producto.getId(), producto.getUnidadVenta());
    }

    private long calcularStockResultante(TipoMovimientoInventario tipo, long actual, long cantidad, String unidad, boolean enKg) {
        if (cantidad < 0 || (cantidad == 0 && tipo != TipoMovimientoInventario.AJUSTE)) {
            throw new IllegalArgumentException("Ingresa una cantidad positiva para la entrada o salida.");
        }
        if (tipo == TipoMovimientoInventario.SALIDA && cantidad > actual) {
            String disponible = enKg ? BigDecimal.valueOf(actual, 3).stripTrailingZeros().toPlainString() : Long.toString(actual);
            throw new IllegalArgumentException("Stock insuficiente para registrar la salida. Disponible: " + disponible + " " + unidad + ".");
        }
        if (tipo == TipoMovimientoInventario.AJUSTE && cantidad == actual) {
            throw new IllegalArgumentException("La nueva existencia coincide con el stock actual.");
        }
        try {
            return switch (tipo) {
                case ENTRADA -> Math.addExact(actual, cantidad);
                case SALIDA -> actual - cantidad;
                case AJUSTE -> cantidad;
            };
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("La cantidad de entrada supera el máximo de existencias permitido.", ex);
        }
    }

    private void sincronizarEstadoPorStock(Producto producto, int stockResultante) {
        if (stockResultante == 0 && producto.getEstado() == EstadoProducto.DISPONIBLE) {
            producto.setEstado(EstadoProducto.AGOTADO);
        } else if (stockResultante > 0 && producto.getEstado() == EstadoProducto.AGOTADO) {
            producto.setEstado(EstadoProducto.DISPONIBLE);
        }
    }

    private boolean coincideNivelStock(Producto p, String nivel) {
        if (nivel.isEmpty()) {
            return true;
        }
        return switch (nivel) {
            case "DISPONIBLE" -> p.getCantidadDisponible() > p.getStockMinimoEfectivo();
            case "BAJO" -> p.isStockBajo();
            case "AGOTADO" -> p.getCantidadDisponible() == 0 || p.getEstado() == EstadoProducto.AGOTADO;
            default -> true;
        };
    }

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }
}
