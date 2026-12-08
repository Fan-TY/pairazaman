package com.repo.pairazaman.service.impl;

import com.repo.pairazaman.cliente.Cliente;
import com.repo.pairazaman.cliente.ClienteRepository;
import com.repo.pairazaman.cliente.EstadoCliente;
import com.repo.pairazaman.dto.ContratoFormDto;
import com.repo.pairazaman.historial.Contrato;
import com.repo.pairazaman.historial.ContratoRepository;
import com.repo.pairazaman.model.EstadoContrato;
import com.repo.pairazaman.model.PlanServicio;
import com.repo.pairazaman.repository.PlanServicioRepository;
import com.repo.pairazaman.service.ContratoService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ContratoServiceImpl implements ContratoService {

    private static final int MAX_VIGENCIA_MESES = 60;

    private final ContratoRepository contratoRepository;
    private final ClienteRepository clienteRepository;
    private final PlanServicioRepository planRepository;

    public ContratoServiceImpl(ContratoRepository contratoRepository,
                               ClienteRepository clienteRepository,
                               PlanServicioRepository planRepository) {
        this.contratoRepository = contratoRepository;
        this.clienteRepository = clienteRepository;
        this.planRepository = planRepository;
    }

    @Override
    public List<Contrato> listar(EstadoContrato estado, String busqueda) {
        contratoRepository.marcarVencidos(LocalDate.now());

        String texto = busqueda == null ? "" : busqueda.trim().toLowerCase();
        return contratoRepository.listarConDetalle().stream()
                .filter(c -> estado == null || c.getEstadoContrato() == estado)
                .filter(c -> texto.isEmpty() || coincide(c, texto))
                .toList();
    }

    @Override
    public Optional<Contrato> buscarPorId(Long id) {
        contratoRepository.marcarVencidos(LocalDate.now());
        return contratoRepository.buscarConDetalle(id);
    }

    @Override
    public Contrato crear(ContratoFormDto dto) {
        if (dto.getClienteId() == null) {
            throw new IllegalArgumentException("Selecciona el cliente.");
        }
        Cliente cliente = clienteRepository.findById(dto.getClienteId())
                .orElseThrow(() -> new IllegalArgumentException("El cliente seleccionado no existe."));
        if (cliente.getEstado() != EstadoCliente.ACTIVO) {
            throw new IllegalArgumentException("El cliente está inactivo; actívalo antes de registrar un contrato.");
        }

        if (dto.getPlanId() == null) {
            throw new IllegalArgumentException("Selecciona el plan.");
        }
        PlanServicio plan = planRepository.findById(dto.getPlanId())
                .orElseThrow(() -> new IllegalArgumentException("El plan seleccionado no existe."));
        if (!plan.isActivo()) {
            throw new IllegalArgumentException("El plan seleccionado está desactivado.");
        }

        BigDecimal precio = dto.getPrecioPactado() != null ? dto.getPrecioPactado() : plan.getPrecioMensual();
        if (precio.signum() <= 0) {
            throw new IllegalArgumentException("El precio pactado debe ser mayor a 0.");
        }

        LocalDate inicio = dto.getFechaInicio();
        if (inicio == null) {
            throw new IllegalArgumentException("Indica la fecha de inicio.");
        }

        Integer meses = dto.getVigenciaMeses();
        if (meses == null || meses < 1 || meses > MAX_VIGENCIA_MESES) {
            throw new IllegalArgumentException("La vigencia debe estar entre 1 y " + MAX_VIGENCIA_MESES + " meses.");
        }

        LocalDate fin = inicio.plusMonths(meses);
        if (fin.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Con esa fecha de inicio y vigencia el contrato ya estaría vencido.");
        }

        Contrato contrato = new Contrato();
        contrato.setCodigo(generarCodigo());
        contrato.setCliente(cliente);
        contrato.setPlan(plan);
        contrato.setPrecioPactado(precio.setScale(2, RoundingMode.HALF_UP));
        contrato.setFechaInicio(inicio);
        contrato.setVigenciaMeses(meses);
        contrato.setFechaFin(fin);
        contrato.setEstado(EstadoContrato.ACTIVO.name());
        return contratoRepository.save(contrato);
    }

    @Override
    public Contrato renovar(Long id, Integer meses) {
        if (meses == null || meses < 1 || meses > MAX_VIGENCIA_MESES) {
            throw new IllegalArgumentException("La renovación debe ser de 1 a " + MAX_VIGENCIA_MESES + " meses.");
        }
        Contrato contrato = obtener(id);
        EstadoContrato estado = contrato.getEstadoContrato();
        if (estado == EstadoContrato.CANCELADO) {
            throw new IllegalArgumentException("Un contrato cancelado no se puede renovar; registra uno nuevo.");
        }
        if (estado == EstadoContrato.SUSPENDIDO) {
            throw new IllegalArgumentException("Reactiva el contrato antes de renovarlo.");
        }

        // Si todavía está vigente se suma a su fecha de fin; si ya venció, se cuenta desde hoy.
        LocalDate hoy = LocalDate.now();
        LocalDate base = contrato.getFechaFin() != null && !contrato.getFechaFin().isBefore(hoy)
                ? contrato.getFechaFin() : hoy;
        contrato.setFechaFin(base.plusMonths(meses));
        contrato.setEstado(EstadoContrato.ACTIVO.name());
        return contratoRepository.save(contrato);
    }

    @Override
    public Contrato suspender(Long id) {
        Contrato contrato = obtener(id);
        if (contrato.getEstadoContrato() != EstadoContrato.ACTIVO) {
            throw new IllegalArgumentException("Solo se puede suspender un contrato activo.");
        }
        contrato.setEstado(EstadoContrato.SUSPENDIDO.name());
        return contratoRepository.save(contrato);
    }

    @Override
    public Contrato reactivar(Long id) {
        Contrato contrato = obtener(id);
        if (contrato.getEstadoContrato() != EstadoContrato.SUSPENDIDO) {
            throw new IllegalArgumentException("Solo se puede reactivar un contrato suspendido.");
        }
        // Si venció mientras estaba suspendido, no vuelve a ACTIVO: queda VENCIDO para poder renovarlo.
        boolean yaVencio = contrato.getFechaFin() != null && contrato.getFechaFin().isBefore(LocalDate.now());
        contrato.setEstado((yaVencio ? EstadoContrato.VENCIDO : EstadoContrato.ACTIVO).name());
        return contratoRepository.save(contrato);
    }

    @Override
    public Contrato cancelar(Long id) {
        Contrato contrato = obtener(id);
        if (contrato.getEstadoContrato() == EstadoContrato.CANCELADO) {
            throw new IllegalArgumentException("El contrato ya está cancelado.");
        }
        contrato.setEstado(EstadoContrato.CANCELADO.name());
        return contratoRepository.save(contrato);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cliente> clientesParaContrato() {
        return clienteRepository.findByEstado(EstadoCliente.ACTIVO, Sort.by("nombresRazonSocial").ascending());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanServicio> planesParaContrato() {
        return planRepository.findByActivoTrueOrderByPrecioMensualAsc();
    }

    // ------------------------------------------------------------------ auxiliares

    private Contrato obtener(Long id) {
        return contratoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("El contrato no existe."));
    }

    /** CT-0001, CT-0002... saltando cualquier código que ya exista. */
    private String generarCodigo() {
        long numero = contratoRepository.count() + 1;
        String codigo = String.format("CT-%04d", numero);
        while (contratoRepository.existsByCodigo(codigo)) {
            numero++;
            codigo = String.format("CT-%04d", numero);
        }
        return codigo;
    }

    private boolean coincide(Contrato c, String texto) {
        return contiene(c.getCodigo(), texto)
                || (c.getCliente() != null && (contiene(c.getCliente().getNombresRazonSocial(), texto)
                || contiene(c.getCliente().getDniRuc(), texto)));
    }

    private boolean contiene(String valor, String texto) {
        return valor != null && valor.toLowerCase().contains(texto);
    }
}