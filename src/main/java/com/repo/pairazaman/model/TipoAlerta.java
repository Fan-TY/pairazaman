package com.repo.pairazaman.model;

public enum TipoAlerta {
    PAGO_VENCIDO("Pagos vencidos", "bi-cash-coin", "danger"),
    INTERRUPCION_SERVICIO("Interrupciones de servicio", "bi-wifi-off", "danger"),
    CONTRATO_POR_VENCER("Contratos por vencer", "bi-file-earmark-text", "warning"),
    INSTALACION_PROXIMA("Instalaciones próximas", "bi-tools", "primary");

    private final String etiqueta;
    private final String icono;
    private final String colorBadge;

    TipoAlerta(String etiqueta, String icono, String colorBadge) {
        this.etiqueta = etiqueta;
        this.icono = icono;
        this.colorBadge = colorBadge;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getIcono() {
        return icono;
    }

    public String getColorBadge() {
        return colorBadge;
    }
}