package com.agromarket.repositories;

import com.agromarket.entities.Resena;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para reseñas básicas de productos.
 */
public interface ResenaRepository extends JpaRepository<Resena, Long> {

    @Query("""
            SELECT r FROM Resena r
            JOIN FETCH r.autor a
            WHERE r.producto.id = :productoId
            ORDER BY r.fechaCreacion DESC
            """)
    List<Resena> findByProductoIdConAutor(@Param("productoId") Long productoId);

    boolean existsByProductoIdAndAutorId(Long productoId, Long autorId);
}
