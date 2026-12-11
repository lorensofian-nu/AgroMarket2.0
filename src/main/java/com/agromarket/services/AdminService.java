package com.agromarket.services;

import com.agromarket.dto.CategoriaForm;
import com.agromarket.entities.Categoria;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Producto;
import com.agromarket.entities.RegistroAuditoriaAdmin;
import com.agromarket.entities.Solicitud;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.CategoriaRepository;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.RegistroAuditoriaAdminRepository;
import com.agromarket.repositories.ResenaRepository;
import com.agromarket.repositories.SolicitudRepository;
import com.agromarket.repositories.UsuarioRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio centralizado para los módulos del panel administrativo y su auditoría.
 */
@Service
public class AdminService {

    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final SolicitudRepository solicitudRepository;
    private final ResenaRepository resenaRepository;
    private final RegistroAuditoriaAdminRepository auditoriaRepository;
    private final ProductoService productoService;

    public AdminService(
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            SolicitudRepository solicitudRepository,
            ResenaRepository resenaRepository,
            RegistroAuditoriaAdminRepository auditoriaRepository,
            ProductoService productoService) {
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.solicitudRepository = solicitudRepository;
        this.resenaRepository = resenaRepository;
        this.auditoriaRepository = auditoriaRepository;
        this.productoService = productoService;
    }

    @Transactional(readOnly = true)
    public ResumenEstadisticas obtenerResumen() {
        return new ResumenEstadisticas(
                usuarioRepository.count(),
                usuarioRepository.countByActivoTrue(),
                usuarioRepository.countByActivoFalse(),
                productoRepository.count(),
                productoRepository.countByEstado(EstadoProducto.PENDIENTE_APROBACION),
                productoRepository.countByEstado(EstadoProducto.DISPONIBLE),
                productoRepository.countByEstado(EstadoProducto.AGOTADO),
                productoRepository.countByEstado(EstadoProducto.RECHAZADO),
                productoRepository.countByEstado(EstadoProducto.INACTIVO),
                categoriaRepository.count(),
                solicitudRepository.count(),
                solicitudRepository.countByEstado(EstadoSolicitud.PENDIENTE),
                solicitudRepository.countByEstado(EstadoSolicitud.ACEPTADA),
                solicitudRepository.countByEstado(EstadoSolicitud.RECHAZADA),
                resenaRepository.count());
    }

    @Transactional(readOnly = true)
    public List<RegistroAuditoriaAdmin> listarAuditoriaReciente() {
        return auditoriaRepository.findTop20ByOrderByFechaDesc();
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarUsuarios(String busqueda) {
        String filtro = (busqueda == null || busqueda.trim().isEmpty()) ? null : busqueda.trim();
        return usuarioRepository.buscarParaAdmin(filtro);
    }

    @Transactional(readOnly = true)
    public Page<Usuario> listarUsuarios(String busqueda, Pageable pageable) {
        String filtro = (busqueda == null || busqueda.trim().isEmpty()) ? null : busqueda.trim();
        return usuarioRepository.buscarParaAdmin(filtro, pageable);
    }

    @Transactional
    public Usuario cambiarEstadoUsuario(Long usuarioId, boolean activar, String adminCorreo) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        if (!activar && usuario.getCorreo().equalsIgnoreCase(adminCorreo)) {
            throw new IllegalArgumentException("No puedes suspender tu propia cuenta de administrador.");
        }
        usuario.setActivo(activar);
        Usuario guardado = usuarioRepository.save(usuario);
        registrarAuditoria(
                adminCorreo,
                activar ? "ACTIVAR_USUARIO" : "SUSPENDER_USUARIO",
                "Usuario",
                guardado.getId(),
                guardado.getCorreo());
        return guardado;
    }

    @Transactional(readOnly = true)
    public List<Producto> listarProductos(EstadoProducto estado) {
        return productoRepository.listarParaAdmin(estado);
    }

    @Transactional(readOnly = true)
    public Page<Producto> listarProductos(EstadoProducto estado, Pageable pageable) {
        return productoRepository.listarParaAdmin(estado, pageable);
    }

    @Transactional
    public Producto aprobarProducto(Long productoId, String adminCorreo) {
        Producto aprobado = productoService.aprobar(productoId);
        registrarAuditoria(adminCorreo, "APROBAR_PRODUCTO", "Producto", aprobado.getId(), aprobado.getNombre());
        return aprobado;
    }

