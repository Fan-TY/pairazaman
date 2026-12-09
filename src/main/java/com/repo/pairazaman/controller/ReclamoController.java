package com.repo.pairazaman.controller;

import com.repo.pairazaman.cliente.ClienteService;
import com.repo.pairazaman.cliente.EstadoCliente;
import com.repo.pairazaman.cliente.exception.RecursoNoEncontradoException;
import com.repo.pairazaman.dto.ReclamoFormDto;
import com.repo.pairazaman.service.ReclamoService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/reclamos")
public class ReclamoController {

    private final ReclamoService reclamoService;
    private final ClienteService clienteService;

    public ReclamoController(ReclamoService reclamoService, ClienteService clienteService) {
        this.reclamoService = reclamoService;
        this.clienteService = clienteService;
    }

    @ModelAttribute("tipos")
    public Map<String, String> tipos() {
        return ReclamoService.TIPOS;
    }

    @ModelAttribute("prioridades")
    public Map<String, String> prioridades() {
        return ReclamoService.PRIORIDADES;
    }

    @ModelAttribute("estados")
    public Map<String, String> estados() {
        return ReclamoService.ESTADOS;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String estado,
                         @RequestParam(required = false) String prioridad,
                         Model model) {
        model.addAttribute("reclamos", reclamoService.listar(estado, prioridad));
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("prioridadSeleccionada", prioridad);
        model.addAttribute("totalPendientes", reclamoService.contarPendientes());
        return "reclamos/listar";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) Long clienteId, Model model) {
        ReclamoFormDto form = new ReclamoFormDto();
        form.setClienteId(clienteId);
        return formulario(form, model);
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("reclamo") ReclamoFormDto reclamo,
                          BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return formulario(reclamo, model);
        }
        try {
            reclamoService.registrar(reclamo);
            redirect.addFlashAttribute("mensajeExito", "Reclamo registrado correctamente.");
            return "redirect:/reclamos";
        } catch (RecursoNoEncontradoException e) {
            result.rejectValue("clienteId", "noExiste", e.getMessage());
            return formulario(reclamo, model);
        }
    }

    @PostMapping("/{id}/actualizar")
    public String actualizar(@PathVariable Long id,
                             @RequestParam String estado,
                             @RequestParam String prioridad,
                             RedirectAttributes redirect) {
        try {
            reclamoService.actualizar(id, estado, prioridad);
            redirect.addFlashAttribute("mensajeExito", "Reclamo actualizado correctamente.");
        } catch (RecursoNoEncontradoException | IllegalArgumentException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/reclamos";
    }

    private String formulario(ReclamoFormDto reclamo, Model model) {
        model.addAttribute("reclamo", reclamo);
        model.addAttribute("clientes", clienteService.listar(null, EstadoCliente.ACTIVO));
        return "reclamos/form";
    }
}