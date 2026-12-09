package com.repo.pairazaman.config;

import com.repo.pairazaman.service.AlertaService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PagoVencimientoScheduler {

    private final AlertaService alertaService;

    public PagoVencimientoScheduler(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alIniciar() {
        alertaService.actualizarVencimientos();
    }

    @Scheduled(cron = "0 5 0 * * *", zone = "America/Lima")
    public void actualizarDiariamente() {
        alertaService.actualizarVencimientos();
    }
}