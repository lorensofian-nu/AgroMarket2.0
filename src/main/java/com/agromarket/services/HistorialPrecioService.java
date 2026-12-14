package com.agromarket.services;

import com.agromarket.dto.EstadisticasHistorialDTO;
import com.agromarket.dto.HistorialPrecioForm;
import com.agromarket.entities.HistorialPrecio;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.HistorialPrecioRepository;
import com.agromarket.repositories.ProductoRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestión y análisis estadístico de registros históricos de precios agrícolas.
 */
@Service
public class HistorialPrecioService {

    private final HistorialPrecioRepository historialPrecioRepository;
    private final ProductoRepository productoRepository;

    public HistorialPrecioService(
            HistorialPrecioRepository historialPrecioRepository,
            ProductoRepository productoRepository) {
        this.historialPrecioRepository = historialPrecioRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional
    public HistorialPrecio registrar(HistorialPrecioForm form) {
        if (form.getProductoId() == null) {
            throw new IllegalArgumentException("El producto es obligatorio.");
        }
        Producto producto = productoRepository.findById(form.getProductoId())
                .orElseThrow(() -> new IllegalArgumentException("El producto seleccionado no existe."));

        if (form.getPrecio() == null || form.getPrecio().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        }
        if (form.getFechaPrecio() == null || form.getFechaPrecio().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha del precio no puede ser futura.");
        }

        String unidad = limpiarRequerido(form.getUnidadMedida(), "La unidad de medida es obligatoria.");
        String region = limpiarRequerido(form.getRegion(), "La región de referencia es obligatoria.");
        String fuente = limpiarRequerido(form.getFuente(), "La fuente del dato es obligatoria.");
        validarLongitud(unidad, 40, "La unidad de medida no puede superar 40 caracteres.");
        validarLongitud(region, 100, "La región no puede superar 100 caracteres.");
        validarLongitud(fuente, 150, "La fuente no puede superar 150 caracteres.");

        HistorialPrecio registro = new HistorialPrecio();
        registro.setProducto(producto);
        registro.setPrecio(form.getPrecio().setScale(2, RoundingMode.HALF_UP));
        registro.setUnidadMedida(unidad);
        registro.setRegion(region);
        registro.setFechaPrecio(form.getFechaPrecio());
        registro.setFuente(fuente);
        return historialPrecioRepository.save(registro);
    }

    @Transactional(readOnly = true)
    public List<HistorialPrecio> consultarHistorial(Long productoId, String region, String unidadMedida) {
        return historialPrecioRepository.buscarConFiltros(
                productoId,
                limpiarOpcional(region),
                limpiarOpcional(unidadMedida));
    }

    @Transactional(readOnly = true)
    public List<HistorialPrecio> obtenerSerieComparable(Long productoId, String region, String unidadMedida) {
        if (productoId == null) {
            throw new IllegalArgumentException("Debes seleccionar un producto.");
        }
        String regionLimpia = limpiarRequerido(region, "Debes indicar la región.");
        String unidadLimpia = limpiarRequerido(unidadMedida, "Debes indicar la unidad de medida.");

        return historialPrecioRepository.buscarSerieComparable(productoId, regionLimpia, unidadLimpia).stream()
                .filter(h -> h.getPrecio() != null && h.getPrecio().compareTo(BigDecimal.ZERO) > 0)
                .filter(h -> h.getFechaPrecio() != null && !h.getFechaPrecio().isAfter(LocalDate.now()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> listarRegionesDisponibles() {
        return historialPrecioRepository.listarRegionesDisponibles();
    }

    @Transactional(readOnly = true)
    public List<String> listarUnidadesDisponibles() {
        return historialPrecioRepository.listarUnidadesDisponibles();
    }

    /**
     * Calcula estadísticas descriptivas sobre una serie comparable ordenada cronológicamente.
     */
    public EstadisticasHistorialDTO calcularEstadisticas(List<HistorialPrecio> serieEntrada) {
        List<HistorialPrecio> serie = serieEntrada == null ? List.of() : serieEntrada.stream()
                .filter(h -> h.getPrecio() != null && h.getFechaPrecio() != null)
                .toList();
        if (serie.isEmpty()) {
            return new EstadisticasHistorialDTO(0, null, null, null, null, BigDecimal.ZERO, "SIN_DATOS");
        }

        BigDecimal suma = BigDecimal.ZERO;
        BigDecimal minimo = serie.get(0).getPrecio();
        BigDecimal maximo = serie.get(0).getPrecio();

        for (HistorialPrecio item : serie) {
            BigDecimal precio = item.getPrecio();
            suma = suma.add(precio);
            if (precio.compareTo(minimo) < 0) {
                minimo = precio;
            }
            if (precio.compareTo(maximo) > 0) {
                maximo = precio;
            }
        }

        BigDecimal promedio = suma.divide(BigDecimal.valueOf(serie.size()), 2, RoundingMode.HALF_UP);
        BigDecimal primero = serie.get(0).getPrecio();
        BigDecimal reciente = serie.get(serie.size() - 1).getPrecio();

        BigDecimal variacionPorcentual = BigDecimal.ZERO;
        if (primero.compareTo(BigDecimal.ZERO) > 0 && serie.size() > 1) {
            variacionPorcentual = reciente.subtract(primero)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(primero, 2, RoundingMode.HALF_UP);
        }

        String tendencia = "ESTABLE";
        if (variacionPorcentual.compareTo(BigDecimal.valueOf(1)) > 0) {
            tendencia = "ALZA";
        } else if (variacionPorcentual.compareTo(BigDecimal.valueOf(-1)) < 0) {
            tendencia = "BAJA";
        }

        return new EstadisticasHistorialDTO(
                serie.size(),
                reciente,
                promedio,
                minimo,
                maximo,
                variacionPorcentual,
                tendencia);
    }

    private void validarLongitud(String valor, int maxima, String mensajeError) {
        if (valor.length() > maxima) {
            throw new IllegalArgumentException(mensajeError);
        }
    }

    private String limpiarRequerido(String valor, String mensajeError) {
        String limpio = limpiarOpcional(valor);
        if (limpio == null) {
            throw new IllegalArgumentException(mensajeError);
        }
        return limpio;
    }

    private String limpiarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
