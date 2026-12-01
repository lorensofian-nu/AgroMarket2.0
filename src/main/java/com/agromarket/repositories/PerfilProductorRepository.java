package com.agromarket.repositories;

import com.agromarket.entities.PerfilProductor;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para el perfil comercial de los productores.
 */
public interface PerfilProductorRepository extends JpaRepository<PerfilProductor, Long> {

    Optional<PerfilProductor> findByUsuarioId(Long usuarioId);
}
