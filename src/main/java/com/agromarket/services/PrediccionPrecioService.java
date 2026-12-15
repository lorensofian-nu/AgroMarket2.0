package com.agromarket.services;

import com.agromarket.dto.EstadisticasHistorialDTO;
import com.agromarket.dto.PrediccionResultadoDTO;
import com.agromarket.dto.PrediccionSolicitudForm;
import com.agromarket.dto.ResumenPrediccionDiaDTO;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.HistorialPrecio;
import com.agromarket.entities.PrediccionPrecio;
import com.agromarket.entities.Producto;
import com.agromarket.repositories.PrediccionPrecioRepository;
import com.agromarket.repositories.ProductoRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio de estimación orientativa de precios agrícolas mediante regresión lineal en Java.
 */
@Service
public class PrediccionPrecioService {

    private static final Set<Integer> HORIZONTES_PERMITIDOS = Set.of(7, 15, 30);
    private static final String METODO_REGRESION_LINEAL = "Regresión lineal";
    private static final String METODO_APROXIMADO = "Estimación aproximada";

    private final PrediccionPrecioRepository prediccionPrecioRepository;
    private final ProductoRepository productoRepository;
    private final HistorialPrecioService historialPrecioService;
    private final int minimoDatosValidos;

    public PrediccionPrecioService(
            PrediccionPrecioRepository prediccionPrecioRepository,
            ProductoRepository productoRepository,
            HistorialPrecioService historialPrecioService,
            @Value("${agromarket.prediccion.min-datos:10}") int minimoDatosValidos) {
        this.prediccionPrecioRepository = prediccionPrecioRepository;
        this.productoRepository = productoRepository;
        this.historialPrecioService = historialPrecioService;
        this.minimoDatosValidos = Math.max(2, minimoDatosValidos);
    }

    @Transactional
    public PrediccionResultadoDTO generarPrediccion(PrediccionSolicitudForm form) {
        if (form.getHorizonteDias() == null || !HORIZONTES_PERMITIDOS.contains(form.getHorizonteDias())) {
            throw new IllegalArgumentException("El horizonte de estimación debe ser de 7, 15 o 30 días.");
        }

        Producto producto = productoRepository.findById(form.getProductoId())
                .orElseThrow(() -> new IllegalArgumentException("El producto seleccionado no existe."));
        if (producto.getEstado() != EstadoProducto.DISPONIBLE) {
            throw new IllegalArgumentException("El producto seleccionado no está disponible.");
        }

        List<HistorialPrecio> serie = historialPrecioService.obtenerSerieComparable(
                producto.getId(), form.getRegion(), form.getUnidadMedida());

        LocalDate fechaObjetivo = LocalDate.now().plusDays(form.getHorizonteDias());
        boolean datosSuficientes = serie.size() >= minimoDatosValidos;
        BigDecimal precioEstimado;
        String metodo;
        String observacion;

        if (datosSuficientes) {
            precioEstimado = calcularRegresionLineal(serie, serie.get(0).getFechaPrecio(), fechaObjetivo);
            metodo = METODO_REGRESION_LINEAL;
            observacion = "Estimación orientativa calculada con regresión lineal sobre " + serie.size()
                    + " registros históricos comparables. No garantiza precios futuros ni reemplaza fuentes oficiales.";
        } else if (serie.size() >= 2) {
            precioEstimado = calcularRegresionLineal(serie, serie.get(0).getFechaPrecio(), fechaObjetivo);
            metodo = METODO_APROXIMADO;
            observacion = "Estimación aproximada calculada con regresión lineal sobre solo " + serie.size()
                    + " registros históricos comparables (se recomiendan al menos " + minimoDatosValidos
                    + "). Úsala como referencia orientativa, no como precio confiable.";
        } else if (serie.size() == 1) {
            precioEstimado = serie.get(0).getPrecio().setScale(2, RoundingMode.HALF_UP);
            metodo = METODO_APROXIMADO;
            observacion = "Estimación aproximada basada en el único precio histórico comparable registrado "
                    + "para este producto. Úsala como referencia orientativa, no como precio confiable.";
        } else {
            precioEstimado = producto.getPrecio().setScale(2, RoundingMode.HALF_UP);
            metodo = METODO_APROXIMADO;
            observacion = "Estimación aproximada basada en el precio actual del producto: no hay registros "
                    + "históricos comparables (producto, región y unidad) para calcular una tendencia. "
                    + "Úsala como referencia orientativa, no como precio confiable.";
        }

        PrediccionPrecio prediccion = new PrediccionPrecio();
        prediccion.setProducto(producto);
        prediccion.setRegion(serie.isEmpty() ? form.getRegion().trim() : serie.get(0).getRegion());
        prediccion.setUnidadMedida(serie.isEmpty() ? form.getUnidadMedida().trim() : serie.get(0).getUnidadMedida());
        prediccion.setPrecioEstimado(precioEstimado);
        prediccion.setFechaObjetivo(fechaObjetivo);
        prediccion.setMetodo(metodo);
        prediccion.setCantidadDatos(serie.size());
        prediccion.setObservacion(observacion);

        PrediccionPrecio guardada = prediccionPrecioRepository.save(prediccion);
        EstadisticasHistorialDTO estadisticas = historialPrecioService.calcularEstadisticas(serie);
        return new PrediccionResultadoDTO(guardada, estadisticas, serie);
    }

