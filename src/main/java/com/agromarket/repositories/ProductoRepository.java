package com.agromarket.repositories;

import com.agromarket.entities.EstadoProducto;
import com.agromarket.entities.Producto;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para la gestión de productos agrícolas.
 */
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    @EntityGraph(attributePaths = {"categoria"})
    List<Producto> findByProductorIdOrderByFechaCreacionDesc(Long productorId);

    @Query("""
            SELECT p FROM Producto p
            JOIN FETCH p.categoria
            WHERE p.productor.id = :productorId
              AND p.estado = com.agromarket.entities.EstadoProducto.DISPONIBLE
            ORDER BY p.fechaCreacion DESC
            """)
    List<Producto> listarDisponiblesPorProductor(@Param("productorId") Long productorId);

    Optional<Producto> findByIdAndProductorId(Long id, Long productorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.id = :id AND p.productor.id = :productorId")
    Optional<Producto> buscarPropioParaActualizar(@Param("id") Long id, @Param("productorId") Long productorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.id = :id")
    Optional<Producto> buscarParaActualizar(@Param("id") Long id);

    List<Producto> findByEstadoOrderByFechaCreacionDesc(EstadoProducto estado);

    Optional<Producto> findByIdAndEstado(Long id, EstadoProducto estado);

    long countByEstado(EstadoProducto estado);

    long countByCategoriaId(Long categoriaId);

    @Query("SELECT p.categoria.id, COUNT(p) FROM Producto p GROUP BY p.categoria.id")
    List<Object[]> contarProductosAgrupadosPorCategoria();

    @Query("""
            SELECT p FROM Producto p
            JOIN FETCH p.categoria
            JOIN FETCH p.productor
            WHERE (:estado IS NULL OR p.estado = :estado)
            ORDER BY p.fechaCreacion DESC
            """)
    List<Producto> listarParaAdmin(@Param("estado") EstadoProducto estado);

    @Query("""
            SELECT p FROM Producto p
            JOIN FETCH p.categoria
            JOIN FETCH p.productor
            WHERE p.estado = com.agromarket.entities.EstadoProducto.DISPONIBLE
              AND p.cantidadDisponible >= :cantidad
              AND LOWER(p.unidadVenta) = LOWER(:unidad)
            ORDER BY p.fechaCreacion DESC
            """)
    List<Producto> buscarOportunidades(
            @Param("cantidad") Integer cantidad,
            @Param("unidad") String unidad);

    @Query(value = """
            SELECT p FROM Producto p
            JOIN FETCH p.categoria
            JOIN FETCH p.productor
            WHERE (:estado IS NULL OR p.estado = :estado)
            """,
            countQuery = """
            SELECT COUNT(p) FROM Producto p
            WHERE (:estado IS NULL OR p.estado = :estado)
            """)
    Page<Producto> listarParaAdmin(@Param("estado") EstadoProducto estado, Pageable pageable);

    @Query(value = """
            SELECT p FROM Producto p
            JOIN FETCH p.categoria c
            WHERE p.estado = com.agromarket.entities.EstadoProducto.DISPONIBLE
              AND (:nombre IS NULL OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')))
              AND (:categoriaId IS NULL OR c.id = :categoriaId)
              AND (:departamento IS NULL OR LOWER(p.departamento) LIKE LOWER(CONCAT('%', :departamento, '%')))
              AND (:municipio IS NULL OR LOWER(p.municipio) LIKE LOWER(CONCAT('%', :municipio, '%')))
            """,
            countQuery = """
            SELECT COUNT(p) FROM Producto p
            WHERE p.estado = com.agromarket.entities.EstadoProducto.DISPONIBLE
              AND (:nombre IS NULL OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')))
              AND (:categoriaId IS NULL OR p.categoria.id = :categoriaId)
              AND (:departamento IS NULL OR LOWER(p.departamento) LIKE LOWER(CONCAT('%', :departamento, '%')))
              AND (:municipio IS NULL OR LOWER(p.municipio) LIKE LOWER(CONCAT('%', :municipio, '%')))
            """)
    Page<Producto> buscarCatalogoDisponible(
            @Param("nombre") String nombre,
            @Param("categoriaId") Long categoriaId,
            @Param("departamento") String departamento,
            @Param("municipio") String municipio,
            Pageable pageable);
}
