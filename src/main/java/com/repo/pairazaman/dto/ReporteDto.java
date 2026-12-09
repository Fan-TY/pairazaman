package com.repo.pairazaman.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ReporteDto(
        LocalDate desde,
        LocalDate hasta,
        long clientesActivos,
        long clientesNuevos,
        BigDecimal ingresos,
        BigDecimal pagosPendientes,
        BigDecimal pagosVencidos,
        long contratosActivos,
        long instalacionesProgramadas,
        long reclamosPendientes,
        long incidenciasAbiertas,
        Map<String, Long> instalacionesPorEstado,
        Map<String, Long> reclamosPorEstado,
        Map<String, Long> incidenciasPorEstado,
        Map<String, Long> contratosPorEstado,
        List<String> etiquetasIngresos,
        List<BigDecimal> valoresIngresos
) {
}