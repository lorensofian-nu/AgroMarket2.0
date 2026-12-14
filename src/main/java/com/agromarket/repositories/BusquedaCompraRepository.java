package com.agromarket.repositories;

import com.agromarket.entities.BusquedaCompra;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para las búsquedas publicadas por compradores.
 */
public interface BusquedaCompraRepository extends JpaRepository<BusquedaCompra, Long> {

    List<BusquedaCompra> findByCompradorIdOrderByIdDesc(Long compradorId);

    Optional<BusquedaCompra> findByIdAndCompradorId(Long id, Long compradorId);

    long countByCompradorIdAndActivaTrue(Long compradorId);

    boolean existsByCompradorIdAndActivaTrueAndProductoIgnoreCase(Long compradorId, String producto);
}
