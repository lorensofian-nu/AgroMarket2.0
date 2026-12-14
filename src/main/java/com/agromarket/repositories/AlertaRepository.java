package com.agromarket.repositories;

import com.agromarket.entities.Alerta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositorio JPA para alertas comerciales. Toda consulta filtra por destinatario.
 */
public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    List<Alerta> findTop50ByDestinatarioCorreoIgnoreCaseOrderByIdDesc(String correo);

    Optional<Alerta> findByIdAndDestinatarioCorreoIgnoreCase(Long id, String correo);

    long countByDestinatarioCorreoIgnoreCaseAndLeidaFalse(String correo);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Alerta a SET a.leida = true WHERE a.destinatario.id = :usuarioId AND a.leida = false")
    int marcarTodasLeidas(@Param("usuarioId") Long usuarioId);
}
