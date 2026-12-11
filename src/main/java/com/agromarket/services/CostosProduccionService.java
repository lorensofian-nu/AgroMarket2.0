package com.agromarket.services;

import com.agromarket.dto.CicloForm;
import com.agromarket.dto.CostoForm;
import com.agromarket.dto.DesgloseCostoDTO;
import com.agromarket.dto.IndicadoresCostoDTO;
import com.agromarket.dto.ResumenCicloDTO;
import com.agromarket.dto.ResumenCostosDTO;
import com.agromarket.dto.VentaForm;
import com.agromarket.entities.CategoriaCosto;
import com.agromarket.entities.CicloProduccion;
import com.agromarket.entities.CostoProduccion;
import com.agromarket.entities.EstadoCiclo;
import com.agromarket.entities.OrigenVenta;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Solicitud;
import com.agromarket.entities.TipoCosto;
import com.agromarket.entities.Usuario;
import com.agromarket.entities.VentaCiclo;
import com.agromarket.repositories.CicloProduccionRepository;
import com.agromarket.repositories.CostoProduccionRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.UsuarioRepository;
import com.agromarket.repositories.VentaCicloRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Control de inversión, gastos de producción, costo por kg, ganancias y rentabilidad
 * por ciclo de cosecha del productor.
 */
