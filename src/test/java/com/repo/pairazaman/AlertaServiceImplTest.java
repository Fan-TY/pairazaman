package com.repo.pairazaman;

import com.repo.pairazaman.dto.AlertaDto;
import com.repo.pairazaman.historial.ContratoRepository;
import com.repo.pairazaman.historial.InstalacionRepository;
import com.repo.pairazaman.historial.Pago;
import com.repo.pairazaman.historial.PagoRepository;
import com.repo.pairazaman.model.EstadoIncidencia;
import com.repo.pairazaman.model.Incidencia;
import com.repo.pairazaman.model.Prioridad;
import com.repo.pairazaman.model.TipoAlerta;
import com.repo.pairazaman.model.TipoIncidencia;
import com.repo.pairazaman.repository.IncidenciaRepository;
import com.repo.pairazaman.service.impl.AlertaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertaServiceImplTest {

    private PagoRepository pagos;
    private ContratoRepository contratos;
    private IncidenciaRepository incidencias;
    private InstalacionRepository instalaciones;
    private AlertaServiceImpl service;

    @BeforeEach
    void setUp() {
        pagos = mock(PagoRepository.class);
        contratos = mock(ContratoRepository.class);
        incidencias = mock(IncidenciaRepository.class);
        instalaciones = mock(InstalacionRepository.class);
        service = new AlertaServiceImpl(pagos, contratos, incidencias, instalaciones);
    }

    private Pago pagoVencidoHace(long dias) {
        Pago pago = new Pago();
        pago.setMonto(new BigDecimal("50.00"));
        pago.setConcepto("MENSUALIDAD");
        pago.setEstado("VENCIDO");
        pago.setFechaVencimiento(LocalDate.now().minusDays(dias));
        return pago;
    }

    private Incidencia incidenciaAbiertaHace(long horas, Prioridad prioridad) {
        Incidencia incidencia = new Incidencia();
        incidencia.setId(1L);
        incidencia.setTitulo("Caída de nodo");
        incidencia.setUbicacion("Sector Norte");
        incidencia.setTipo(TipoIncidencia.INFRAESTRUCTURA);
        incidencia.setPrioridad(prioridad);
        incidencia.setEstado(EstadoIncidencia.PENDIENTE);
        incidencia.setFechaRegistro(LocalDateTime.now().minusHours(horas).minusMinutes(1));
        return incidencia;
    }

    @Test
    void pagoVencidoMenosDeTreintaDiasEsPrioridadAlta() {
        when(pagos.listarMorosos()).thenReturn(List.of(pagoVencidoHace(5)));

        List<AlertaDto> alertas = service.generar();

        assertEquals(1, alertas.size());
        assertEquals(TipoAlerta.PAGO_VENCIDO, alertas.get(0).tipo());
        assertEquals(Prioridad.ALTA, alertas.get(0).prioridad());
    }

    @Test
    void pagoVencidoTreintaDiasOMasEsPrioridadCritica() {
        when(pagos.listarMorosos()).thenReturn(List.of(pagoVencidoHace(31)));

        List<AlertaDto> alertas = service.generar();

        assertEquals(Prioridad.CRITICA, alertas.get(0).prioridad());
    }

    @Test
    void incidenciaQueSuperaDosHorasPasaACriticaYMencionaElPlazo() {
        when(incidencias.buscarInterrupciones(anyList(), anyList(), any()))
                .thenReturn(List.of(incidenciaAbiertaHace(3, Prioridad.ALTA)));

        List<AlertaDto> alertas = service.generar();

        assertEquals(1, alertas.size());
        assertEquals(TipoAlerta.INTERRUPCION_SERVICIO, alertas.get(0).tipo());
        assertEquals(Prioridad.CRITICA, alertas.get(0).prioridad());
        assertTrue(alertas.get(0).detalle().contains("2 horas"));
    }

    @Test
    void incidenciaDentroDelPlazoConservaSuPrioridad() {
        when(incidencias.buscarInterrupciones(anyList(), anyList(), any()))
                .thenReturn(List.of(incidenciaAbiertaHace(0, Prioridad.ALTA)));

        List<AlertaDto> alertas = service.generar();

        assertEquals(Prioridad.ALTA, alertas.get(0).prioridad());
    }

    @Test
    void generarActualizaPagosYContratosVencidos() {
        service.generar();

        verify(pagos).marcarVencidos(any(LocalDate.class));
        verify(contratos).marcarVencidos(any(LocalDate.class));
    }

    @Test
    void contarNoModificaDatos() {
        when(pagos.listarMorosos()).thenReturn(List.of(pagoVencidoHace(2)));

        assertEquals(1, service.contar());

        verify(pagos, never()).marcarVencidos(any(LocalDate.class));
        verify(contratos, never()).marcarVencidos(any(LocalDate.class));
    }
}