package com.repo.pairazaman.historial;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ReclamoRepository extends JpaRepository<Reclamo, Long> {

    @Query("select r from Reclamo r join fetch r.cliente "
            + "where (:estado is null or r.estado = :estado) "
            + "and (:prioridad is null or r.prioridad = :prioridad) "
            + "order by r.fechaRegistro desc")
    List<Reclamo> filtrar(@Param("estado") String estado, @Param("prioridad") String prioridad);

    long countByEstado(String estado);
}