package com.repo.pairazaman.controller;

import com.repo.pairazaman.dto.ContratoFormDto;
import com.repo.pairazaman.historial.Contrato;
import com.repo.pairazaman.model.EstadoContrato;
import com.repo.pairazaman.service.ContratoService;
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

import java.time.format.DateTimeFormatter;

/**
 * Contratos de servicio (RF-02 / ECU-02).
 * Uso: Secretaria (y Gerente). El acceso por rol se define en SecurityConfig (/contratos/**).
 */
@Controller
@RequestMapping("/contratos")
public class ContratoController {

    private final ContratoService contratoService;

    public ContratoController(ContratoService contratoService) {
        this.contratoService = contratoService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) EstadoContrato estado,
                         @RequestParam(required = false) String q,
                         Model model) {
        model.addAttribute("contratos", contratoService.listar(estado, q));
        model.addAttribute("estados", EstadoContrato.values());
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("busqueda", q);
        return "contratos/listar";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) Long clienteId, Model model) {
        ContratoFormDto dto = new ContratoFormDto();
        dto.setClienteId(clienteId);
        return formulario(dto, model);
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("contratoDto") ContratoFormDto dto, BindingResult result,
                          Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("mensajeError", "Revisa los datos ingresados (precio, fecha y vigencia).");
            return formulario(dto, model);
        }
        try {
            Contrato contrato = contratoService.crear(dto);
            redirect.addFlashAttribute("mensajeExito", "Contrato " + contrato.getCodigo() + " registrado correctamente.");
            return "redirect:/contratos/" + contrato.getId();
        } catch (IllegalArgumentException e) {
            model.addAttribute("mensajeError", e.getMessage());
            return formulario(dto, model);
        }
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        return contratoService.buscarPorId(id)
                .map(contrato -> {
                    model.addAttribute("contrato", contrato);
                    return "contratos/detalle";
                })
                .orElseGet(() -> {
                    redirect.addFlashAttribute("mensajeError", "El contrato no existe.");
                    return "redirect:/contratos";
                });
    }

    @PostMapping("/{id}/renovar")
    public String renovar(@PathVariable Long id, @RequestParam Integer meses, RedirectAttributes redirect) {
        try {
            Contrato contrato = contratoService.renovar(id, meses);
            redirect.addFlashAttribute("mensajeExito",
                    "Contrato " + contrato.getCodigo() + " renovado hasta el "
                            + contrato.getFechaFin().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ".");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/contratos/" + id;
    }

    @PostMapping("/{id}/suspender")
    public String suspender(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            Contrato contrato = contratoService.suspender(id);
            redirect.addFlashAttribute("mensajeExito", "Contrato " + contrato.getCodigo() + " suspendido.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/contratos/" + id;
    }

    @PostMapping("/{id}/reactivar")
    public String reactivar(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            Contrato contrato = contratoService.reactivar(id);
            if (contrato.getEstadoContrato() == EstadoContrato.VENCIDO) {
                redirect.addFlashAttribute("mensajeError",
                        "El contrato venció mientras estaba suspendido. Quedó como Vencido: renuévalo para activarlo.");
            } else {
                redirect.addFlashAttribute("mensajeExito", "Contrato " + contrato.getCodigo() + " reactivado.");
            }
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/contratos/" + id;
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            Contrato contrato = contratoService.cancelar(id);
            redirect.addFlashAttribute("mensajeExito", "Contrato " + contrato.getCodigo() + " cancelado.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/contratos/" + id;
    }

    private String formulario(ContratoFormDto dto, Model model) {
        model.addAttribute("contratoDto", dto);
        model.addAttribute("clientes", contratoService.clientesParaContrato());
        model.addAttribute("planes", contratoService.planesParaContrato());
        return "contratos/form";
    }
}