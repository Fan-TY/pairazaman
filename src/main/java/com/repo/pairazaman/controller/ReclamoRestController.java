package com.repo.pairazaman.controller;

import com.repo.pairazaman.cliente.Cliente;
import com.repo.pairazaman.cliente.ClienteRepository;
import com.repo.pairazaman.cliente.dto.ReclamoDTO;
import com.repo.pairazaman.historial.Reclamo;
import com.repo.pairazaman.historial.ReclamoRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/reclamos")
@CrossOrigin(origins = "http://localhost:5173")
public class ReclamoRestController {

    private final ReclamoRepository reclamoRepository;
    private final ClienteRepository clienteRepository;

    private static final Set<String> TIPOS = Set.of(
            "FALLA",
            "AVERIA",
            "RECLAMO"
    );

    private static final Set<String> PRIORIDADES = Set.of(
            "BAJA",
            "MEDIA",
            "ALTA"
    );

    private static final Set<String> ESTADOS = Set.of(
            "PENDIENTE",
            "EN_PROCESO",
            "RESUELTO",
            "CERRADO"
    );

    public ReclamoRestController(
            ReclamoRepository reclamoRepository,
            ClienteRepository clienteRepository) {

        this.reclamoRepository = reclamoRepository;
        this.clienteRepository = clienteRepository;
    }

    @GetMapping
    public ResponseEntity<List<ReclamoDTO>> listar() {

        List<ReclamoDTO> reclamos = reclamoRepository.findAll()
                .stream()
                .map(ReclamoDTO::from)
                .toList();

        return ResponseEntity.ok(reclamos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Long id) {

        return reclamoRepository.findById(id)
                .map(reclamo -> ResponseEntity.ok(ReclamoDTO.from(reclamo)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> crear(
            @RequestBody CrearReclamoRequest request) {

        if (request.clienteId() == null) {
            return error("Debes seleccionar un cliente");
        }

        if (request.descripcion() == null
                || request.descripcion().isBlank()) {
            return error("La descripción es obligatoria");
        }

        if (request.descripcion().trim().length() > 500) {
            return error("La descripción no puede superar los 500 caracteres");
        }

        String tipo = normalizar(request.tipo());
        String prioridad = normalizar(request.prioridad());

        if (!TIPOS.contains(tipo)) {
            return error("El tipo de reclamo no es válido");
        }

        if (!PRIORIDADES.contains(prioridad)) {
            return error("La prioridad no es válida");
        }

        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElse(null);

        if (cliente == null) {
            return error("El cliente indicado no existe");
        }

        Reclamo reclamo = new Reclamo();

        reclamo.setCliente(cliente);
        reclamo.setDescripcion(request.descripcion().trim());
        reclamo.setTipo(tipo);
        reclamo.setPrioridad(prioridad);
        reclamo.setEstado("PENDIENTE");

        Reclamo guardado = reclamoRepository.save(reclamo);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ReclamoDTO.from(guardado));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<?> cambiarEstado(
            @PathVariable Long id,
            @RequestBody CambiarEstadoRequest request) {

        Reclamo reclamo = reclamoRepository.findById(id)
                .orElse(null);

        if (reclamo == null) {
            return ResponseEntity.notFound().build();
        }

        String estado = normalizar(request.estado());

        if (!ESTADOS.contains(estado)) {
            return error("El estado seleccionado no es válido");
        }

        reclamo.setEstado(estado);

        Reclamo actualizado = reclamoRepository.save(reclamo);

        return ResponseEntity.ok(ReclamoDTO.from(actualizado));
    }

    @PatchMapping("/{id}/prioridad")
    public ResponseEntity<?> cambiarPrioridad(
            @PathVariable Long id,
            @RequestBody CambiarPrioridadRequest request) {

        Reclamo reclamo = reclamoRepository.findById(id)
                .orElse(null);

        if (reclamo == null) {
            return ResponseEntity.notFound().build();
        }

        String prioridad = normalizar(request.prioridad());

        if (!PRIORIDADES.contains(prioridad)) {
            return error("La prioridad seleccionada no es válida");
        }

        reclamo.setPrioridad(prioridad);

        Reclamo actualizado = reclamoRepository.save(reclamo);

        return ResponseEntity.ok(ReclamoDTO.from(actualizado));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {

        if (!reclamoRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        reclamoRepository.deleteById(id);

        return ResponseEntity.noContent().build();
    }

    private String normalizar(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase();
    }

    private ResponseEntity<Map<String, String>> error(String mensaje) {
        return ResponseEntity.badRequest()
                .body(Map.of("mensaje", mensaje));
    }

    public record CrearReclamoRequest(
            Long clienteId,
            String descripcion,
            String tipo,
            String prioridad
    ) {}

    public record CambiarEstadoRequest(
            String estado
    ) {}

    public record CambiarPrioridadRequest(
            String prioridad
    ) {}
}