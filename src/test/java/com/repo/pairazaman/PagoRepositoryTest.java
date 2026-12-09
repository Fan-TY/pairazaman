package com.repo.pairazaman;

import com.repo.pairazaman.cliente.Cliente;
import com.repo.pairazaman.cliente.ClienteRepository;
import com.repo.pairazaman.cliente.TipoCliente;
import com.repo.pairazaman.historial.Pago;
import com.repo.pairazaman.historial.PagoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Prueba de integración: repositorio + JPA + H2 en modo MySQL. */
@SpringBootTest
@Transactional
class PagoRepositoryTest {

    @Autowired private PagoRepository pagos;
    @Autowired private ClienteRepository clientes;

    @Test
    void calculaDeudaSoloConPendientesYVencidos() {
        Cliente cliente = new Cliente();
        cliente.setDniRuc("70000001");
        cliente.setNombresRazonSocial("Cliente de prueba");
        cliente.setTipo(TipoCliente.HOGAR);
        cliente = clientes.save(cliente);

        guardar(cliente, "50.00", "PENDIENTE");
        guardar(cliente, "30.50", "VENCIDO");
        guardar(cliente, "99.00", "PAGADO");

        assertEquals(0, new BigDecimal("80.50")
                .compareTo(pagos.calcularDeudaCliente(cliente.getId())));
    }

    private void guardar(Cliente cliente, String monto, String estado) {
        Pago pago = new Pago();
        pago.setCliente(cliente);
        pago.setMonto(new BigDecimal(monto));
        pago.setEstado(estado);
        pagos.save(pago);
    }
}
