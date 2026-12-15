package com.agromarket.repositories;

import com.agromarket.entities.HistorialPrecio;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para consultar y registrar precios históricos agrícolas.
 */
public interface HistorialPrecioRepository extends JpaRepository<HistorialPrecio, Long> {

    @Query("""
            SELECT h FROM HistorialPrecio h
            JOIN FETCH h.producto p
            WHERE p.id = :productoId
              AND LOWER(h.region) = LOWER(:region)
              AND LOWER(h.unidadMedida) = LOWER(:unidadMedida)
            ORDER BY h.fechaPrecio ASC, h.id ASC
            """)
    List<HistorialPrecio> buscarSerieComparable(
            @Param("productoId") Long productoId,
            @Param("region") String region,
            @Param("unidadMedida") String unidadMedida);

    @Query("""
            SELECT h FROM HistorialPrecio h
            JOIN FETCH h.producto p
            WHERE (:productoId IS NULL OR p.id = :productoId)
              AND (:region IS NULL OR LOWER(h.region) = LOWER(:region))
              AND (:unidadMedida IS NULL OR LOWER(h.unidadMedida) = LOWER(:unidadMedida))
            ORDER BY h.fechaPrecio DESC, h.id DESC
            """)
    List<HistorialPrecio> buscarConFiltros(
            @Param("productoId") Long productoId,
            @Param("region") String region,
            @Param("unidadMedida") String unidadMedida);

    @Query("SELECT DISTINCT h.region FROM HistorialPrecio h ORDER BY h.region ASC")
    List<String> listarRegionesDisponibles();

    @Query("SELECT DISTINCT h.unidadMedida FROM HistorialPrecio h ORDER BY h.unidadMedida ASC")
    List<String> listarUnidadesDisponibles();

    @Modifying
    @Query("DELETE FROM HistorialPrecio h WHERE h.producto.id = :productoId")
    void eliminarPorProductoId(@Param("productoId") Long productoId);
}
