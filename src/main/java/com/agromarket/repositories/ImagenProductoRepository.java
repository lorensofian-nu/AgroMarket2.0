package com.agromarket.repositories;

import com.agromarket.entities.ImagenProducto;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para las referencias de imágenes de productos.
 */
public interface ImagenProductoRepository extends JpaRepository<ImagenProducto, Long> {

    Optional<ImagenProducto> findByIdAndProductoId(Long id, Long productoId);
}
