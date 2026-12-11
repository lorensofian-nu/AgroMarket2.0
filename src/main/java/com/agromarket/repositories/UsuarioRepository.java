package com.agromarket.repositories;

import com.agromarket.entities.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para la gestión de cuentas de usuario.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    long countByActivoTrue();

    long countByActivoFalse();

    @Query("""
            SELECT u FROM Usuario u
            WHERE (:q IS NULL OR LOWER(u.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(u.correo) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY u.fechaRegistro DESC
            """)
    List<Usuario> buscarParaAdmin(@Param("q") String q);

    @Query(value = """
            SELECT u FROM Usuario u
            WHERE (:q IS NULL OR LOWER(u.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(u.correo) LIKE LOWER(CONCAT('%', :q, '%')))
            """,
            countQuery = """
            SELECT COUNT(u) FROM Usuario u
            WHERE (:q IS NULL OR LOWER(u.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(u.correo) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Usuario> buscarParaAdmin(@Param("q") String q, Pageable pageable);
}
