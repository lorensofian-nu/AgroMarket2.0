package com.agromarket.repositories;

import com.agromarket.entities.CicloProduccion;
import com.agromarket.entities.EstadoCiclo;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para los ciclos de cosecha del productor.
 */
public interface CicloProduccionRepository extends JpaRepository<CicloProduccion, Long> {

    @Query("""
            SELECT c FROM CicloProduccion c
            JOIN FETCH c.producto
            WHERE c.productor.id = :productorId
            ORDER BY c.estado ASC, c.fechaInicio DESC, c.id DESC
            """)
    List<CicloProduccion> findByProductorIdConProducto(@Param("productorId") Long productorId);

    @Query("""
            SELECT c FROM CicloProduccion c
            JOIN FETCH c.producto
            WHERE c.id = :id AND c.productor.id = :productorId
            """)
    Optional<CicloProduccion> findPropioConProducto(@Param("id") Long id, @Param("productorId") Long productorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CicloProduccion c WHERE c.id = :id AND c.productor.id = :productorId")
    Optional<CicloProduccion> findPropioParaActualizar(@Param("id") Long id, @Param("productorId") Long productorId);

    boolean existsByProductoIdAndEstado(Long productoId, EstadoCiclo estado);

    boolean existsByProductoId(Long productoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CicloProduccion> findFirstByProductoIdAndEstadoOrderByFechaInicioDesc(Long productoId, EstadoCiclo estado);
}
