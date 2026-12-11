package com.agromarket.repositories;

import com.agromarket.entities.VentaCiclo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para las ventas registradas en los ciclos de cosecha.
 */
public interface VentaCicloRepository extends JpaRepository<VentaCiclo, Long> {

    List<VentaCiclo> findByCicloIdOrderByFechaDescIdDesc(Long cicloId);

    List<VentaCiclo> findByCicloProductorId(Long productorId);

    Optional<VentaCiclo> findByIdAndCicloId(Long id, Long cicloId);

    boolean existsBySolicitudId(Long solicitudId);
}
