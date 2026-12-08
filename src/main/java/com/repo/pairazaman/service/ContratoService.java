package com.repo.pairazaman.service;

import com.repo.pairazaman.cliente.Cliente;
import com.repo.pairazaman.dto.ContratoFormDto;
import com.repo.pairazaman.historial.Contrato;
import com.repo.pairazaman.model.EstadoContrato;
import com.repo.pairazaman.model.PlanServicio;

import java.util.List;
import java.util.Optional;
public interface ContratoService {


    List<Contrato> listar(EstadoContrato estado, String busqueda);

    Optional<Contrato> buscarPorId(Long id);

    Contrato crear(ContratoFormDto dto);

    Contrato renovar(Long id, Integer meses);

    Contrato suspender(Long id);

    Contrato reactivar(Long id);

    Contrato cancelar(Long id);

    List<Cliente> clientesParaContrato();

    List<PlanServicio> planesParaContrato();
}
