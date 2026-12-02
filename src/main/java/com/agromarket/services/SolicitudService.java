package com.agromarket.services;

import com.agromarket.dto.SolicitudForm;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Solicitud;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.SolicitudRepository;
import com.agromarket.repositories.UsuarioRepository;
import java.util.List;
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

    public SolicitudService(
            SolicitudRepository solicitudRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository) {
        this.solicitudRepository = solicitudRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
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

        Solicitud solicitud = new Solicitud();
        solicitud.setComprador(comprador);
        solicitud.setProducto(producto);
        solicitud.setProductor(producto.getProductor());
        solicitud.setCantidadSolicitada(form.getCantidadSolicitada());
        solicitud.setUnidad(producto.getUnidadVenta());
        solicitud.setMensaje(limpiarTexto(form.getMensaje()));
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        return solicitudRepository.save(solicitud);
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
            Producto producto = solicitud.getProducto();
            int disponible = producto.getCantidadDisponible();
            int solicitada = solicitud.getCantidadSolicitada();
            if (disponible < solicitada) {
                throw new IllegalArgumentException("No hay stock suficiente para aceptar esta solicitud.");
            }
            int restante = disponible - solicitada;
            producto.setCantidadDisponible(restante);
            if (restante == 0) {
                producto.setEstado(EstadoProducto.AGOTADO);
            }
            productoRepository.save(producto);
        }

        solicitud.setEstado(nuevoEstado);
        solicitud.setRespuestaProductor(limpiarTexto(respuestaProductor));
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
