package com.agromarket.repositories;

import com.agromarket.entities.EstadoSolicitud;
import com.agromarket.entities.Solicitud;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para solicitudes comerciales.
 */
public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    @Query("""
            SELECT s FROM Solicitud s
            JOIN FETCH s.producto p
            JOIN FETCH s.productor pr
            WHERE s.comprador.id = :compradorId
            ORDER BY s.fechaCreacion DESC
            """)
    List<Solicitud> findByCompradorIdConDetalle(@Param("compradorId") Long compradorId);

    @Query("""
            SELECT s FROM Solicitud s
            JOIN FETCH s.producto p
            JOIN FETCH s.comprador c
            WHERE s.productor.id = :productorId
            ORDER BY s.fechaCreacion DESC
            """)
    List<Solicitud> findByProductorIdConDetalle(@Param("productorId") Long productorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Solicitud> findByIdAndProductorId(Long id, Long productorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Solicitud> findByIdAndCompradorId(Long id, Long compradorId);

    boolean existsByProductoIdAndCompradorIdAndEstado(Long productoId, Long compradorId, EstadoSolicitud estado);

    long countByProductoId(Long productoId);

    long countByEstado(EstadoSolicitud estado);

    @Query("""
            SELECT s FROM Solicitud s
            JOIN FETCH s.producto
            JOIN FETCH s.comprador
            JOIN FETCH s.productor
            ORDER BY s.fechaCreacion DESC
            """)
    List<Solicitud> findAllConDetalle();
}
