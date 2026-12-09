package com.repo.pairazaman.historial;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ContratoRepository extends JpaRepository<Contrato, Long> {

    @Query("select c from Contrato c join fetch c.cliente order by c.codigo")
    List<Contrato> findAllByOrderByCodigoAsc();

    boolean existsByCodigo(String codigo);

    @Query("select c from Contrato c join fetch c.cliente left join fetch c.plan order by c.id desc")
    List<Contrato> listarConDetalle();

    @Query("select c from Contrato c join fetch c.cliente left join fetch c.plan where c.id = :id")
    Optional<Contrato> buscarConDetalle(@Param("id") Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Contrato c set c.estado = 'VENCIDO' "
            + "where c.estado = 'ACTIVO' and c.fechaFin is not null and c.fechaFin < :hoy")
    int marcarVencidos(@Param("hoy") LocalDate hoy);

    @Query("select c from Contrato c join fetch c.cliente "
            + "where c.estado in ('ACTIVO', 'VENCIDO') and c.fechaFin is not null "
            + "and c.fechaFin between :desde and :hasta order by c.fechaFin asc")
    List<Contrato> buscarPorVencimiento(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}