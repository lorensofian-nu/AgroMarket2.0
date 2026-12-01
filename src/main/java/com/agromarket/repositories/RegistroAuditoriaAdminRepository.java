package com.agromarket.repositories;

import com.agromarket.entities.RegistroAuditoriaAdmin;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para el registro de operaciones administrativas.
 */
public interface RegistroAuditoriaAdminRepository extends JpaRepository<RegistroAuditoriaAdmin, Long> {

    List<RegistroAuditoriaAdmin> findTop20ByOrderByFechaDesc();
}
