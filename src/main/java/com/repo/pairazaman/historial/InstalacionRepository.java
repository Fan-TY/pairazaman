package com.repo.pairazaman.historial;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface InstalacionRepository extends JpaRepository<Instalacion, Long> {

    List<Instalacion> findAllByOrderByFechaInstalacionDescHoraDesc();

    List<Instalacion> findByFechaInstalacionBetweenOrderByFechaInstalacionAscHoraAsc(LocalDate desde, LocalDate hasta);

    /** Sirve para evitar que un técnico tenga dos órdenes el mismo día a la misma hora. */
    List<Instalacion> findByTecnicoIdAndFechaInstalacionAndHora(Long tecnicoId, LocalDate fecha, LocalTime hora);

    @Query("SELECT i FROM Instalacion i "
            + "LEFT JOIN FETCH i.cliente "
            + "LEFT JOIN FETCH i.tecnico "
            + "LEFT JOIN FETCH i.contrato ct "
            + "LEFT JOIN FETCH ct.cliente "
            + "WHERE i.fechaInstalacion BETWEEN :desde AND :hasta "
            + "AND (i.estado IS NULL OR UPPER(i.estado) <> 'COMPLETADO') "
            + "ORDER BY i.fechaInstalacion ASC, i.hora ASC")
    List<Instalacion> buscarProximas(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}