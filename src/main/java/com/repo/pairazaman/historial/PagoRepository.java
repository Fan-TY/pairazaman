package com.repo.pairazaman.historial;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Long> {

    // Listar todos los pagos ordenados del más reciente al más antiguo
    @EntityGraph(attributePaths = {"cliente", "cobrador"})
    List<Pago> findAllByOrderByIdDesc();

    // Buscar pagos por estado
    @EntityGraph(attributePaths = {"cliente", "cobrador"})
    List<Pago> findByEstadoIgnoreCaseOrderByIdDesc(String estado);

    // Buscar pagos de un cliente
    @EntityGraph(attributePaths = {"cliente", "cobrador"})
    List<Pago> findByClienteIdOrderByIdDesc(Long clienteId);

    // Buscar cuotas pendientes o vencidas de un cliente
    @EntityGraph(attributePaths = {"cliente", "cobrador"})
    List<Pago> findByClienteIdAndEstadoInOrderByFechaVencimientoAsc(
            Long clienteId,
            List<String> estados
    );

    // Calcular deuda pendiente o vencida de un cliente
    @Query("""
        SELECT COALESCE(SUM(p.monto), 0)
        FROM Pago p
        WHERE p.cliente.id = :clienteId
        AND UPPER(p.estado) IN ('PENDIENTE', 'VENCIDO')
        """)
    BigDecimal calcularDeudaCliente(
            @Param("clienteId") Long clienteId
    );

    // Listar morosos incluyendo información del cliente y cobrador
    @Query("""
        SELECT p
        FROM Pago p
        JOIN FETCH p.cliente c
        LEFT JOIN FETCH p.cobrador co
        WHERE UPPER(p.estado) = 'VENCIDO'
        ORDER BY p.fechaVencimiento ASC, p.id DESC
        """)
    List<Pago> listarMorosos();

    // Buscar pagos aplicando filtros de estado, cliente, DNI/RUC y comprobante
    @Query("""
        SELECT p
        FROM Pago p
        JOIN FETCH p.cliente c
        LEFT JOIN FETCH p.cobrador co
        WHERE (
            :estado IS NULL
            OR :estado = ''
            OR UPPER(p.estado) = UPPER(:estado)
        )
        AND (
            :filtro IS NULL
            OR :filtro = ''
            OR LOWER(c.nombresRazonSocial)
                LIKE LOWER(CONCAT('%', :filtro, '%'))
            OR LOWER(c.dniRuc)
                LIKE LOWER(CONCAT('%', :filtro, '%'))
            OR LOWER(COALESCE(p.numeroComprobante, ''))
                LIKE LOWER(CONCAT('%', :filtro, '%'))
        )
        ORDER BY p.id DESC
        """)
    List<Pago> buscarConFiltros(
            @Param("estado") String estado,
            @Param("filtro") String filtro
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE Pago p
        SET p.estado = 'VENCIDO'
        WHERE UPPER(p.estado) = 'PENDIENTE'
        AND p.fechaVencimiento IS NOT NULL
        AND p.fechaVencimiento < :hoy
        """)
    int marcarVencidos(@Param("hoy") LocalDate hoy);
}