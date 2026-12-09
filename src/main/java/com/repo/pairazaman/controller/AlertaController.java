package com.repo.pairazaman.controller;

import com.repo.pairazaman.dto.AlertaDto;
import com.repo.pairazaman.model.TipoAlerta;
import com.repo.pairazaman.service.AlertaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/alertas")
public class AlertaController {

    private final AlertaService alertaService;

    public AlertaController(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) TipoAlerta tipo, Model model) {
        List<AlertaDto> todas = alertaService.generar();

        Map<TipoAlerta, Long> conteos = new EnumMap<>(TipoAlerta.class);
        for (TipoAlerta t : TipoAlerta.values()) {
            conteos.put(t, todas.stream().filter(a -> a.tipo() == t).count());
        }

        List<AlertaDto> filtradas = tipo == null
                ? todas
                : todas.stream().filter(a -> a.tipo() == tipo).toList();

        model.addAttribute("alertas", filtradas);
        model.addAttribute("total", todas.size());
        model.addAttribute("conteos", conteos);
        model.addAttribute("tipos", TipoAlerta.values());
        model.addAttribute("tipoSeleccionado", tipo);
        return "alertas/listar";
    }
}