
package com.repo.pairazaman.historial;

import com.repo.pairazaman.cliente.Cliente;
import com.repo.pairazaman.cliente.ClienteRepository;
import com.repo.pairazaman.cliente.EstadoCliente;
import com.repo.pairazaman.model.Usuario;
import com.repo.pairazaman.repository.UsuarioRepository;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
public class PagoService {

    private final PagoRepository pagoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;

    public PagoService(
            PagoRepository pagoRepository,
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository) {

        this.pagoRepository = pagoRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<Pago> listarPagos(String estado, String filtro) {
        return pagoRepository.buscarConFiltros(estado, filtro);
    }

    @Transactional(readOnly = true)
    public List<Pago> listarMorosos() {
        return pagoRepository.listarMorosos();
    }

    @Transactional(readOnly = true)
    public List<Cliente> listarClientesActivos() {
        return clienteRepository.findByEstado(
                EstadoCliente.ACTIVO,
                Sort.by("nombresRazonSocial").ascending()
        );
    }

    @Transactional(readOnly = true)
    public List<Cliente> buscarClientes(String termino) {

        if (termino == null || termino.isBlank()) {
            return listarClientesActivos();
        }

        String limpio = termino.trim();

        Optional<Cliente> porDni =
                clienteRepository.findByDniRuc(limpio);

        if (porDni.isPresent()) {
            return List.of(porDni.get());
        }

        return clienteRepository.findByNombresRazonSocialContainingIgnoreCase(
                limpio,
                Sort.by("nombresRazonSocial").ascending()
        );
    }

    @Transactional(readOnly = true)
    public Cliente obtenerCliente(Long clienteId) {
        return clienteRepository.findById(clienteId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cliente no encontrado con ID: " + clienteId
                ));
    }

    @Transactional(readOnly = true)
    public BigDecimal obtenerDeudaCliente(Long clienteId) {

        BigDecimal deuda = pagoRepository.calcularDeudaCliente(clienteId);

        return deuda != null ? deuda : BigDecimal.ZERO;
    }

    @Transactional(readOnly = true)
    public List<Pago> obtenerCuotasPendientesCliente(Long clienteId) {

        return pagoRepository.findByClienteIdAndEstadoInOrderByFechaVencimientoAsc(
                clienteId,
                List.of("PENDIENTE", "VENCIDO")
        );
    }

