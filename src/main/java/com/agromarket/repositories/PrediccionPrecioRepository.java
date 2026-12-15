package com.agromarket.repositories;

import com.agromarket.entities.PrediccionPrecio;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para almacenar y consultar predicciones orientativas de precios.
 */
public interface PrediccionPrecioRepository extends JpaRepository<PrediccionPrecio, Long> {

    @Query("""
            SELECT pr FROM PrediccionPrecio pr
            JOIN FETCH pr.producto p
            WHERE pr.id = :id
            """)
    Optional<PrediccionPrecio> findByIdConProducto(@Param("id") Long id);

    @Query("""
            SELECT pr FROM PrediccionPrecio pr
            JOIN FETCH pr.producto p
            ORDER BY pr.fechaGeneracion DESC, pr.id DESC
            """)
    List<PrediccionPrecio> listarRecientes(Pageable pageable);

    @Modifying
    @Query("DELETE FROM PrediccionPrecio pr WHERE pr.producto.id = :productoId")
    void eliminarPorProductoId(@Param("productoId") Long productoId);
}
