package com.agromarket.repositories;

import com.agromarket.entities.CostoProduccion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para inversiones y gastos de producción.
 */
public interface CostoProduccionRepository extends JpaRepository<CostoProduccion, Long> {

    List<CostoProduccion> findByCicloIdOrderByFechaDescIdDesc(Long cicloId);

    List<CostoProduccion> findByCicloProductorId(Long productorId);

    Optional<CostoProduccion> findByIdAndCicloId(Long id, Long cicloId);
}
