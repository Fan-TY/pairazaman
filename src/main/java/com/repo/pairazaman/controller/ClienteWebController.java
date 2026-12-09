package com.repo.pairazaman.controller;

import com.repo.pairazaman.cliente.ClienteService;
import com.repo.pairazaman.cliente.EstadoCliente;
import com.repo.pairazaman.cliente.TipoCliente;
import com.repo.pairazaman.cliente.dto.CambioEstadoDTO;
import com.repo.pairazaman.cliente.dto.ClienteResponseDTO;
import com.repo.pairazaman.cliente.exception.RecursoDuplicadoException;
import com.repo.pairazaman.cliente.exception.RecursoNoEncontradoException;
import com.repo.pairazaman.dto.ClienteFormDto;
import jakarta.validation.Valid;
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
@RequestMapping("/clientes")
public class ClienteWebController {

    private final ClienteService clienteService;

    public ClienteWebController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String nombre,
                         @RequestParam(required = false) EstadoCliente estado,
                         Model model) {
        model.addAttribute("clientes", clienteService.listar(nombre, estado));
        model.addAttribute("nombre", nombre);
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("estados", EstadoCliente.values());
        return "clientes/listar";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        return formulario(new ClienteFormDto(), model);
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            ClienteResponseDTO cliente = clienteService.obtener(id);
            return formulario(ClienteFormDto.desde(cliente), model);
        } catch (RecursoNoEncontradoException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
            return "redirect:/clientes";
        }
    }

    @GetMapping("/{id}")
    public String ficha(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("cliente", clienteService.obtener(id));
            model.addAttribute("historial", clienteService.historial(id));
            return "clientes/ficha";
        } catch (RecursoNoEncontradoException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
            return "redirect:/clientes";
        }
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("cliente") ClienteFormDto cliente,
                          BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return formulario(cliente, model);
        }
        try {
            boolean esNuevo = cliente.getId() == null;
            if (esNuevo) {
                clienteService.registrar(cliente.aRegistro());
            } else {
                clienteService.actualizar(cliente.getId(), cliente.aRegistro());
            }
            redirect.addFlashAttribute("mensajeExito",
                    esNuevo ? "Cliente registrado correctamente." : "Cliente actualizado correctamente.");
            return "redirect:/clientes";
        } catch (RecursoDuplicadoException e) {
            result.rejectValue("dniRuc", "duplicado", e.getMessage());
            return formulario(cliente, model);
        } catch (RecursoNoEncontradoException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
            return "redirect:/clientes";
        }
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam EstadoCliente estado,
                                RedirectAttributes redirect) {
        try {
            ClienteResponseDTO cliente = clienteService.cambiarEstado(id, new CambioEstadoDTO(estado));
            String accion = estado == EstadoCliente.ACTIVO ? "activado" : "desactivado";
            redirect.addFlashAttribute("mensajeExito",
                    "Cliente " + cliente.nombresRazonSocial() + " " + accion + ".");
        } catch (RecursoNoEncontradoException e) {
            redirect.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/clientes";
    }

    private String formulario(ClienteFormDto cliente, Model model) {
        model.addAttribute("cliente", cliente);
        model.addAttribute("tipos", TipoCliente.values());
        model.addAttribute("estados", EstadoCliente.values());
        model.addAttribute("editando", cliente.getId() != null);
        return "clientes/form";
    }
}