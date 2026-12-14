package com.agromarket.repositories;

import com.agromarket.entities.Resena;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para reseñas y reputación de productos y productores.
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

    @Query("""
            SELECT COALESCE(AVG(r.calificacion), 0.0)
            FROM Resena r
            WHERE r.producto.id = :productoId
            """)
    Double promedioCalificacionPorProducto(@Param("productoId") Long productoId);

    long countByProductoId(Long productoId);

    @Query("""
            SELECT r FROM Resena r
            JOIN FETCH r.autor a
            JOIN FETCH r.producto p
            WHERE p.productor.id = :productorId
            ORDER BY r.fechaCreacion DESC
            """)
    List<Resena> findByProductorIdConAutorYProducto(@Param("productorId") Long productorId);

    @Query("""
            SELECT COALESCE(AVG(r.calificacion), 0.0)
            FROM Resena r
            WHERE r.producto.productor.id = :productorId
            """)
    Double promedioCalificacionPorProductor(@Param("productorId") Long productorId);

    @Query("""
            SELECT COUNT(r)
            FROM Resena r
            WHERE r.producto.productor.id = :productorId
            """)
    long contarPorProductorId(@Param("productorId") Long productorId);
}