    @Transactional
    public Producto rechazarProducto(Long productoId, String motivo, String adminCorreo) {
        Producto rechazado = productoService.rechazar(productoId, motivo);
        registrarAuditoria(adminCorreo, "RECHAZAR_PRODUCTO", "Producto", rechazado.getId(), motivo.trim());
        return rechazado;
    }

    @Transactional
    public Producto suspenderProducto(Long productoId, String adminCorreo) {
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        producto.setEstado(EstadoProducto.INACTIVO);
        Producto guardado = productoRepository.save(producto);
        registrarAuditoria(adminCorreo, "SUSPENDER_PRODUCTO", "Producto", guardado.getId(), guardado.getNombre());
        return guardado;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarCategorias() {
        return categoriaRepository.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> contarProductosPorCategoria() {
        Map<Long, Long> conteo = new LinkedHashMap<>();
        for (Categoria cat : listarCategorias()) {
            conteo.put(cat.getId(), 0L);
        }
        for (Object[] fila : productoRepository.contarProductosAgrupadosPorCategoria()) {
            Long categoriaId = (Long) fila[0];
            Long total = (Long) fila[1];
            conteo.put(categoriaId, total);
        }
        return conteo;
    }

    @Transactional(readOnly = true)
    public Categoria buscarCategoria(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada."));
    }

    @Transactional
    public Categoria crearCategoria(CategoriaForm form, String adminCorreo) {
        String nombre = form.getNombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException("Ya existe una categoría con ese nombre.");
        }
        Categoria categoria = new Categoria();
        categoria.setNombre(nombre);
        categoria.setDescripcion(limpiarTexto(form.getDescripcion()));
        categoria.setActiva(true);
        Categoria guardada = categoriaRepository.save(categoria);
        registrarAuditoria(adminCorreo, "CREAR_CATEGORIA", "Categoria", guardada.getId(), guardada.getNombre());
        return guardada;
    }

    @Transactional
    public Categoria actualizarCategoria(Long id, CategoriaForm form, String adminCorreo) {
        Categoria categoria = buscarCategoria(id);
        String nombre = form.getNombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new IllegalArgumentException("Ya existe otra categoría con ese nombre.");
        }
        categoria.setNombre(nombre);
        categoria.setDescripcion(limpiarTexto(form.getDescripcion()));
        Categoria guardada = categoriaRepository.save(categoria);
        registrarAuditoria(adminCorreo, "EDITAR_CATEGORIA", "Categoria", guardada.getId(), guardada.getNombre());
        return guardada;
    }

    @Transactional
    public Categoria cambiarEstadoCategoria(Long id, boolean activa, String adminCorreo) {
        Categoria categoria = buscarCategoria(id);
        categoria.setActiva(activa);
        Categoria guardada = categoriaRepository.save(categoria);
        registrarAuditoria(
                adminCorreo,
                activa ? "ACTIVAR_CATEGORIA" : "DESACTIVAR_CATEGORIA",
                "Categoria",
                guardada.getId(),
                guardada.getNombre());
        return guardada;
    }

    @Transactional(readOnly = true)
    public List<Solicitud> listarSolicitudes() {
        return solicitudRepository.findAllConDetalle();
    }

    private void registrarAuditoria(String adminCorreo, String accion, String entidad, Long entidadId, String detalle) {
        RegistroAuditoriaAdmin registro = new RegistroAuditoriaAdmin();
        registro.setAdminCorreo(adminCorreo);
        registro.setAccion(accion);
        registro.setEntidad(entidad);
        registro.setEntidadId(entidadId);
        registro.setDetalle(detalle);
        auditoriaRepository.save(registro);
    }

    private String limpiarTexto(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public record ResumenEstadisticas(
            long totalUsuarios,
            long usuariosActivos,
            long usuariosSuspendidos,
            long totalProductos,
            long productosPendientes,
            long productosDisponibles,
            long productosAgotados,
            long productosRechazados,
            long productosInactivos,
            long totalCategorias,
            long totalSolicitudes,
            long solicitudesPendientes,
            long solicitudesAceptadas,
            long solicitudesRechazadas,
            long totalResenas) {
    }
}
