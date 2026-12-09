package com.repo.pairazaman.service;

import com.repo.pairazaman.cliente.Cliente;
import com.repo.pairazaman.cliente.ClienteRepository;
import com.repo.pairazaman.cliente.dto.ReclamoDTO;
import com.repo.pairazaman.cliente.exception.RecursoNoEncontradoException;
import com.repo.pairazaman.dto.ReclamoFormDto;
import com.repo.pairazaman.historial.Reclamo;
import com.repo.pairazaman.historial.ReclamoRepository;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReclamoService {

    public static final Map<String, String> TIPOS =
            mapa("FALLA", "Falla", "AVERIA", "Avería", "RECLAMO", "Reclamo");

    public static final Map<String, String> PRIORIDADES =
            mapa("BAJA", "Baja", "MEDIA", "Media", "ALTA", "Alta");

    public static final Map<String, String> ESTADOS =
            mapa("PENDIENTE", "Pendiente", "EN_PROCESO", "En proceso", "RESUELTO", "Resuelto", "CERRADO", "Cerrado");

    private final ReclamoRepository reclamoRepository;
    private final ClienteRepository clienteRepository;

    public ReclamoService(ReclamoRepository reclamoRepository, ClienteRepository clienteRepository) {
        this.reclamoRepository = reclamoRepository;
        this.clienteRepository = clienteRepository;
    }

    @Transactional(readOnly = true)
    public List<ReclamoDTO> listar(String estado, String prioridad) {
        return reclamoRepository.filtrar(vacioANulo(estado), vacioANulo(prioridad))
                .stream()
                .map(ReclamoDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long contarPendientes() {
        return reclamoRepository.countByEstado("PENDIENTE");
    }

    public ReclamoDTO registrar(ReclamoFormDto form) {
        Cliente cliente = clienteRepository.findById(form.getClienteId())
                .orElseThrow(() -> new RecursoNoEncontradoException("El cliente indicado no existe."));
        Reclamo reclamo = new Reclamo();
        reclamo.setCliente(cliente);
        reclamo.setDescripcion(form.getDescripcion().trim());
        reclamo.setTipo(form.getTipo());
        reclamo.setPrioridad(form.getPrioridad());
        reclamo.setEstado("PENDIENTE");
        return ReclamoDTO.from(reclamoRepository.save(reclamo));
    }

    public ReclamoDTO actualizar(Long id, String estado, String prioridad) {
        Reclamo reclamo = reclamoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el reclamo con id " + id));
        if (!ESTADOS.containsKey(estado)) {
            throw new IllegalArgumentException("El estado seleccionado no es válido.");
        }
        if (!PRIORIDADES.containsKey(prioridad)) {
            throw new IllegalArgumentException("La prioridad seleccionada no es válida.");
        }
        reclamo.setEstado(estado);
        reclamo.setPrioridad(prioridad);
        return ReclamoDTO.from(reclamoRepository.save(reclamo));
    }

    private String vacioANulo(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    private static Map<String, String> mapa(String... pares) {
        Map<String, String> resultado = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            resultado.put(pares[i], pares[i + 1]);
        }
        return Collections.unmodifiableMap(resultado);
    }
}