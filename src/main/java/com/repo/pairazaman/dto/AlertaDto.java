package com.repo.pairazaman.dto;

import com.repo.pairazaman.model.Prioridad;
import com.repo.pairazaman.model.TipoAlerta;

import java.time.LocalDate;

public record AlertaDto(
        TipoAlerta tipo,
        Prioridad prioridad,
        String titulo,
        String detalle,
        LocalDate fecha,
        String enlace
) {
}