    @Transactional(readOnly = true)
    public Pago obtenerPagoPorId(Long id) {

        return pagoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Comprobante o pago no encontrado."
                ));
    }

    /**
     * Busca al usuario autenticado que realiza la cobranza.
     */
    @Transactional(readOnly = true)
    private Usuario obtenerCobrador(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "No se pudo identificar al usuario que realiza la cobranza."
            );
        }

        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró al usuario que realiza la cobranza."
                ));

        if (!usuario.isActivo()) {
            throw new IllegalArgumentException(
                    "El usuario que realiza la cobranza está inactivo."
            );
        }

        return usuario;
    }

    /**
     * Registra un pago, abono o liquidación de cuota.
     */
    @Transactional
    public Pago registrarPago(
            Long clienteId,
            Long cuotaPendienteId,
            String concepto,
            String medioPago,
            BigDecimal monto,
            LocalDate fechaPago,
            LocalDate fechaVencimiento,
            String estado,
            String observacion,
            String usernameCobrador) {

        Cliente cliente = obtenerCliente(clienteId);

        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El monto debe ser mayor a cero."
            );
        }

        String estadoFinal = (estado == null || estado.isBlank())
                ? "PAGADO"
                : estado.trim().toUpperCase();

        if (!List.of("PAGADO", "PENDIENTE", "VENCIDO")
                .contains(estadoFinal)) {
            throw new IllegalArgumentException(
                    "El estado del pago no es válido."
            );
        }

        Usuario cobrador = null;

        if ("PAGADO".equals(estadoFinal)) {
            cobrador = obtenerCobrador(usernameCobrador);
        }

        // Procesamiento de una cuota existente
        if (cuotaPendienteId != null) {

            Pago cuota = obtenerPagoPorId(cuotaPendienteId);

            if (!cuota.getCliente().getId().equals(clienteId)) {
                throw new IllegalArgumentException(
                        "La cuota seleccionada no pertenece al cliente."
                );
            }

            if ("PAGADO".equals(estadoFinal)) {

                if (!List.of("PENDIENTE", "VENCIDO")
                        .contains(cuota.getEstado())) {
                    throw new IllegalArgumentException(
                            "La cuota seleccionada no está pendiente de pago."
                    );
                }

                if (cuota.getMonto() == null) {
                    throw new IllegalArgumentException(
                            "La cuota no tiene un monto válido."
                    );
                }

                if (monto.compareTo(cuota.getMonto()) > 0) {
                    throw new IllegalArgumentException(
                            "El monto ingresado supera el saldo pendiente."
                    );
                }

                BigDecimal saldoRestante =
                        cuota.getMonto().subtract(monto);

                // Abono parcial
                if (saldoRestante.compareTo(BigDecimal.ZERO) > 0) {

                    cuota.setMonto(saldoRestante);
                    pagoRepository.save(cuota);

                    Pago comprobante = new Pago();

                    comprobante.setCliente(cliente);
                    comprobante.setCobrador(cobrador);
                    comprobante.setConcepto(
                            cuota.getConcepto() != null
                                    ? cuota.getConcepto()
                                    : "MENSUALIDAD"
                    );
                    comprobante.setMonto(monto);
                    comprobante.setEstado("PAGADO");
                    comprobante.setMedioPago(
                            medioPago != null && !medioPago.isBlank()
                                    ? medioPago.toUpperCase()
                                    : "EFECTIVO"
                    );
                    comprobante.setFechaPago(
                            fechaPago != null
                                    ? fechaPago
                                    : LocalDate.now()
                    );
                    comprobante.setNumeroComprobante(
                            generarNumeroComprobante()
                    );
                    comprobante.setObservacion(observacion);

                    return pagoRepository.save(comprobante);
                }

                // Liquidación total de la cuota
                cuota.setEstado("PAGADO");
                cuota.setCobrador(cobrador);

                cuota.setMedioPago(
                        medioPago != null && !medioPago.isBlank()
                                ? medioPago.toUpperCase()
                                : "EFECTIVO"
                );

                cuota.setFechaPago(
                        fechaPago != null
                                ? fechaPago
                                : LocalDate.now()
                );

                if (cuota.getNumeroComprobante() == null
                        || cuota.getNumeroComprobante().isBlank()) {

                    cuota.setNumeroComprobante(
                            generarNumeroComprobante()
                    );
                }

                if (observacion != null && !observacion.isBlank()) {
                    cuota.setObservacion(observacion);
                }

                return pagoRepository.save(cuota);
            }
        }

        // Registro de un nuevo pago
        Pago pago = new Pago();

        pago.setCliente(cliente);
        pago.setConcepto(
                concepto != null && !concepto.isBlank()
                        ? concepto.toUpperCase()
                        : "MENSUALIDAD"
        );

        pago.setMonto(monto);
        pago.setEstado(estadoFinal);
        pago.setObservacion(observacion);

        if ("PAGADO".equals(estadoFinal)) {

            pago.setCobrador(cobrador);

            pago.setMedioPago(
                    medioPago != null && !medioPago.isBlank()
                            ? medioPago.toUpperCase()
                            : "EFECTIVO"
            );

            pago.setFechaPago(
                    fechaPago != null
                            ? fechaPago
                            : LocalDate.now()
            );

            pago.setNumeroComprobante(
                    generarNumeroComprobante()
            );

        } else {

            pago.setCobrador(null);
            pago.setMedioPago(null);
            pago.setFechaPago(null);

            pago.setFechaVencimiento(
                    fechaVencimiento != null
                            ? fechaVencimiento
                            : LocalDate.now().plusDays(15)
            );
        }

        return pagoRepository.save(pago);
    }

    /**
     * Cambia una cuota pendiente a pagada.
     */
    @Transactional
    public Pago marcarComoPagado(
            Long pagoId,
            String medioPago,
            String usernameCobrador) {

        Pago pago = obtenerPagoPorId(pagoId);

        if ("PAGADO".equalsIgnoreCase(pago.getEstado())) {
            throw new IllegalArgumentException(
                    "Este pago ya se encuentra registrado como pagado."
            );
        }

        Usuario cobrador = obtenerCobrador(usernameCobrador);

        pago.setCobrador(cobrador);
        pago.setEstado("PAGADO");

        pago.setMedioPago(
                medioPago != null && !medioPago.isBlank()
                        ? medioPago.toUpperCase()
                        : "EFECTIVO"
        );

        pago.setFechaPago(LocalDate.now());

        if (pago.getNumeroComprobante() == null
                || pago.getNumeroComprobante().isBlank()) {

            pago.setNumeroComprobante(
                    generarNumeroComprobante()
            );
        }

        return pagoRepository.save(pago);
    }

    /**
     * Genera el número del comprobante.
     */
    private String generarNumeroComprobante() {

        long correlativo = pagoRepository.count() + 1;

        String fechaCorta = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("yyMM"));

        return String.format(
                "B001-%s-%05d",
                fechaCorta,
                correlativo
        );
    }
}
