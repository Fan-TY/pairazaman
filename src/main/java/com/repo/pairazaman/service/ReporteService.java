package com.repo.pairazaman.service;

import com.repo.pairazaman.dto.ReporteDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ReporteService {

    @PersistenceContext
    private EntityManager em;

    public ReporteDto generar(LocalDate desde, LocalDate hasta) {
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        LocalDate inicio = desde == null ? fin.withDayOfMonth(1) : desde;
        if (inicio.isAfter(fin)) {
            LocalDate aux = inicio;
            inicio = fin;
            fin = aux;
        }

        long clientesActivos = contar("select count(c) from Cliente c where c.estado = com.repo.pairazaman.cliente.EstadoCliente.ACTIVO");

        long clientesNuevos = em.createQuery(
                        "select count(c) from Cliente c where c.fechaRegistro >= :d and c.fechaRegistro < :h", Long.class)
                .setParameter("d", inicio.atStartOfDay())
                .setParameter("h", fin.plusDays(1).atStartOfDay())
                .getSingleResult();

        BigDecimal ingresos = sumaPagos("PAGADO", "fechaPago", inicio, fin);
        BigDecimal pendientes = sumaPagos("PENDIENTE", "fechaVencimiento", inicio, fin);
        BigDecimal vencidos = em.createQuery(
                        "select coalesce(sum(p.monto), 0) from Pago p where upper(p.estado) = 'VENCIDO'", BigDecimal.class)
                .getSingleResult();

        long contratosActivos = contar("select count(c) from Contrato c where upper(c.estado) = 'ACTIVO'");

        long instalaciones = em.createQuery(
                        "select count(i) from Instalacion i where i.fechaInstalacion between :d and :h", Long.class)
                .setParameter("d", inicio)
                .setParameter("h", fin)
                .getSingleResult();

        long reclamosPendientes = contar(
                "select count(r) from Reclamo r where upper(r.estado) in ('PENDIENTE','EN_PROCESO')");

        long incidenciasAbiertas = contar(
                "select count(i) from Incidencia i where i.estado in "
                        + "(com.repo.pairazaman.model.EstadoIncidencia.PENDIENTE, "
                        + "com.repo.pairazaman.model.EstadoIncidencia.EN_PROCESO)");

        Map<String, Long> instPorEstado = agrupar(
                "select upper(i.estado), count(i) from Instalacion i "
                        + "where i.fechaInstalacion between :d and :h group by upper(i.estado)",
                inicio, fin);

        Map<String, Long> reclamosPorEstado = agrupar(
                "select upper(r.estado), count(r) from Reclamo r group by upper(r.estado)", null, null);

        Map<String, Long> incPorEstado = agrupar(
                "select str(i.estado), count(i) from Incidencia i group by i.estado", null, null);

        Map<String, Long> contratosPorEstado = agrupar(
                "select upper(c.estado), count(c) from Contrato c group by upper(c.estado)", null, null);

        List<String> etiquetas = new ArrayList<>();
        List<BigDecimal> valores = new ArrayList<>();
        List<Object[]> filas = em.createQuery(
                        "select p.fechaPago, sum(p.monto) from Pago p "
                                + "where upper(p.estado) = 'PAGADO' and p.fechaPago between :d and :h "
                                + "group by p.fechaPago order by p.fechaPago", Object[].class)
                .setParameter("d", inicio)
                .setParameter("h", fin)
                .getResultList();
        for (Object[] fila : filas) {
            etiquetas.add(fila[0].toString());
            valores.add((BigDecimal) fila[1]);
        }

        return new ReporteDto(inicio, fin, clientesActivos, clientesNuevos, ingresos, pendientes, vencidos,
                contratosActivos, instalaciones, reclamosPendientes, incidenciasAbiertas,
                instPorEstado, reclamosPorEstado, incPorEstado, contratosPorEstado, etiquetas, valores);
    }

    public String exportarCsv(ReporteDto r) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("Indicador;Valor\n");
        sb.append("Desde;").append(r.desde()).append('\n');
        sb.append("Hasta;").append(r.hasta()).append('\n');
        sb.append("Clientes activos;").append(r.clientesActivos()).append('\n');
        sb.append("Clientes nuevos;").append(r.clientesNuevos()).append('\n');
        sb.append("Ingresos (S/);").append(r.ingresos()).append('\n');
        sb.append("Pagos pendientes (S/);").append(r.pagosPendientes()).append('\n');
        sb.append("Pagos vencidos (S/);").append(r.pagosVencidos()).append('\n');
        sb.append("Contratos activos;").append(r.contratosActivos()).append('\n');
        sb.append("Instalaciones programadas;").append(r.instalacionesProgramadas()).append('\n');
        sb.append("Reclamos pendientes;").append(r.reclamosPendientes()).append('\n');
        sb.append("Incidencias abiertas;").append(r.incidenciasAbiertas()).append('\n');
        sb.append('\n').append("Ingresos por dia;Monto (S/)\n");
        for (int i = 0; i < r.etiquetasIngresos().size(); i++) {
            sb.append(r.etiquetasIngresos().get(i)).append(';').append(r.valoresIngresos().get(i)).append('\n');
        }
        return sb.toString();
    }

    private long contar(String jpql) {
        return em.createQuery(jpql, Long.class).getSingleResult();
    }

    private BigDecimal sumaPagos(String estado, String campoFecha, LocalDate desde, LocalDate hasta) {
        return em.createQuery(
                        "select coalesce(sum(p.monto), 0) from Pago p where upper(p.estado) = :e "
                                + "and p." + campoFecha + " between :d and :h", BigDecimal.class)
                .setParameter("e", estado)
                .setParameter("d", desde)
                .setParameter("h", hasta)
                .getSingleResult();
    }

    private Map<String, Long> agrupar(String jpql, LocalDate desde, LocalDate hasta) {
        var query = em.createQuery(jpql, Object[].class);
        if (desde != null) {
            query.setParameter("d", desde);
            query.setParameter("h", hasta);
        }
        Map<String, Long> mapa = new LinkedHashMap<>();
        for (Object[] fila : query.getResultList()) {
            mapa.put(String.valueOf(fila[0]), (Long) fila[1]);
        }
        return mapa;
    }
}