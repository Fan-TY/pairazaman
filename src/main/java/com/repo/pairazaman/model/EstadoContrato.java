package com.repo.pairazaman.model;

public enum EstadoContrato {
    ACTIVO("Activo", "success"),
    SUSPENDIDO("Suspendido", "warning"),
    VENCIDO("Vencido", "danger"),
    CANCELADO("Cancelado", "secondary");

    private final String etiqueta;
    private final String colorBadge;

    EstadoContrato(String etiqueta, String colorBadge) {
        this.etiqueta = etiqueta;
        this.colorBadge = colorBadge;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getColorBadge() {
        return colorBadge;
    }
    public static EstadoContrato desde(String valor) {
        if (valor != null) {
            String limpio = valor.trim();
            for (EstadoContrato estado : values()) {
                if (estado.name().equalsIgnoreCase(limpio) || estado.etiqueta.equalsIgnoreCase(limpio)) {
                    return estado;
                }
            }
        }
        return ACTIVO;
    }
}