@Service
public class CostosProduccionService {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);
    private static final BigDecimal MIL = BigDecimal.valueOf(1000);
    /** Límites alineados con las columnas: montos DECIMAL(25,2) y kg cosechados DECIMAL(15,3). */
    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("99999999999999999999999.99");
    private static final BigDecimal KG_MAXIMO = new BigDecimal("999999999999.999");

    private final CicloProduccionRepository cicloRepository;
    private final CostoProduccionRepository costoRepository;
    private final VentaCicloRepository ventaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public CostosProduccionService(
            CicloProduccionRepository cicloRepository,
            CostoProduccionRepository costoRepository,
            VentaCicloRepository ventaRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository) {
        this.cicloRepository = cicloRepository;
        this.costoRepository = costoRepository;
        this.ventaRepository = ventaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ---------------------------------------------------------------- consultas

    /**
     * Panel del productor: sus ciclos (activos primero) con indicadores y el resumen global,
     * calculados a partir de la misma lectura de costos y ventas.
     */
    @Transactional(readOnly = true)
    public PanelCostos obtenerPanel(String correoProductor) {
        Usuario productor = buscarUsuario(correoProductor);
        List<CostoProduccion> costos = costoRepository.findByCicloProductorId(productor.getId());
        List<VentaCiclo> ventas = ventaRepository.findByCicloProductorId(productor.getId());
        Map<Long, List<CostoProduccion>> costosPorCiclo = costos.stream()
                .collect(Collectors.groupingBy(c -> c.getCiclo().getId()));
        Map<Long, List<VentaCiclo>> ventasPorCiclo = ventas.stream()
                .collect(Collectors.groupingBy(v -> v.getCiclo().getId()));
        List<CicloProduccion> ciclos = cicloRepository.findByProductorIdConProducto(productor.getId());

        List<ResumenCicloDTO> resumenes = ciclos.stream()
                .map(ciclo -> new ResumenCicloDTO(ciclo, calcularIndicadores(
                        ciclo.getKgCosechados(),
                        costosPorCiclo.getOrDefault(ciclo.getId(), List.of()),
                        ventasPorCiclo.getOrDefault(ciclo.getId(), List.of()))))
                .toList();
        long activos = ciclos.stream().filter(c -> !c.isCerrado()).count();
        BigDecimal kgCosechados = ciclos.stream()
                .map(CicloProduccion::getKgCosechados)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        ResumenCostosDTO general = new ResumenCostosDTO(
                activos, ciclos.size() - activos, calcularIndicadores(kgCosechados, costos, ventas));
        return new PanelCostos(resumenes, general);
    }

    /** Ciclos con indicadores y resumen global del productor. */
    public record PanelCostos(List<ResumenCicloDTO> ciclos, ResumenCostosDTO resumenGeneral) {
    }

    @Transactional(readOnly = true)
    public CicloProduccion obtenerCiclo(Long cicloId, String correoProductor) {
        Usuario productor = buscarUsuario(correoProductor);
        return cicloRepository.findPropioConProducto(cicloId, productor.getId())
                .orElseThrow(() -> new IllegalArgumentException("Ciclo no encontrado o sin permisos."));
    }

    @Transactional(readOnly = true)
    public List<CostoProduccion> listarCostos(CicloProduccion ciclo) {
        return costoRepository.findByCicloIdOrderByFechaDescIdDesc(ciclo.getId());
    }

    @Transactional(readOnly = true)
    public List<VentaCiclo> listarVentas(CicloProduccion ciclo) {
        return ventaRepository.findByCicloIdOrderByFechaDescIdDesc(ciclo.getId());
    }

    @Transactional(readOnly = true)
    public List<Producto> listarProductosProductor(String correoProductor) {
        Usuario productor = buscarUsuario(correoProductor);
        return productoRepository.findByProductorIdOrderByFechaCreacionDesc(productor.getId());
    }

    // ---------------------------------------------------------------- cálculos

    /**
     * Calcula costo total, costo por kg, ingresos, ganancia, rentabilidad (ganancia / costo) y margen (ganancia / ingresos).
     */
    public IndicadoresCostoDTO calcularIndicadores(
            BigDecimal kgCosechados,
            List<CostoProduccion> costos,
            List<VentaCiclo> ventas) {
        BigDecimal inversion = sumarCostos(costos, TipoCosto.INVERSION);
        BigDecimal gastos = sumarCostos(costos, TipoCosto.GASTO);
        BigDecimal ingresos = ventas.stream().map(VentaCiclo::getMontoTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<VentaCiclo> ventasConKg = ventas.stream().filter(v -> v.getKgVendidos() != null).toList();
        BigDecimal kgVendidos = ventasConKg.stream().map(VentaCiclo::getKgVendidos).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ingresosConKg = ventasConKg.stream().map(VentaCiclo::getMontoTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return construirIndicadores(
                inversion, gastos, kgCosechados == null ? BigDecimal.ZERO : kgCosechados, kgVendidos, ingresos, ingresosConKg);
    }

    /**
     * Participación de cada categoría en el costo total, de mayor a menor.
     */
    public List<DesgloseCostoDTO> calcularDesglose(List<CostoProduccion> costos) {
        Map<CategoriaCosto, BigDecimal> porCategoria = new EnumMap<>(CategoriaCosto.class);
        costos.forEach(c -> porCategoria.merge(c.getCategoria(), c.getMonto(), BigDecimal::add));
        BigDecimal total = porCategoria.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return porCategoria.entrySet().stream()
                .map(e -> new DesgloseCostoDTO(e.getKey(), e.getValue(), porcentaje(e.getValue(), total)))
                .sorted(Comparator.comparing(DesgloseCostoDTO::monto).reversed())
                .toList();
    }

    private IndicadoresCostoDTO construirIndicadores(
            BigDecimal inversion,
            BigDecimal gastos,
            BigDecimal kgCosechados,
            BigDecimal kgVendidos,
            BigDecimal ingresos,
            BigDecimal ingresosConKg) {
        BigDecimal costoTotal = inversion.add(gastos);
        BigDecimal ganancia = ingresos.subtract(costoTotal);
        return new IndicadoresCostoDTO(
                inversion,
                gastos,
                costoTotal,
                kgCosechados,
                dividir(costoTotal, kgCosechados, 2),
                kgVendidos,
                ingresos,
                dividir(ingresosConKg, kgVendidos, 2),
                ganancia,
                porcentaje(ganancia, costoTotal),
                porcentaje(ganancia, ingresos));
    }

    // ---------------------------------------------------------------- operaciones

    @Transactional
    public CicloProduccion crearCiclo(String correoProductor, CicloForm form) {
        Usuario productor = buscarUsuario(correoProductor);
        // Bloquea el producto para que dos aperturas simultáneas no dejen dos ciclos activos.
        Producto producto = productoRepository.buscarPropioParaActualizar(form.getProductoId(), productor.getId())
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado o sin permisos."));
        if (cicloRepository.existsByProductoIdAndEstado(producto.getId(), EstadoCiclo.ACTIVO)) {
            throw new IllegalArgumentException("Este producto ya tiene un ciclo activo. Ciérralo antes de abrir otro.");
        }
        String nombre = form.getNombre() == null ? "" : form.getNombre().trim();
        if (nombre.isEmpty()) {
            throw new IllegalArgumentException("Debes indicar un nombre para el ciclo.");
        }
        if (form.getFechaInicio() == null || form.getFechaInicio().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser futura.");
        }
        CicloProduccion ciclo = new CicloProduccion();
        ciclo.setProducto(producto);
        ciclo.setProductor(productor);
        ciclo.setNombre(nombre);
        ciclo.setFechaInicio(form.getFechaInicio());
        return cicloRepository.save(ciclo);
    }

    @Transactional
    public CostoProduccion registrarCosto(Long cicloId, String correoProductor, CostoForm form) {
        CicloProduccion ciclo = obtenerCicloActivo(cicloId, correoProductor);
        if (form.getTipo() == null || form.getCategoria() == null) {
            throw new IllegalArgumentException("Debes indicar el tipo y la categoría del costo.");
        }
        String descripcion = form.getDescripcion() == null ? "" : form.getDescripcion().trim();
        if (descripcion.isEmpty()) {
            throw new IllegalArgumentException("Describe el costo.");
        }
        validarPositivo(form.getMonto(), 2, "El monto debe ser mayor que cero y tener hasta dos decimales.");
        validarFecha(form.getFecha());

        CostoProduccion costo = new CostoProduccion();
        costo.setCiclo(ciclo);
        costo.setTipo(form.getTipo());
        costo.setCategoria(form.getCategoria());
        costo.setDescripcion(descripcion);
        costo.setMonto(form.getMonto());
        costo.setFecha(form.getFecha());
        return costoRepository.save(costo);
    }

    @Transactional
    public void eliminarCosto(Long cicloId, Long costoId, String correoProductor) {
        CicloProduccion ciclo = obtenerCicloActivo(cicloId, correoProductor);
        CostoProduccion costo = costoRepository.findByIdAndCicloId(costoId, ciclo.getId())
                .orElseThrow(() -> new IllegalArgumentException("Costo no encontrado."));
        costoRepository.delete(costo);
    }

    @Transactional
    public VentaCiclo registrarVenta(Long cicloId, String correoProductor, VentaForm form) {
        CicloProduccion ciclo = obtenerCicloActivo(cicloId, correoProductor);
        validarPositivo(form.getKgVendidos(), 3, "Los kg vendidos deben ser mayores que cero y tener hasta tres decimales.");
        validarPositivo(form.getPrecioPorKg(), 2, "El precio por kg debe ser mayor que cero y tener hasta dos decimales.");
        validarFecha(form.getFecha());

        VentaCiclo venta = new VentaCiclo();
        venta.setCiclo(ciclo);
        venta.setOrigen(OrigenVenta.MANUAL);
        venta.setKgVendidos(form.getKgVendidos());
        venta.setPrecioPorKg(form.getPrecioPorKg());
        BigDecimal total = form.getKgVendidos().multiply(form.getPrecioPorKg()).setScale(2, RoundingMode.HALF_UP);
        if (total.signum() <= 0) {
            throw new IllegalArgumentException("El total de la venta debe ser de al menos $0,01.");
        }
        if (total.compareTo(MONTO_MAXIMO) > 0) {
            throw new IllegalArgumentException("El total de la venta supera el máximo permitido.");
        }
        venta.setMontoTotal(total);
        venta.setComprador(limpiarOpcional(form.getComprador()));
        venta.setFecha(form.getFecha());
        return ventaRepository.save(venta);
    }

    @Transactional
    public void eliminarVenta(Long cicloId, Long ventaId, String correoProductor) {
        CicloProduccion ciclo = obtenerCicloActivo(cicloId, correoProductor);
        VentaCiclo venta = ventaRepository.findByIdAndCicloId(ventaId, ciclo.getId())
                .orElseThrow(() -> new IllegalArgumentException("Venta no encontrada."));
        if (!venta.isManual()) {
            throw new IllegalArgumentException("Las ventas generadas por solicitudes aceptadas no se pueden eliminar.");
        }
        ventaRepository.delete(venta);
    }

    @Transactional
    public CicloProduccion actualizarCosecha(Long cicloId, String correoProductor, BigDecimal kgCosechados) {
        CicloProduccion ciclo = obtenerCicloActivo(cicloId, correoProductor);
        if (kgCosechados == null || kgCosechados.signum() < 0 || kgCosechados.stripTrailingZeros().scale() > 3
                || kgCosechados.compareTo(KG_MAXIMO) > 0) {
            throw new IllegalArgumentException("Los kg cosechados no pueden ser negativos y admiten hasta tres decimales.");
        }
        ciclo.setKgCosechados(kgCosechados);
        return cicloRepository.save(ciclo);
    }

    @Transactional
    public CicloProduccion cerrarCiclo(Long cicloId, String correoProductor) {
        CicloProduccion ciclo = obtenerCicloActivo(cicloId, correoProductor);
        ciclo.setEstado(EstadoCiclo.CERRADO);
        ciclo.setFechaCierre(LocalDate.now());
        return cicloRepository.save(ciclo);
    }

    /**
     * Registra como ingreso del ciclo activo del producto una solicitud que el productor acaba de aceptar.
     * Si el producto no tiene ciclo activo no se registra nada. El monto es cantidad × precio guardado al solicitar;
     * los kg solo se conocen cuando el producto tiene peso por unidad de venta.
     */
    @Transactional
    public VentaCiclo registrarVentaDesdeSolicitud(Solicitud solicitud, Producto producto) {
        if (ventaRepository.existsBySolicitudId(solicitud.getId())) {
            return null;
        }
        CicloProduccion ciclo = cicloRepository
                .findFirstByProductoIdAndEstadoOrderByFechaInicioDesc(producto.getId(), EstadoCiclo.ACTIVO)
                .orElse(null);
        if (ciclo == null) {
            return null;
        }
        BigDecimal cantidad = BigDecimal.valueOf(solicitud.getCantidadSolicitada());
        // Se respeta el precio que vio el comprador al solicitar; las solicitudes antiguas usan el precio actual.
        BigDecimal precioUnitario = solicitud.getPrecioUnitario() != null ? solicitud.getPrecioUnitario() : producto.getPrecio();
        BigDecimal monto = cantidad.multiply(precioUnitario).setScale(2, RoundingMode.HALF_UP);
        Integer pesoGramos = solicitud.getPesoUnidadVentaGramos();
        BigDecimal kg;
        if (pesoGramos != null) {
            kg = cantidad.multiply(BigDecimal.valueOf(pesoGramos)).divide(MIL, 3, RoundingMode.HALF_UP);
        } else if (esUnidadKg(solicitud.getUnidad())) {
            kg = cantidad;
        } else {
            kg = null;
        }

        VentaCiclo venta = new VentaCiclo();
        venta.setCiclo(ciclo);
        venta.setOrigen(OrigenVenta.SOLICITUD);
        venta.setSolicitud(solicitud);
        venta.setKgVendidos(kg != null && kg.signum() > 0 ? kg : null);
        venta.setPrecioPorKg(venta.getKgVendidos() == null ? null : dividir(monto, venta.getKgVendidos(), 2));
        venta.setMontoTotal(monto);
        venta.setComprador(limpiarOpcional(solicitud.getComprador().getNombre()));
        venta.setFecha(LocalDate.now());
        return ventaRepository.save(venta);
    }

    // ---------------------------------------------------------------- auxiliares

    /**
     * Obtiene el ciclo bloqueando su fila hasta el fin de la transacción, para que no se cierre mientras se modifica.
     */
    private CicloProduccion obtenerCicloActivo(Long cicloId, String correoProductor) {
        Usuario productor = buscarUsuario(correoProductor);
        CicloProduccion ciclo = cicloRepository.findPropioParaActualizar(cicloId, productor.getId())
                .orElseThrow(() -> new IllegalArgumentException("Ciclo no encontrado o sin permisos."));
        if (ciclo.isCerrado()) {
            throw new IllegalArgumentException("El ciclo está cerrado y ya no admite cambios.");
        }
        return ciclo;
    }

    private static BigDecimal sumarCostos(List<CostoProduccion> costos, TipoCosto tipo) {
        return costos.stream()
                .filter(c -> c.getTipo() == tipo)
                .map(CostoProduccion::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal dividir(BigDecimal numerador, BigDecimal divisor, int escala) {
        if (divisor == null || divisor.signum() == 0) {
            return null;
        }
        return numerador.divide(divisor, escala, RoundingMode.HALF_UP);
    }

    private static BigDecimal porcentaje(BigDecimal parte, BigDecimal total) {
        if (total == null || total.signum() == 0) {
            return null;
        }
        return parte.multiply(CIEN).divide(total, 1, RoundingMode.HALF_UP);
    }

    private static void validarPositivo(BigDecimal valor, int maxDecimales, String mensaje) {
        if (valor == null || valor.signum() <= 0 || valor.stripTrailingZeros().scale() > maxDecimales) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    private static void validarFecha(LocalDate fecha) {
        if (fecha == null || fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha es obligatoria y no puede ser futura.");
        }
    }

    private static boolean esUnidadKg(String unidad) {
        if (unidad == null) {
            return false;
        }
        String u = unidad.trim().toLowerCase(java.util.Locale.ROOT);
        return switch (u) {
            case "kg", "kgs", "kilo", "kilos", "kilogramo", "kilogramos" -> true;
            default -> false;
        };
    }

    private static String limpiarOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.length() > 120 ? limpio.substring(0, 120) : limpio;
    }

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }
}
