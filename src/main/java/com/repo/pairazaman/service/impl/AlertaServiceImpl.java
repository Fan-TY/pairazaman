package com.repo.pairazaman.service.impl;

import com.repo.pairazaman.cliente.Cliente;
import com.repo.pairazaman.dto.AlertaDto;
import com.repo.pairazaman.historial.Contrato;
import com.repo.pairazaman.historial.ContratoRepository;
import com.repo.pairazaman.historial.Instalacion;
import com.repo.pairazaman.historial.InstalacionRepository;
import com.repo.pairazaman.historial.Pago;
import com.repo.pairazaman.historial.PagoRepository;
import com.repo.pairazaman.model.EstadoIncidencia;
import com.repo.pairazaman.model.Incidencia;
import com.repo.pairazaman.model.Prioridad;
import com.repo.pairazaman.model.TipoAlerta;
import com.repo.pairazaman.model.TipoIncidencia;
import com.repo.pairazaman.repository.IncidenciaRepository;
import com.repo.pairazaman.service.AlertaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class AlertaServiceImpl implements AlertaService {

    private static final int DIAS_CONTRATO = 30;
    private static final int DIAS_INSTALACION = 3;
    private static final long SLA_HORAS = 2;

    private final PagoRepository pagoRepository;
    private final ContratoRepository contratoRepository;
    private final IncidenciaRepository incidenciaRepository;
    private final InstalacionRepository instalacionRepository;

    public AlertaServiceImpl(PagoRepository pagoRepository,
                             ContratoRepository contratoRepository,
                             IncidenciaRepository incidenciaRepository,
                             InstalacionRepository instalacionRepository) {
        this.pagoRepository = pagoRepository;
        this.contratoRepository = contratoRepository;
        this.incidenciaRepository = incidenciaRepository;
        this.instalacionRepository = instalacionRepository;
    }

    @Override
    public int actualizarPagosVencidos() {
        return pagoRepository.marcarVencidos(LocalDate.now());
    }

    @Override
    public void actualizarVencimientos() {
        LocalDate hoy = LocalDate.now();
        pagoRepository.marcarVencidos(hoy);
        contratoRepository.marcarVencidos(hoy);
    }

    @Override
    public List<AlertaDto> generar() {
        actualizarVencimientos();
        return construir();
    }

    @Override
    @Transactional(readOnly = true)
    public int contar() {
        return construir().size();
    }

    private List<AlertaDto> construir() {
        LocalDate hoy = LocalDate.now();
        LocalDateTime ahora = LocalDateTime.now();

        List<AlertaDto> alertas = new ArrayList<>();
        alertas.addAll(alertasPagos(hoy));
        alertas.addAll(alertasInterrupciones(ahora));
        alertas.addAll(alertasContratos(hoy));
        alertas.addAll(alertasInstalaciones(hoy));

        alertas.sort((a, b) -> {
            int porPrioridad = Integer.compare(b.prioridad().ordinal(), a.prioridad().ordinal());
            if (porPrioridad != 0) {
                return porPrioridad;
            }
            if (a.fecha() == null) {
                return b.fecha() == null ? 0 : 1;
            }
            if (b.fecha() == null) {
                return -1;
            }
            return a.fecha().compareTo(b.fecha());
        });
        return alertas;
    }

    private List<AlertaDto> alertasPagos(LocalDate hoy) {
        List<AlertaDto> lista = new ArrayList<>();
        for (Pago pago : pagoRepository.listarMorosos()) {
            long dias = pago.getFechaVencimiento() == null
                    ? 0
                    : Math.max(0, ChronoUnit.DAYS.between(pago.getFechaVencimiento(), hoy));
            BigDecimal monto = pago.getMonto() == null ? BigDecimal.ZERO : pago.getMonto();
            String concepto = pago.getConcepto() == null ? "mensualidad" : pago.getConcepto().toLowerCase();
            String detalle = "S/ " + monto.setScale(2, RoundingMode.HALF_UP).toPlainString()
                    + " · " + concepto
                    + " · vencido hace " + dias + " día(s)";
            Prioridad prioridad = dias >= 30 ? Prioridad.CRITICA : Prioridad.ALTA;
            lista.add(new AlertaDto(
                    TipoAlerta.PAGO_VENCIDO,
                    prioridad,
                    nombreCliente(pago.getCliente()),
                    detalle,
                    pago.getFechaVencimiento(),
                    "/pagos/morosos"
            ));
        }
        return lista;
    }

    private List<AlertaDto> alertasInterrupciones(LocalDateTime ahora) {
        List<AlertaDto> lista = new ArrayList<>();
        List<Incidencia> abiertas = incidenciaRepository.buscarInterrupciones(
                List.of(EstadoIncidencia.PENDIENTE, EstadoIncidencia.EN_PROCESO),
                List.of(Prioridad.ALTA, Prioridad.CRITICA),
                TipoIncidencia.INFRAESTRUCTURA
        );
        for (Incidencia incidencia : abiertas) {
            long horas = incidencia.getFechaRegistro() == null
                    ? 0
                    : Duration.between(incidencia.getFechaRegistro(), ahora).toHours();
            boolean excedeSla = horas >= SLA_HORAS;
            Prioridad prioridad = excedeSla ? Prioridad.CRITICA : incidencia.getPrioridad();
            String detalle = incidencia.getUbicacion()
                    + " · sin resolver hace " + horas + " h"
                    + (excedeSla ? " · supera el plazo de " + SLA_HORAS + " horas" : "");
            LocalDate fecha = incidencia.getFechaRegistro() == null
                    ? null
                    : incidencia.getFechaRegistro().toLocalDate();
            lista.add(new AlertaDto(
                    TipoAlerta.INTERRUPCION_SERVICIO,
                    prioridad,
                    incidencia.getTitulo(),
                    detalle,
                    fecha,
                    "/incidencias/detalle/" + incidencia.getId()
            ));
        }
        return lista;
    }

    private List<AlertaDto> alertasContratos(LocalDate hoy) {
        List<AlertaDto> lista = new ArrayList<>();
        List<Contrato> contratos = contratoRepository.buscarPorVencimiento(
                hoy.minusDays(DIAS_CONTRATO),
                hoy.plusDays(DIAS_CONTRATO)
        );
        for (Contrato contrato : contratos) {
            long dias = ChronoUnit.DAYS.between(hoy, contrato.getFechaFin());
            String detalle;
            if (dias < 0) {
                detalle = "Venció hace " + (-dias) + " día(s)";
            } else if (dias == 0) {
                detalle = "Vence hoy";
            } else {
                detalle = "Vence en " + dias + " día(s)";
            }
            Prioridad prioridad = dias <= 7 ? Prioridad.ALTA : Prioridad.MEDIA;
            lista.add(new AlertaDto(
                    TipoAlerta.CONTRATO_POR_VENCER,
                    prioridad,
                    "Contrato " + contrato.getCodigo() + " · " + nombreCliente(contrato.getCliente()),
                    detalle,
                    contrato.getFechaFin(),
                    "/contratos/" + contrato.getId()
            ));
        }
        return lista;
    }

    private List<AlertaDto> alertasInstalaciones(LocalDate hoy) {
        List<AlertaDto> lista = new ArrayList<>();
        List<Instalacion> ordenes = instalacionRepository.buscarProximas(hoy, hoy.plusDays(DIAS_INSTALACION));
        for (Instalacion orden : ordenes) {
            Cliente cliente = orden.getCliente();
            if (cliente == null && orden.getContrato() != null) {
                cliente = orden.getContrato().getCliente();
            }
            String tipo = orden.getTipo() == null ? "Orden" : orden.getTipo().getEtiqueta();
            String tecnico = orden.getTecnico() == null
                    ? "Sin técnico asignado"
                    : orden.getTecnico().getNombreCompleto();
            String hora = orden.getHora() == null ? "" : "A las " + orden.getHora() + " · ";
            String direccion = orden.getDireccion() == null ? "" : " · " + orden.getDireccion();
            boolean urgente = hoy.equals(orden.getFechaInstalacion()) || orden.getTecnico() == null;
            lista.add(new AlertaDto(
                    TipoAlerta.INSTALACION_PROXIMA,
                    urgente ? Prioridad.ALTA : Prioridad.MEDIA,
                    tipo + " #" + orden.getId() + " · " + nombreCliente(cliente),
                    hora + tecnico + direccion,
                    orden.getFechaInstalacion(),
                    "/instalaciones/editar/" + orden.getId()
            ));
        }
        return lista;
    }

    private String nombreCliente(Cliente cliente) {
        return cliente == null || cliente.getNombresRazonSocial() == null
                ? "Cliente sin registrar"
                : cliente.getNombresRazonSocial();
    }
}