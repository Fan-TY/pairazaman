package com.repo.pairazaman.controller;

import com.repo.pairazaman.service.AlertaService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Set;

@ControllerAdvice
public class AlertaContadorAdvice {

    private static final Set<String> ROLES_CON_ALERTAS =
            Set.of("ROLE_GERENTE", "ROLE_SECRETARIA", "ROLE_COBRANZA");

    private final ObjectProvider<AlertaService> alertaService;

    public AlertaContadorAdvice(ObjectProvider<AlertaService> alertaService) {
        this.alertaService = alertaService;
    }

    @ModelAttribute("totalAlertas")
    public Integer totalAlertas(Authentication authentication, HttpServletRequest request) {
        if (authentication == null || !authentication.isAuthenticated()
                || request.getRequestURI().startsWith("/api/")) {
            return 0;
        }
        boolean permitido = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ROLES_CON_ALERTAS::contains);
        if (!permitido) {
            return 0;
        }
        AlertaService servicio = alertaService.getIfAvailable();
        if (servicio == null) {
            return 0;
        }
        try {
            return servicio.contar();
        } catch (RuntimeException e) {
            return 0;
        }
    }
}