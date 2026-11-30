package com.proyecto.servicios.service;

import com.proyecto.servicios.config.security.AuthenticatedUser;
import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.Cuenta;
import com.proyecto.servicios.entity.sf.Movimiento;
import com.proyecto.servicios.entity.sf.Transaccion;
import com.proyecto.servicios.enums.EstadoTransaccion;
import com.proyecto.servicios.enums.EstatusCuenta;
import com.proyecto.servicios.enums.TipoMovimiento;
import com.proyecto.servicios.exception.AccountBlockedException;
import com.proyecto.servicios.exception.DuplicateRequestException;
import com.proyecto.servicios.exception.InsufficientFundsException;
import com.proyecto.servicios.exception.ResourceNotFoundException;
import com.proyecto.servicios.model.PagoServicioRequest;
import com.proyecto.servicios.repositorys.sf.CuentaRepository;
import com.proyecto.servicios.repositorys.sf.MovimientoRepository;
import com.proyecto.servicios.repositorys.sf.TransaccionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PagoTxServiceTest {

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private TransaccionRepository transaccionRepository;

    @Mock
    private MovimientoRepository movimientoRepository;

    @InjectMocks
    private PagoTxService pagoTxService;

    private PagoServicioRequest request;
    private AuthenticatedUser user;
    private Cuenta cuentaActiva;
    private Cliente cliente;

    @BeforeEach
    void setUp() {
        request = new PagoServicioRequest(
                "9080123456789012",
                5,
                101,
                "DOC-123456",
                "5512345678",
                new BigDecimal("150.00"),
                "1234"
        );

        cliente = Cliente.builder().id(1L).activo(true).build();
        user = new AuthenticatedUser(10L, 1L, "juan@empresa.com", "hash", "ROLE_CLIENTE", java.util.Collections.emptyList(), true);

        cuentaActiva = Cuenta.builder()
                .id(100L)
                .numeroCuenta("9080123456789012")
                .cliente(cliente)
                .saldo(new BigDecimal("500.00"))
                .estatus(EstatusCuenta.ACTIVA)
                .activa(true)
                .build();
    }

    @Test
    @DisplayName("Reservar fondos exitoso: descuenta saldo y crea transacción pendiente y movimiento débito")
    void testReservarFondosExitoso() {
        when(cuentaRepository.findByNumeroCuentaForUpdate("9080123456789012"))
                .thenReturn(Optional.of(cuentaActiva));
        when(transaccionRepository.findByIdDocumento("DOC-123456"))
                .thenReturn(Optional.empty());
        when(transaccionRepository.saveAndFlush(any(Transaccion.class)))
                .thenAnswer(i -> i.getArgument(0));

        Transaccion tx = pagoTxService.reservarFondos(
                request,
                new BigDecimal("150.00"),
                user,
                "hash123",
                "UPC001",
                "12:00:00"
        );

        assertNotNull(tx);
        assertEquals(EstadoTransaccion.PENDIENTE, tx.getEstado());
        assertEquals(new BigDecimal("350.00"), cuentaActiva.getSaldo());
        verify(cuentaRepository).save(cuentaActiva);
        verify(movimientoRepository).save(any(Movimiento.class));
    }

    @Test
    @DisplayName("Reservar fondos falla si la cuenta no existe")
    void testReservarFondosCuentaNoExiste() {
        when(cuentaRepository.findByNumeroCuentaForUpdate(anyString())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                pagoTxService.reservarFondos(request, new BigDecimal("150.00"), user, "h", "u", "12"));
    }

    @Test
    @DisplayName("Reservar fondos falla por control anti-IDOR si el cliente no coincide")
    void testReservarFondosAntiIdor() {
        AuthenticatedUser otroUsuario = new AuthenticatedUser(20L, 999L, "otro@mail.com", "hash", "ROLE_CLIENTE", java.util.Collections.emptyList(), true);
        when(cuentaRepository.findByNumeroCuentaForUpdate("9080123456789012"))
                .thenReturn(Optional.of(cuentaActiva));

        assertThrows(ResourceNotFoundException.class, () ->
                pagoTxService.reservarFondos(request, new BigDecimal("150.00"), otroUsuario, "h", "u", "12"));
    }

    @Test
    @DisplayName("Reservar fondos falla si la cuenta está inactiva o bloqueada")
    void testReservarFondosCuentaInactiva() {
        cuentaActiva.setActiva(false);
        when(cuentaRepository.findByNumeroCuentaForUpdate("9080123456789012"))
                .thenReturn(Optional.of(cuentaActiva));

        assertThrows(AccountBlockedException.class, () ->
                pagoTxService.reservarFondos(request, new BigDecimal("150.00"), user, "h", "u", "12"));
    }

    @Test
    @DisplayName("Reservar fondos con IdDocumento repetido y distinto hash lanza DuplicateRequestException")
    void testReservarFondosIdDocumentoDistintoHash() {
        Transaccion previa = Transaccion.builder().requestHash("hashOriginal").build();
        when(cuentaRepository.findByNumeroCuentaForUpdate("9080123456789012"))
                .thenReturn(Optional.of(cuentaActiva));
        when(transaccionRepository.findByIdDocumento("DOC-123456"))
                .thenReturn(Optional.of(previa));

        assertThrows(DuplicateRequestException.class, () ->
                pagoTxService.reservarFondos(request, new BigDecimal("150.00"), user, "hashDiferente", "u", "12"));
    }

    @Test
    @DisplayName("Reservar fondos con IdDocumento repetido y mismo hash retorna transacción previa")
    void testReservarFondosIdempotenteMismoHash() {
        Transaccion previa = Transaccion.builder().id(UUID.randomUUID()).requestHash("mismoHash").build();
        when(cuentaRepository.findByNumeroCuentaForUpdate("9080123456789012"))
                .thenReturn(Optional.of(cuentaActiva));
        when(transaccionRepository.findByIdDocumento("DOC-123456"))
                .thenReturn(Optional.of(previa));

        Transaccion resultado = pagoTxService.reservarFondos(request, new BigDecimal("150.00"), user, "mismoHash", "u", "12");

        assertEquals(previa, resultado);
        verify(transaccionRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Reservar fondos exitoso para usuario sin clienteId (ej. rol admin)")
    void testReservarFondosUsuarioSinClienteId() {
        AuthenticatedUser adminUser = new AuthenticatedUser(10L, null, "admin@empresa.com", "hash", "ROLE_ADMIN", java.util.Collections.emptyList(), true);
        when(cuentaRepository.findByNumeroCuentaForUpdate("9080123456789012"))
                .thenReturn(Optional.of(cuentaActiva));
        when(transaccionRepository.findByIdDocumento("DOC-123456"))
                .thenReturn(Optional.empty());
        when(transaccionRepository.saveAndFlush(any(Transaccion.class)))
                .thenAnswer(i -> i.getArgument(0));

        Transaccion tx = pagoTxService.reservarFondos(request, new BigDecimal("150.00"), adminUser, "h", "u", "12");
        assertNotNull(tx);
    }

    @Test
    @DisplayName("Reservar fondos falla si la cuenta tiene estatus BLOQUEADA o titular inactivo")
    void testReservarFondosCuentaBloqueadaOTitularInactivo() {
        cuentaActiva.setEstatus(EstatusCuenta.BLOQUEADA);
        when(cuentaRepository.findByNumeroCuentaForUpdate("9080123456789012"))
                .thenReturn(Optional.of(cuentaActiva));

        BigDecimal monto = new BigDecimal("150.00");
        assertThrows(AccountBlockedException.class, () ->
                pagoTxService.reservarFondos(request, monto, user, "h", "u", "12"));

        // Titular inactivo
        cuentaActiva.setEstatus(EstatusCuenta.ACTIVA);
        cuentaActiva.getCliente().setActivo(false);
        assertThrows(AccountBlockedException.class, () ->
                pagoTxService.reservarFondos(request, monto, user, "h", "u", "12"));
    }

    @Test
    @DisplayName("Reservar fondos falla por saldo insuficiente")
    void testReservarFondosSaldoInsuficiente() {
        cuentaActiva.setSaldo(new BigDecimal("50.00"));
        when(cuentaRepository.findByNumeroCuentaForUpdate("9080123456789012"))
                .thenReturn(Optional.of(cuentaActiva));
        when(transaccionRepository.findByIdDocumento("DOC-123456")).thenReturn(Optional.empty());

        assertThrows(InsufficientFundsException.class, () ->
                pagoTxService.reservarFondos(request, new BigDecimal("150.00"), user, "h", "u", "12"));
    }

    @Test
    @DisplayName("Marcar enviada actualiza estado a ENVIADA")
    void testMarcarEnviada() {
        UUID txId = UUID.randomUUID();
        Transaccion tx = Transaccion.builder().id(txId).estado(EstadoTransaccion.PENDIENTE).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(tx));

        pagoTxService.marcarEnviada(txId, "payloadEnc");

        assertEquals(EstadoTransaccion.ENVIADA, tx.getEstado());
        assertEquals("payloadEnc", tx.getPayloadCifrado());
        verify(transaccionRepository).save(tx);
    }

    @Test
    @DisplayName("Confirmar exitosa actualiza campos de proveedor y resolución")
    void testConfirmarExitosa() {
        UUID txId = UUID.randomUUID();
        Transaccion tx = Transaccion.builder().id(txId).estado(EstadoTransaccion.ENVIADA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(tx));

        pagoTxService.confirmarExitosa(txId, "AUTH999", "TK123", "01");

        assertEquals(EstadoTransaccion.EXITOSA, tx.getEstado());
        assertEquals("AUTH999", tx.getAutorizacionProveedor());
        verify(transaccionRepository).save(tx);
    }

    @Test
    @DisplayName("Confirmar exitosa es idempotente si ya estaba EXITOSA")
    void testConfirmarExitosaIdempotente() {
        UUID txId = UUID.randomUUID();
        Transaccion tx = Transaccion.builder().id(txId).estado(EstadoTransaccion.EXITOSA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(tx));

        pagoTxService.confirmarExitosa(txId, "AUTH999", "TK123", "01");

        verify(transaccionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Reversar transacción reincorpora saldo y crea movimiento de reverso")
    void testReversarTransaccionExitoso() {
        UUID txId = UUID.randomUUID();
        Transaccion tx = Transaccion.builder()
                .id(txId)
                .cuenta(cuentaActiva)
                .monto(new BigDecimal("150.00"))
                .estado(EstadoTransaccion.ENVIADA)
                .build();

        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(tx));
        when(movimientoRepository.existsByTransaccionIdAndTipo(txId, TipoMovimiento.REVERSO)).thenReturn(false);
        when(cuentaRepository.findByNumeroCuentaForUpdate(cuentaActiva.getNumeroCuenta())).thenReturn(Optional.of(cuentaActiva));

        pagoTxService.reversarTransaccion(txId, "FALLO_TIMEOUT");

        assertEquals(EstadoTransaccion.REVERSADA, tx.getEstado());
        assertEquals(new BigDecimal("650.00"), cuentaActiva.getSaldo()); // 500 + 150
        verify(movimientoRepository).save(any(Movimiento.class));
        verify(transaccionRepository).save(tx);
    }

    @Test
    @DisplayName("Marcar incierta restituye el saldo (sin cargo al cliente) y registra movimiento de reverso")
    void testMarcarIncierta() {
        UUID txId = UUID.randomUUID();
        cuentaActiva.setSaldo(new BigDecimal("350.00"));
        Transaccion tx = Transaccion.builder().id(txId).cuenta(cuentaActiva)
                .monto(new BigDecimal("150.00")).estado(EstadoTransaccion.ENVIADA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(tx));
        when(movimientoRepository.existsByTransaccionIdAndTipo(txId, TipoMovimiento.REVERSO)).thenReturn(false);
        when(cuentaRepository.findByNumeroCuentaForUpdate(cuentaActiva.getNumeroCuenta()))
                .thenReturn(Optional.of(cuentaActiva));

        pagoTxService.marcarIncierta(txId, "02", "Timeout");

        assertEquals(EstadoTransaccion.INCIERTA, tx.getEstado());
        assertNotNull(tx.getProximoIntentoEn());
        assertEquals(new BigDecimal("500.00"), cuentaActiva.getSaldo());
        verify(movimientoRepository).save(any(Movimiento.class));
        verify(transaccionRepository).save(tx);
    }

    @Test
    @DisplayName("Reservar fondos con cliente inactivo y cuenta sin cliente")
    void testReservarFondosClienteInactivoYCuentaSinCliente() {
        // Titular inactivo
        cliente.setActivo(false);
        when(cuentaRepository.findByNumeroCuentaForUpdate("9080123456789012")).thenReturn(Optional.of(cuentaActiva));
        BigDecimal monto = new BigDecimal("150.00");
        assertThrows(AccountBlockedException.class, () ->
                pagoTxService.reservarFondos(request, monto, user, "h", "u", "12"));

        // Cuenta sin cliente (ej. cuenta operativa del banco)
        cuentaActiva.setCliente(null);
        when(transaccionRepository.findByIdDocumento("DOC-123456")).thenReturn(Optional.empty());
        when(transaccionRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        Transaccion tx = pagoTxService.reservarFondos(request, monto, user, "h", "u", "12");
        assertNotNull(tx);
    }

    @Test
    @DisplayName("Transiciones de estado inválidas en marcarEnviada y confirmarExitosa")
    void testTransicionesInvalidas() {
        UUID txId = UUID.randomUUID();

        // marcarEnviada no aplica si ya es EXITOSA
        Transaccion txExitosa = Transaccion.builder().id(txId).estado(EstadoTransaccion.EXITOSA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(txExitosa));
        pagoTxService.marcarEnviada(txId, "cifrado");
        assertEquals(EstadoTransaccion.EXITOSA, txExitosa.getEstado());

        // confirmarExitosa no aplica si es REVERSADA
        Transaccion txReversada = Transaccion.builder().id(txId).estado(EstadoTransaccion.REVERSADA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(txReversada));
        pagoTxService.confirmarExitosa(txId, "AUTH", "TK", "01");
        assertEquals(EstadoTransaccion.REVERSADA, txReversada.getEstado());
    }

    @Test
    @DisplayName("Casos de reverso idempotente, transición no permitida, reverso duplicado y cuenta no encontrada")
    void testReversoCasosEspeciales() {
        UUID txId = UUID.randomUUID();

        // 1. Ya estaba REVERSADA (idempotente)
        Transaccion txRev = Transaccion.builder().id(txId).estado(EstadoTransaccion.REVERSADA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(txRev));
        pagoTxService.reversarTransaccion(txId, "motivo");

        // 2. Transición no permitida (desde EXITOSA)
        Transaccion txEx = Transaccion.builder().id(txId).estado(EstadoTransaccion.EXITOSA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(txEx));
        pagoTxService.reversarTransaccion(txId, "motivo");

        // 3. Ya existe movimiento de reverso previo
        Transaccion txEnv = Transaccion.builder().id(txId).cuenta(cuentaActiva).estado(EstadoTransaccion.ENVIADA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(txEnv));
        when(movimientoRepository.existsByTransaccionIdAndTipo(txId, TipoMovimiento.REVERSO)).thenReturn(true);
        pagoTxService.reversarTransaccion(txId, "motivo");
        assertEquals(EstadoTransaccion.REVERSADA, txEnv.getEstado());

        // 4. Cuenta bancaria no encontrada al intentar reversar
        Transaccion txConError = Transaccion.builder().id(txId).cuenta(cuentaActiva).monto(new BigDecimal("10.00")).estado(EstadoTransaccion.ENVIADA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(txConError));
        when(movimientoRepository.existsByTransaccionIdAndTipo(txId, TipoMovimiento.REVERSO)).thenReturn(false);
        when(cuentaRepository.findByNumeroCuentaForUpdate(any())).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> pagoTxService.reversarTransaccion(txId, "motivo"));
    }

    @Test
    @DisplayName("Marcar incierta es idempotente y no transiciona desde estados no válidos")
    void testMarcarInciertaIdempotenteEInvalida() {
        UUID txId = UUID.randomUUID();

        // Ya es INCIERTA
        Transaccion txInc = Transaccion.builder().id(txId).estado(EstadoTransaccion.INCIERTA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(txInc));
        pagoTxService.marcarIncierta(txId, "02", "motivo");

        // Desde EXITOSA
        Transaccion txEx = Transaccion.builder().id(txId).estado(EstadoTransaccion.EXITOSA).build();
        when(transaccionRepository.findById(txId)).thenReturn(Optional.of(txEx));
        pagoTxService.marcarIncierta(txId, "02", "motivo");
        assertEquals(EstadoTransaccion.EXITOSA, txEx.getEstado());
    }
}

