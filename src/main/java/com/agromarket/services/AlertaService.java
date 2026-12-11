package com.agromarket.services;

import com.agromarket.entities.Alerta;
import com.agromarket.entities.BusquedaCompra;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Solicitud;
import com.agromarket.entities.TipoAlerta;
import com.agromarket.repositories.AlertaRepository;
import com.agromarket.repositories.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea y consulta las alertas comerciales de cada usuario.
 */
@Service
public class AlertaService {

    private final AlertaRepository alertaRepository;
    private final UsuarioRepository usuarioRepository;

    public AlertaService(AlertaRepository alertaRepository, UsuarioRepository usuarioRepository) {
        this.alertaRepository = alertaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /** Avisa al productor que un comprador pidió uno de sus productos. */
    @Transactional
    public void avisarNuevaSolicitud(Solicitud solicitud) {
        alertaRepository.save(new Alerta(
                solicitud.getProductor(),
                TipoAlerta.COMPRADOR_INTERESADO,
                solicitud.getComprador().getNombre() + " quiere " + describirPedido(solicitud) + ".",
                "/productor/solicitudes"));
    }

    /** Avisa al comprador que el productor aceptó o rechazó su solicitud. */
    @Transactional
    public void avisarRespuesta(Solicitud solicitud) {
        String accion = solicitud.getEstado() == EstadoSolicitud.ACEPTADA ? " aceptó" : " rechazó";
        alertaRepository.save(new Alerta(
                solicitud.getComprador(),
                TipoAlerta.SOLICITUD_RESPONDIDA,
                solicitud.getProductor().getNombre() + accion + " tu solicitud de " + describirPedido(solicitud) + ".",
                "/comprador/solicitudes"));
    }

    /** Avisa al productor que el comprador retiró una solicitud pendiente. */
    @Transactional
    public void avisarCancelacion(Solicitud solicitud) {
        alertaRepository.save(new Alerta(
                solicitud.getProductor(),
                TipoAlerta.SOLICITUD_CANCELADA,
                solicitud.getComprador().getNombre() + " canceló su solicitud de " + describirPedido(solicitud) + ".",
                "/productor/solicitudes"));
    }

    /** Avisa al dueño de un producto que alguien busca justo lo que vende. */
    @Transactional
    public void avisarOportunidad(BusquedaCompra busqueda, Producto producto) {
        String zona = busqueda.getDepartamento() == null ? "" : " en " + busqueda.getDepartamento();
        alertaRepository.save(new Alerta(
                producto.getProductor(),
                TipoAlerta.OPORTUNIDAD_VENTA,
                busqueda.getComprador().getNombre() + " busca " + busqueda.getCantidad() + " " + busqueda.getUnidad()
                        + " de " + busqueda.getProducto() + zona + ". Tu producto \"" + producto.getNombre()
                        + "\" coincide. Escríbele a " + busqueda.getComprador().getCorreo() + ".",
                null));
    }

    @Transactional(readOnly = true)
    public List<Alerta> listar(String correo) {
        return alertaRepository.findTop50ByDestinatarioCorreoIgnoreCaseOrderByIdDesc(correo);
    }

    @Transactional(readOnly = true)
    public long contarSinLeer(String correo) {
        return alertaRepository.countByDestinatarioCorreoIgnoreCaseAndLeidaFalse(correo);
    }

    /** Marca como leída una alerta propia y la devuelve para poder abrir su enlace. */
    @Transactional
    public Alerta marcarLeida(Long alertaId, String correo) {
        Alerta alerta = alertaRepository.findByIdAndDestinatarioCorreoIgnoreCase(alertaId, correo)
                .orElseThrow(() -> new IllegalArgumentException("Alerta no encontrada o sin permisos."));
        alerta.setLeida(true);
        return alerta;
    }

    @Transactional
    public void marcarTodasLeidas(String correo) {
        usuarioRepository.findByCorreoIgnoreCase(correo)
                .ifPresent(usuario -> alertaRepository.marcarTodasLeidas(usuario.getId()));
    }

    private String describirPedido(Solicitud solicitud) {
        return solicitud.getCantidadSolicitada() + " " + solicitud.getUnidad()
                + " de \"" + solicitud.getProducto().getNombre() + "\"";
    }
}
