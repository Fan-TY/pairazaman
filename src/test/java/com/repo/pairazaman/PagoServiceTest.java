package com.repo.pairazaman;

import com.repo.pairazaman.cliente.Cliente;
import com.repo.pairazaman.cliente.ClienteRepository;
import com.repo.pairazaman.cliente.TipoCliente;
import com.repo.pairazaman.historial.Pago;
import com.repo.pairazaman.historial.PagoRepository;
import com.repo.pairazaman.historial.PagoService;
import com.repo.pairazaman.model.Rol;
import com.repo.pairazaman.model.Usuario;
import com.repo.pairazaman.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Pruebas unitarias: sin base de datos, con repositorios simulados. */
class PagoServiceTest {

    private PagoRepository pagos;
    private PagoService service;
    private Cliente cliente;

    @BeforeEach
    void setUp() {
        pagos = mock(PagoRepository.class);
        ClienteRepository clientes = mock(ClienteRepository.class);
        UsuarioRepository usuarios = mock(UsuarioRepository.class);

        cliente = new Cliente();
        cliente.setId(1L);
        cliente.setDniRuc("70000001");
        cliente.setNombresRazonSocial("Cliente de prueba");
        cliente.setTipo(TipoCliente.HOGAR);

        service = new PagoService(pagos, clientes, usuarios);

        when(clientes.findById(1L)).thenReturn(Optional.of(cliente));
        when(usuarios.findByUsername("cobranza")).thenReturn(Optional.of(
                new Usuario("cobranza", "clave", "Encargado de Cobranza",
                        "cobranza@pairazaman.com", Rol.ROLE_COBRANZA)));
        when(pagos.save(any(Pago.class))).thenAnswer(i -> i.getArgument(0));
        when(pagos.count()).thenReturn(0L);
    }

    private Pago registrar(Long cuotaId, String monto) {
        return service.registrarPago(1L, cuotaId, "mensualidad", "efectivo",
                new BigDecimal(monto), null, null, "PAGADO", null, "cobranza");
    }

    private Pago cuotaPendiente(String monto) {
        Pago cuota = new Pago();
        cuota.setCliente(cliente);
        cuota.setMonto(new BigDecimal(monto));
        cuota.setEstado("PENDIENTE");
        when(pagos.findById(5L)).thenReturn(Optional.of(cuota));
        return cuota;
    }

    @Test
    void rechazaMontoCero() {
        assertThrows(IllegalArgumentException.class, () -> registrar(null, "0"));
        verify(pagos, never()).save(any());
    }

    @Test
    void registraPagoConComprobante() {
        Pago pago = registrar(null, "50.00");
        assertEquals("PAGADO", pago.getEstado());
        assertEquals("EFECTIVO", pago.getMedioPago());
        assertNotNull(pago.getNumeroComprobante());
    }

    @Test
    void abonoParcialReduceLaCuota() {
        Pago cuota = cuotaPendiente("80.00");
        Pago abono = registrar(5L, "30.00");
        assertEquals(0, new BigDecimal("50.00").compareTo(cuota.getMonto()));
        assertEquals("PENDIENTE", cuota.getEstado());
        assertEquals(0, new BigDecimal("30.00").compareTo(abono.getMonto()));
    }

    @Test
    void pagoTotalCancelaLaCuota() {
        Pago cuota = cuotaPendiente("80.00");
        Pago resultado = registrar(5L, "80.00");
        assertSame(cuota, resultado);
        assertEquals("PAGADO", cuota.getEstado());
    }
}
