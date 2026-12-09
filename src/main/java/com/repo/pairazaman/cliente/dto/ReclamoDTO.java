package com.repo.pairazaman.cliente.dto;

import com.repo.pairazaman.historial.Reclamo;
import java.time.LocalDateTime;

public record ReclamoDTO(
        Long id,
        Long clienteId,
        String clienteNombre,
        String descripcion,
        String tipo,
        String prioridad,
        LocalDateTime fechaRegistro,
        LocalDateTime fechaActualizacion,
        String estado
) {

    public static ReclamoDTO from(Reclamo reclamo) {
        return new ReclamoDTO(
                reclamo.getId(),
                reclamo.getCliente().getId(),
                reclamo.getCliente().getNombresRazonSocial(),
                reclamo.getDescripcion(),
                reclamo.getTipo(),
                reclamo.getPrioridad(),
                reclamo.getFechaRegistro(),
                reclamo.getFechaActualizacion(),
                reclamo.getEstado()
        );
    }
}