    @Transactional(readOnly = true)
    public PrediccionResultadoDTO obtenerResultado(Long id) {
        PrediccionPrecio prediccion = prediccionPrecioRepository.findByIdConProducto(id)
                .orElseThrow(() -> new IllegalArgumentException("Predicción no encontrada."));

        // Serie tal como estaba al generar la estimación: registros creados después
        // de la generación no deben alterar las estadísticas ni la gráfica del resultado.
        List<HistorialPrecio> serie = historialPrecioService.obtenerSerieComparable(
                prediccion.getProducto().getId(),
                prediccion.getRegion(),
                prediccion.getUnidadMedida()).stream()
                .filter(h -> h.getFechaCreacion() == null
                        || !h.getFechaCreacion().isAfter(prediccion.getFechaGeneracion()))
                .toList();
        EstadisticasHistorialDTO estadisticas = historialPrecioService.calcularEstadisticas(serie);
        return new PrediccionResultadoDTO(prediccion, estadisticas, serie);
    }

    @Transactional(readOnly = true)
    public List<PrediccionPrecio> listarRecientes() {
        return prediccionPrecioRepository.listarRecientes(PageRequest.of(0, 10));
    }

    /**
     * Calcula tarjetas resumen con la estimación orientativa para el día actual
     * priorizando productos básicos de la canasta agrícola (papa, tomate, cebolla, café).
     */
    @Transactional(readOnly = true)
    public List<ResumenPrediccionDiaDTO> listarResumenDelDia() {
        List<Producto> disponibles = productoRepository.findByEstadoOrderByFechaCreacionDesc(EstadoProducto.DISPONIBLE);
        if (disponibles.isEmpty()) {
            return List.of();
        }

        List<Producto> priorizados = disponibles.stream()
                .sorted(Comparator.comparingInt(this::prioridadProductoCanasta))
                .limit(4)
                .toList();

        LocalDate hoy = LocalDate.now();
        List<ResumenPrediccionDiaDTO> tarjetas = new ArrayList<>();
        for (Producto prod : priorizados) {
            List<HistorialPrecio> serie = historialPrecioService.obtenerSerieComparable(
                    prod.getId(), prod.getDepartamento(), prod.getUnidadVenta());
            EstadisticasHistorialDTO stats = historialPrecioService.calcularEstadisticas(serie);
            boolean suficientes = serie.size() >= minimoDatosValidos;
            // Siempre hay una referencia para hoy: regresión con los datos disponibles
            // o, si no hay historial comparable, el precio actual del producto (aproximado).
            BigDecimal estimadoHoy = serie.isEmpty()
                    ? prod.getPrecio().setScale(2, RoundingMode.HALF_UP)
                    : calcularRegresionLineal(serie, serie.get(0).getFechaPrecio(), hoy);

            tarjetas.add(new ResumenPrediccionDiaDTO(
                    prod.getId(),
                    prod.getNombre(),
                    prod.getDepartamento(),
                    prod.getUnidadVenta(),
                    hoy,
                    stats.precioReciente(),
                    estimadoHoy,
                    stats.variacionPorcentual(),
                    stats.tendencia(),
                    serie.size(),
                    suficientes));
        }
        return tarjetas;
    }

    private int prioridadProductoCanasta(Producto producto) {
        String nombre = producto.getNombre().toLowerCase(Locale.ROOT);
        if (nombre.contains("papa")) return 0;
        if (nombre.contains("tomate")) return 1;
        if (nombre.contains("cebolla")) return 2;
        if (nombre.contains("café") || nombre.contains("cafe")) return 3;
        return 4;
    }

    private BigDecimal calcularRegresionLineal(
            List<HistorialPrecio> serie,
            LocalDate fechaBase,
            LocalDate fechaObjetivo) {
        int n = serie.size();
        double sumX = 0.0;
        double sumY = 0.0;

        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int i = 0; i < n; i++) {
            xs[i] = ChronoUnit.DAYS.between(fechaBase, serie.get(i).getFechaPrecio());
            ys[i] = serie.get(i).getPrecio().doubleValue();
            sumX += xs[i];
            sumY += ys[i];
        }

        double meanX = sumX / n;
        double meanY = sumY / n;

        double sumXY = 0.0;
        double sumXX = 0.0;
        for (int i = 0; i < n; i++) {
            double dx = xs[i] - meanX;
            double dy = ys[i] - meanY;
            sumXY += dx * dy;
            sumXX += dx * dx;
        }

        double pendiente = (sumXX == 0.0) ? 0.0 : (sumXY / sumXX);
        double intercepto = meanY - pendiente * meanX;
        double xObjetivo = ChronoUnit.DAYS.between(fechaBase, fechaObjetivo);
        double estimado = intercepto + pendiente * xObjetivo;

        return BigDecimal.valueOf(Math.max(estimado, 0.01)).setScale(2, RoundingMode.HALF_UP);
    }
}
