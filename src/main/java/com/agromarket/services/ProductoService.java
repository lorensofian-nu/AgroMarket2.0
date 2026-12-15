package com.agromarket.services;

import com.agromarket.dto.ProductoForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.ImagenProducto;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Producto.Existencias;
import com.agromarket.entities.Rol;
import com.agromarket.entities.TipoMovimientoInventario;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.CicloProduccionRepository;
import com.agromarket.repositories.HistorialPrecioRepository;
import com.agromarket.repositories.ImagenProductoRepository;
import com.agromarket.repositories.MovimientoInventarioRepository;
import com.agromarket.repositories.PrediccionPrecioRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.ResenaRepository;
import com.agromarket.repositories.SolicitudRepository;
import com.agromarket.repositories.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Lógica de negocio para publicación, edición, imágenes y moderación de productos.
 */
@Service
public class ProductoService {

    private static final int MAX_IMAGENES_POR_PRODUCTO = 8;

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ImagenProductoRepository imagenProductoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CloudinaryService cloudinaryService;
    private final InventarioService inventarioService;
    private final SolicitudRepository solicitudRepository;
    private final ResenaRepository resenaRepository;
    private final CicloProduccionRepository cicloProduccionRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final HistorialPrecioRepository historialPrecioRepository;
    private final PrediccionPrecioRepository prediccionPrecioRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public ProductoService(
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            ImagenProductoRepository imagenProductoRepository,
            UsuarioRepository usuarioRepository,
            CloudinaryService cloudinaryService,
            InventarioService inventarioService,
            SolicitudRepository solicitudRepository,
            ResenaRepository resenaRepository,
            CicloProduccionRepository cicloProduccionRepository,
            MovimientoInventarioRepository movimientoInventarioRepository,
            HistorialPrecioRepository historialPrecioRepository,
            PrediccionPrecioRepository prediccionPrecioRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.imagenProductoRepository = imagenProductoRepository;
        this.usuarioRepository = usuarioRepository;
        this.cloudinaryService = cloudinaryService;
        this.inventarioService = inventarioService;
        this.solicitudRepository = solicitudRepository;
        this.resenaRepository = resenaRepository;
        this.cicloProduccionRepository = cicloProduccionRepository;
        this.movimientoInventarioRepository = movimientoInventarioRepository;
        this.historialPrecioRepository = historialPrecioRepository;
        this.prediccionPrecioRepository = prediccionPrecioRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarCategoriasActivas() {
        return categoriaRepository.findByActivaTrueOrderByNombreAsc();
    }

    /**
     * Consulta el catálogo público devolviendo únicamente productos aprobados y disponibles.
     */
    @Transactional(readOnly = true)
    public Page<Producto> buscarCatalogo(
            String nombre,
            Long categoriaId,
            String departamento,
            String municipio,
            Pageable pageable) {
        Page<Producto> pagina = productoRepository.buscarCatalogoDisponible(
                normalizarFiltro(nombre),
                categoriaId,
                normalizarFiltro(departamento),
                normalizarFiltro(municipio),
                pageable);
        pagina.forEach(p -> p.getImagenes().size());
        return pagina;
    }

    /**
     * Obtiene el detalle de un producto disponible para el catálogo público.
     */
    @Transactional(readOnly = true)
    public Producto buscarDetallePublico(Long productoId) {
        Producto producto = productoRepository.findByIdAndEstado(productoId, EstadoProducto.DISPONIBLE)
                .orElseThrow(() -> new IllegalArgumentException("Producto no disponible en el catálogo."));
        producto.getCategoria().getNombre();
        producto.getProductor().getNombre();
        if (producto.getProductor().getPerfilProductor() != null) {
            producto.getProductor().getPerfilProductor().getNombreFinca();
        }
        producto.getImagenes().size();
        return producto;
    }

    /**
     * Obtiene el perfil público de un productor activo y sus productos disponibles.
     */
    @Transactional(readOnly = true)
    public PerfilPublicoProductor obtenerPerfilPublicoProductor(Long productorId) {
        Usuario productor = usuarioRepository.findById(productorId)
                .filter(u -> u.isActivo() && u.tieneRol(Rol.PRODUCTOR))
                .orElseThrow(() -> new IllegalArgumentException("Productor no disponible."));
        if (productor.getPerfilProductor() != null) {
            productor.getPerfilProductor().getNombreFinca();
        }
        List<Producto> disponibles = productoRepository.listarDisponiblesPorProductor(productorId);
        disponibles.forEach(p -> p.getImagenes().size());
        return new PerfilPublicoProductor(productor, disponibles);
    }

    public record PerfilPublicoProductor(Usuario productor, List<Producto> productos) {
    }

    @Transactional(readOnly = true)
    public List<Producto> listarPorProductor(String correoProductor) {
        Usuario productor = buscarUsuario(correoProductor);
        return productoRepository.findByProductorIdOrderByFechaCreacionDesc(productor.getId());
    }

    @Transactional(readOnly = true)
    public Producto buscarPropio(Long productoId, String correoProductor) {
        Usuario productor = buscarUsuario(correoProductor);
        Producto producto = productoRepository.findByIdAndProductorId(productoId, productor.getId())
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado o sin permisos para modificarlo."));
        producto.getCategoria().getId();
        producto.getImagenes().size();
        return producto;
    }

    @Transactional(readOnly = true)
    public ProductoForm cargarFormulario(Producto producto) {
        ProductoForm form = new ProductoForm();
        form.setNombre(producto.getNombre());
        form.setDescripcion(producto.getDescripcion());
        form.setCategoriaId(producto.getCategoria().getId());
        form.setPrecio(producto.getPrecio());
        form.setUnidadVenta(producto.getUnidadVenta());
        form.setCantidadDisponible(producto.getCantidadDisponible());
        form.setPesoUnidadVentaGramos(producto.getPesoUnidadVentaGramos());
        form.setStockMinimo(producto.getStockMinimoEfectivo());
        form.setDepartamento(producto.getDepartamento());
        form.setMunicipio(producto.getMunicipio());
        return form;
    }

    /**
     * Crea un producto nuevo en estado PENDIENTE_APROBACION y sube sus fotografías si se adjuntan.
     */
    @Transactional
    public Producto crear(String correoProductor, ProductoForm form, List<MultipartFile> imagenes) {
        Usuario productor = buscarUsuario(correoProductor);
        Categoria categoria = validarYBuscarCategoria(form.getCategoriaId());
        validarReglasComerciales(form);

        Producto producto = new Producto();
        producto.setProductor(productor);
        producto.setEstado(EstadoProducto.PENDIENTE_APROBACION);
        aplicarDatosFormulario(producto, form, categoria);

        Producto guardado = productoRepository.save(producto);
        adjuntarImagenes(guardado, imagenes);
        Producto resultado = productoRepository.save(guardado);
        inventarioService.registrarMovimientoSistema(
                resultado,
                TipoMovimientoInventario.ENTRADA,
                new Existencias(0, resultado.getStockFisicoGramos() == null ? null : 0L, resultado.getUnidadVenta()),
                "Stock inicial al publicar producto",
                "PUBLICACION");
        return resultado;
    }

    /**
     * Actualiza un producto verificando que pertenezca al productor autenticado.
     */
    @Transactional
    public Producto actualizar(
            Long productoId,
            String correoProductor,
            ProductoForm form,
            List<MultipartFile> nuevasImagenes) {
        Producto producto = buscarPropioParaActualizar(productoId, correoProductor);
        Categoria categoria = validarYBuscarCategoria(form.getCategoriaId());
        validarReglasComerciales(form);

        Existencias anterior = producto.getExistencias();
        String unidadAnterior = producto.getUnidadVenta();
        Integer pesoAnterior = producto.getPesoUnidadVentaGramos();
        boolean cambioUnidad = !unidadAnterior.equals(form.getUnidadVenta().trim());
        if (cambioUnidad) {
            inventarioService.conservarUnidadHistorica(producto);
        }
        aplicarDatosFormulario(producto, form, categoria);
        if (producto.getEstado() == EstadoProducto.RECHAZADO) {
            producto.setEstado(EstadoProducto.PENDIENTE_APROBACION);
            producto.setMotivoRechazo(null);
        } else if (producto.getCantidadDisponible() == 0 && producto.getEstado() == EstadoProducto.DISPONIBLE) {
            producto.setEstado(EstadoProducto.AGOTADO);
        } else if (producto.getCantidadDisponible() > 0 && producto.getEstado() == EstadoProducto.AGOTADO) {
            producto.setEstado(EstadoProducto.DISPONIBLE);
        }

        adjuntarImagenes(producto, nuevasImagenes);
        Producto actualizado = productoRepository.save(producto);

        boolean cambioFormato = cambioUnidad || !Objects.equals(pesoAnterior, actualizado.getPesoUnidadVentaGramos());
        TipoMovimientoInventario tipo = cambioFormato ? TipoMovimientoInventario.AJUSTE
                : tipoCambioDeExistencias(anterior, actualizado.getExistencias());
        String motivo = cambioUnidad ? "Unidad de venta anterior: " + unidadAnterior + ". Nueva: " + actualizado.getUnidadVenta() + "."
                : cambioFormato ? "Actualización del peso por unidad de venta"
                : "Actualización de existencias desde edición de producto";
        inventarioService.registrarMovimientoSistema(actualizado, tipo, anterior, motivo, "EDICION");
        return actualizado;
    }

    @Transactional
    public Producto marcarAgotado(Long productoId, String correoProductor) {
        Producto producto = buscarPropioParaActualizar(productoId, correoProductor);
        Existencias anterior = producto.getExistencias();
        producto.setEstado(EstadoProducto.AGOTADO);
        if (anterior.gramos() != null) {
            producto.establecerStockPorPeso(producto.getPesoUnidadVentaGramos(), 0);
        } else {
            producto.actualizarStockEnUnidades(0);
        }
        Producto actualizado = productoRepository.save(producto);
        inventarioService.registrarMovimientoSistema(
                actualizado, TipoMovimientoInventario.SALIDA, anterior, "Producto marcado como agotado", "AGOTADO");
        return actualizado;
    }

    @Transactional
    public Producto desactivar(Long productoId, String correoProductor) {
        Producto producto = buscarPropioParaActualizar(productoId, correoProductor);
        producto.setEstado(EstadoProducto.INACTIVO);
        return productoRepository.save(producto);
    }

    /**
     * Elimina definitivamente una publicación propia junto con sus movimientos de inventario,
     * historial de precios y predicciones. Si el producto tiene solicitudes, reseñas o ciclos de
     * producción (registros de terceros o financieros) no se elimina: debe desactivarse.
     */
    @Transactional
    public void eliminar(Long productoId, String correoProductor) {
        Producto producto = buscarPropioParaActualizar(productoId, correoProductor);

        if (solicitudRepository.countByProductoId(productoId) > 0
                || resenaRepository.countByProductoId(productoId) > 0
                || cicloProduccionRepository.existsByProductoId(productoId)) {
            throw new IllegalArgumentException("No se puede eliminar un producto con solicitudes, "
                    + "reseñas o ciclos de producción. Desactívalo para ocultarlo del catálogo.");
        }

        List<String> publicIdsImagenes = producto.getImagenes().stream()
                .map(ImagenProducto::getPublicId)
                .toList();

        prediccionPrecioRepository.eliminarPorProductoId(productoId);
        historialPrecioRepository.eliminarPorProductoId(productoId);
        movimientoInventarioRepository.eliminarPorProductoId(productoId);
        // Los borrados masivos no pasan por el contexto de persistencia: se limpia para que
        // ninguna entidad ya borrada quede referenciando al producto al momento de eliminarlo.
        entityManager.clear();
        Producto productoParaEliminar = productoRepository.findById(productoId)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        productoRepository.delete(productoParaEliminar);
        productoRepository.flush();

        for (String publicId : publicIdsImagenes) {
            try {
                cloudinaryService.eliminarImagen(publicId);
            } catch (RuntimeException ignored) {
                // Mejor esfuerzo: el producto ya se elimino; la imagen puede quedar huerfana al fallar el borrado.
            }
        }
    }

    @Transactional
    public void eliminarImagen(Long productoId, Long imagenId, String correoProductor) {
        Producto producto = buscarPropioParaActualizar(productoId, correoProductor);
        ImagenProducto imagen = imagenProductoRepository.findByIdAndProductoId(imagenId, producto.getId())
                .orElseThrow(() -> new IllegalArgumentException("Imagen no encontrada para este producto."));

        cloudinaryService.eliminarImagen(imagen.getPublicId());
        producto.getImagenes().remove(imagen);
        productoRepository.save(producto);
    }

    /**
     * Aprueba una publicación para que quede disponible en el catálogo.
     */
    @Transactional
    public Producto aprobar(Long productoId) {
        Producto producto = productoRepository.buscarParaActualizar(productoId)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        producto.setEstado(producto.getCantidadDisponible() > 0 ? EstadoProducto.DISPONIBLE : EstadoProducto.AGOTADO);
        producto.setMotivoRechazo(null);
        return productoRepository.save(producto);
    }

    /**
     * Rechaza una publicación indicando el motivo de moderación.
     */
    @Transactional
    public Producto rechazar(Long productoId, String motivo) {
        if (motivo == null || motivo.trim().isEmpty()) {
            throw new IllegalArgumentException("Debes indicar el motivo del rechazo.");
        }
        Producto producto = productoRepository.buscarParaActualizar(productoId)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        producto.setEstado(EstadoProducto.RECHAZADO);
        producto.setMotivoRechazo(motivo.trim());
        return productoRepository.save(producto);
    }

    private void adjuntarImagenes(Producto producto, List<MultipartFile> imagenes) {
        if (imagenes == null || imagenes.isEmpty()) {
            return;
        }
        long imagenesValidas = imagenes.stream()
                .filter(archivo -> archivo != null && !archivo.isEmpty())
                .count();
        if (producto.getImagenes().size() + imagenesValidas > MAX_IMAGENES_POR_PRODUCTO) {
            throw new IllegalArgumentException(
                    "Cada producto puede tener como máximo " + MAX_IMAGENES_POR_PRODUCTO + " imágenes.");
        }
        int siguienteOrden = producto.getImagenes().size();
        List<String> publicIdsSubidos = new ArrayList<>();
        try {
            for (MultipartFile archivo : imagenes) {
                if (archivo == null || archivo.isEmpty()) {
                    continue;
                }
                CloudinaryService.ImagenSubida subida = cloudinaryService.subirImagen(archivo);
                publicIdsSubidos.add(subida.publicId());
                ImagenProducto imagen = new ImagenProducto();
                imagen.setProducto(producto);
                imagen.setUrl(subida.url());
                imagen.setPublicId(subida.publicId());
                imagen.setOrden(siguienteOrden++);
                producto.getImagenes().add(imagen);
            }
        } catch (RuntimeException ex) {
            for (String publicId : publicIdsSubidos) {
                try {
                    cloudinaryService.eliminarImagen(publicId);
                } catch (RuntimeException ignored) {
                    // Mejor esfuerzo al limpiar imágenes ya subidas tras un fallo parcial
                }
            }
            throw ex;
        }
    }

    private void aplicarDatosFormulario(Producto producto, ProductoForm form, Categoria categoria) {
        producto.setNombre(form.getNombre().trim());
        producto.setDescripcion(form.getDescripcion().trim());
        producto.setCategoria(categoria);
        producto.setPrecio(form.getPrecio());
        producto.setUnidadVenta(form.getUnidadVenta().trim());
        aplicarExistencias(producto, form);
        producto.setStockMinimo(form.getStockMinimo() != null ? form.getStockMinimo() : 5);
        producto.setDepartamento(form.getDepartamento().trim());
        producto.setMunicipio(form.getMunicipio().trim());
    }

    private void validarReglasComerciales(ProductoForm form) {
        if (form.getPrecio() == null || form.getPrecio().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        }
        if (form.getStockMinimo() != null && form.getStockMinimo() < 0) {
            throw new IllegalArgumentException("El stock mínimo no puede ser negativo.");
        }
    }

    private void aplicarExistencias(Producto producto, ProductoForm form) {
        Integer gramosPorUnidad = form.getPesoUnidadVentaGramos() != null
                ? form.getPesoUnidadVentaGramos() : producto.getPesoUnidadVentaGramos();
        Long pesoDisponible = producto.getStockFisicoGramos();
        if (form.getStockFisicoKg() != null) {
            pesoDisponible = Producto.convertirKgAGramos(form.getStockFisicoKg());
        }

        if (gramosPorUnidad == null && pesoDisponible == null) {
            if (form.getCantidadDisponible() == null) {
                throw new IllegalArgumentException("Indica la cantidad disponible o configura las existencias por peso.");
            }
            producto.actualizarStockEnUnidades(form.getCantidadDisponible());
        } else if (gramosPorUnidad == null || pesoDisponible == null) {
            throw new IllegalArgumentException("Para vender por peso, completa el peso disponible en kg y los gramos por unidad de venta.");
        } else {
            producto.establecerStockPorPeso(gramosPorUnidad, pesoDisponible);
        }
    }

    private TipoMovimientoInventario tipoCambioDeExistencias(Existencias anterior, Existencias actual) {
        boolean aumento = anterior.gramos() != null
                ? actual.gramos() > anterior.gramos()
                : actual.unidades() > anterior.unidades();
        return aumento ? TipoMovimientoInventario.ENTRADA : TipoMovimientoInventario.SALIDA;
    }

    private Producto buscarPropioParaActualizar(Long productoId, String correoProductor) {
        Usuario productor = buscarUsuario(correoProductor);
        return productoRepository.buscarPropioParaActualizar(productoId, productor.getId())
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado o sin permisos para modificarlo."));
    }

    private Categoria validarYBuscarCategoria(Long categoriaId) {
        Categoria categoria = categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new IllegalArgumentException("La categoría seleccionada no existe."));
        if (!categoria.isActiva()) {
            throw new IllegalArgumentException("La categoría seleccionada está inactiva.");
        }
        return categoria;
    }

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }

    private String normalizarFiltro(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
