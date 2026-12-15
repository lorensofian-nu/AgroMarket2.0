package com.agromarket.repositories;

import com.agromarket.entities.MovimientoInventario;
import com.agromarket.entities.TipoMovimientoInventario;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para consultar y registrar movimientos del inventario agrícola.
 */
public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {

    @Query("""
            SELECT m FROM MovimientoInventario m
            JOIN FETCH m.producto p
            JOIN FETCH p.categoria
            WHERE m.productor.id = :productorId
              AND (:productoId IS NULL OR p.id = :productoId)
              AND (:tipo IS NULL OR m.tipo = :tipo)
            ORDER BY m.fecha DESC, m.id DESC
            """)
    List<MovimientoInventario> buscarPorProductorConFiltros(
            @Param("productorId") Long productorId,
            @Param("productoId") Long productoId,
            @Param("tipo") TipoMovimientoInventario tipo);

    long countByProductorIdAndTipo(Long productorId, TipoMovimientoInventario tipo);

    @Modifying
    @Query("DELETE FROM MovimientoInventario m WHERE m.producto.id = :productoId")
    void eliminarPorProductoId(@Param("productoId") Long productoId);

    @Modifying
    @Query("UPDATE MovimientoInventario m SET m.unidad = :unidad WHERE m.producto.id = :productoId AND m.unidad IS NULL")
    void conservarUnidadHistorica(@Param("productoId") Long productoId, @Param("unidad") String unidad);
}
