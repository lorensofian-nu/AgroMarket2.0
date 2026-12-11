package com.agromarket.services;

import com.agromarket.dto.ResenaForm;
import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Producto;
import com.agromarket.entities.Resena;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.ProductoRepository;
import com.agromarket.repositories.ResenaRepository;
import com.agromarket.repositories.SolicitudRepository;
import com.agromarket.repositories.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio para reseñas y reputación de productos y productores.
 */
@Service
public class ResenaService {

    private final ResenaRepository resenaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final SolicitudRepository solicitudRepository;

    public ResenaService(
            ResenaRepository resenaRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            SolicitudRepository solicitudRepository) {
        this.resenaRepository = resenaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.solicitudRepository = solicitudRepository;
    }

    @Transactional(readOnly = true)
    public List<Resena> listarPorProducto(Long productoId) {
        return resenaRepository.findByProductoIdConAutor(productoId);
    }

    @Transactional(readOnly = true)
    public double obtenerPromedioProducto(Long productoId) {
        Double promedio = resenaRepository.promedioCalificacionPorProducto(productoId);
        return promedio == null ? 0.0 : Math.round(promedio * 10.0) / 10.0;
    }

    @Transactional(readOnly = true)
    public long contarResenasProducto(Long productoId) {
        return resenaRepository.countByProductoId(productoId);
    }

    @Transactional(readOnly = true)
    public List<Resena> listarPorProductor(Long productorId) {
        return resenaRepository.findByProductorIdConAutorYProducto(productorId);
    }

    @Transactional(readOnly = true)
    public double obtenerPromedioProductor(Long productorId) {
        Double promedio = resenaRepository.promedioCalificacionPorProductor(productorId);
        return promedio == null ? 0.0 : Math.round(promedio * 10.0) / 10.0;
    }

    @Transactional(readOnly = true)
    public long contarResenasProductor(Long productorId) {
        return resenaRepository.contarPorProductorId(productorId);
    }

    @Transactional
    public Resena crear(String correoAutor, ResenaForm form) {
        Usuario autor = usuarioRepository.findByCorreoIgnoreCase(correoAutor)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        Producto producto = productoRepository.findByIdAndEstado(form.getProductoId(), EstadoProducto.DISPONIBLE)
                .orElseThrow(() -> new IllegalArgumentException("El producto no está disponible para reseñas."));

        if (producto.getProductor().getId().equals(autor.getId())) {
            throw new IllegalArgumentException("No puedes reseñar tu propio producto.");
        }
        if (!solicitudRepository.existsByProductoIdAndCompradorIdAndEstado(
                producto.getId(), autor.getId(), EstadoSolicitud.ACEPTADA)) {
            throw new IllegalArgumentException(
                    "Solo puedes reseñar productos cuya solicitud haya sido aceptada por el productor.");
        }
        if (resenaRepository.existsByProductoIdAndAutorId(producto.getId(), autor.getId())) {
            throw new IllegalArgumentException("Ya publicaste una reseña para este producto.");
        }

        Resena resena = new Resena();
        resena.setAutor(autor);
        resena.setProducto(producto);
        resena.setCalificacion(form.getCalificacion());
        resena.setComentario(form.getComentario().trim());
        return resenaRepository.save(resena);
    }
}