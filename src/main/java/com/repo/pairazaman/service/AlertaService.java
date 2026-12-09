package com.repo.pairazaman.service;

import com.repo.pairazaman.dto.AlertaDto;

import java.util.List;

public interface AlertaService {

    List<AlertaDto> generar();

    int contar();

    int actualizarPagosVencidos();

    void actualizarVencimientos();
}