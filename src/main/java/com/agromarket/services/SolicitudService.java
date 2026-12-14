package com.agromarket.services;

import com.agromarket.dto.SolicitudForm;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Producto.Existencias;
import com.agromarket.entities.Solicitud;
import com.agromarket.entities.TipoMovimientoInventario;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.SolicitudRepository;
import com.agromarket.repositories.UsuarioRepository;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio para solicitudes comerciales entre compradores y productores.
 */
@Service
public class SolicitudService {

    private final SolicitudRepository solicitudRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioService inventarioService;
    private final AlertaService alertaService;
    private final CostosProduccionService costosProduccionService;

    public SolicitudService(
            SolicitudRepository solicitudRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            InventarioService inventarioService,
            AlertaService alertaService,
            CostosProduccionService costosProduccionService) {
        this.solicitudRepository = solicitudRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.inventarioService = inventarioService;
        this.alertaService = alertaService;
        this.costosProduccionService = costosProduccionService;
    }

    @Transactional
    public Solicitud crear(String correoComprador, SolicitudForm form) {
        Usuario comprador = buscarUsuario(correoComprador);
        Producto producto = productoRepository.findByIdAndEstado(form.getProductoId(), EstadoProducto.DISPONIBLE)
                .orElseThrow(() -> new IllegalArgumentException("El producto no está disponible para solicitudes."));

        if (producto.getProductor().getId().equals(comprador.getId())) {
            throw new IllegalArgumentException("No puedes enviar una solicitud sobre tu propio producto.");
        }
        if (form.getCantidadSolicitada() == null || form.getCantidadSolicitada() < 1) {
            throw new IllegalArgumentException("La cantidad solicitada debe ser al menos 1.");
        }
        if (form.getCantidadSolicitada() > producto.getCantidadDisponible()) {
            throw new IllegalArgumentException(
                    "La cantidad solicitada supera el stock disponible (" + producto.getCantidadDisponible() + ").");
        }
        if (solicitudRepository.existsByProductoIdAndCompradorIdAndEstado(
                producto.getId(), comprador.getId(), EstadoSolicitud.PENDIENTE)) {
            throw new IllegalArgumentException("Ya tienes una solicitud pendiente para este producto.");
        }

        Solicitud solicitud = new Solicitud();
        solicitud.setComprador(comprador);
        solicitud.setProducto(producto);
        solicitud.setProductor(producto.getProductor());
        solicitud.setCantidadSolicitada(form.getCantidadSolicitada());
        solicitud.setUnidad(producto.getUnidadVenta());
        solicitud.setPesoUnidadVentaGramos(producto.getPesoUnidadVentaGramos());
        solicitud.setPrecioUnitario(producto.getPrecio());
        solicitud.setMensaje(limpiarTexto(form.getMensaje()));
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        Solicitud guardada = solicitudRepository.save(solicitud);
        alertaService.avisarNuevaSolicitud(guardada);
        return guardada;
    }

    @Transactional(readOnly = true)
    public List<Solicitud> listarPorComprador(String correoComprador) {
        Usuario comprador = buscarUsuario(correoComprador);
        return solicitudRepository.findByCompradorIdConDetalle(comprador.getId());
    }

    @Transactional(readOnly = true)
    public List<Solicitud> listarPorProductor(String correoProductor) {
        Usuario productor = buscarUsuario(correoProductor);
        return solicitudRepository.findByProductorIdConDetalle(productor.getId());
    }

    @Transactional
    public Solicitud responder(
            Long solicitudId,
            String correoProductor,
            EstadoSolicitud nuevoEstado,
            String respuestaProductor) {
        if (nuevoEstado != EstadoSolicitud.ACEPTADA && nuevoEstado != EstadoSolicitud.RECHAZADA) {
            throw new IllegalArgumentException("Estado de respuesta inválido.");
        }
        Usuario productor = buscarUsuario(correoProductor);
        Solicitud solicitud = solicitudRepository.findByIdAndProductorId(solicitudId, productor.getId())
                .orElseThrow(() -> new IllegalArgumentException("Solicitud no encontrada o sin permisos."));

        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            throw new IllegalArgumentException("Solo se pueden responder solicitudes en estado PENDIENTE.");
        }

        if (nuevoEstado == EstadoSolicitud.ACEPTADA) {
            Producto producto = productoRepository.buscarParaActualizar(solicitud.getProducto().getId())
                    .orElseThrow(() -> new IllegalArgumentException("El producto de la solicitud ya no está disponible."));
            if (!solicitud.getUnidad().equalsIgnoreCase(producto.getUnidadVenta())
                    || !Objects.equals(solicitud.getPesoUnidadVentaGramos(), producto.getPesoUnidadVentaGramos())) {
                throw new IllegalArgumentException("La unidad de venta cambió. Pide al comprador que envíe una nueva solicitud.");
            }
            Existencias anterior = producto.getExistencias();
            int solicitada = solicitud.getCantidadSolicitada();
            if (anterior.unidades() < solicitada) {
                throw new IllegalArgumentException("No hay stock suficiente para aceptar esta solicitud.");
            }
            int restante = anterior.unidades() - solicitada;
            producto.actualizarStockEnUnidades(restante);
            if (restante == 0 && producto.getEstado() == EstadoProducto.DISPONIBLE) {
                producto.setEstado(EstadoProducto.AGOTADO);
            }
            productoRepository.save(producto);
            inventarioService.registrarMovimientoSistema(
                    producto,
                    TipoMovimientoInventario.SALIDA,
                    anterior,
                    "Solicitud aceptada #" + solicitud.getId(),
                    "SOLICITUD-" + solicitud.getId());
            costosProduccionService.registrarVentaDesdeSolicitud(solicitud, producto);
        }

        solicitud.setEstado(nuevoEstado);
        solicitud.setRespuestaProductor(limpiarTexto(respuestaProductor));
        alertaService.avisarRespuesta(solicitud);
        return solicitudRepository.save(solicitud);
    }

    @Transactional
    public Solicitud cancelar(Long solicitudId, String correoComprador) {
        Usuario comprador = buscarUsuario(correoComprador);
        Solicitud solicitud = solicitudRepository.findByIdAndCompradorId(solicitudId, comprador.getId())
                .orElseThrow(() -> new IllegalArgumentException("Solicitud no encontrada o sin permisos."));

        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            throw new IllegalArgumentException("Solo se pueden cancelar solicitudes en estado PENDIENTE.");
        }
        solicitud.setEstado(EstadoSolicitud.CANCELADA);
        alertaService.avisarCancelacion(solicitud);
        return solicitudRepository.save(solicitud);
    }

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }

    private String limpiarTexto(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
