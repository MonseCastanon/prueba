package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.Cuenta;
import com.proyecto.servicios.enums.EstatusCuenta;
import com.proyecto.servicios.exception.BusinessRuleException;
import com.proyecto.servicios.exception.ResourceNotFoundException;
import com.proyecto.servicios.model.BloqueoDesbloqueoCuentaRequest;
import com.proyecto.servicios.model.CuentaPatchRequest;
import com.proyecto.servicios.model.CuentaResponse;
import com.proyecto.servicios.repositorys.sf.ClienteRepository;
import com.proyecto.servicios.repositorys.sf.CuentaRepository;
import com.proyecto.servicios.service.Impl.CuentaServiceImpl;
import com.proyecto.servicios.util.GeneradorCuentaUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CuentaServiceImplTest {

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private GeneradorCuentaUtil generadorCuentaUtil;

    @InjectMocks
    private CuentaServiceImpl cuentaService;

    private Cliente clienteActivo;
    private Cliente clienteInactivo;
    private Cuenta cuentaActiva;
    private Cuenta cuentaBloqueada;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(cuentaService, "prefijoCuenta", "9080");

        clienteActivo = Cliente.builder()
                .id(1L)
                .nombre("Juan")
                .apellidoPaterno("Pérez")
                .apellidoMaterno("López")
                .activo(true)
                .build();

        clienteInactivo = Cliente.builder()
                .id(2L)
                .nombre("María")
                .apellidoPaterno("Gómez")
                .activo(false)
                .build();

        cuentaActiva = Cuenta.builder()
                .id(10L)
                .cliente(clienteActivo)
                .numeroCuenta("9080123456789012")
                .saldo(new BigDecimal("1500.00"))
                .estatus(EstatusCuenta.ACTIVA)
                .activa(true)
                .fechaCreacion(OffsetDateTime.now())
                .build();

        cuentaBloqueada = Cuenta.builder()
                .id(20L)
                .cliente(clienteActivo)
                .numeroCuenta("9080987654321098")
                .saldo(new BigDecimal("500.00"))
                .estatus(EstatusCuenta.BLOQUEADA)
                .activa(false)
                .fechaCreacion(OffsetDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Crear cuenta exitosamente para cliente activo con saldo inicial")
    void testCrearCuentaExitoso() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(clienteActivo));
        when(generadorCuentaUtil.generarNumeroCuenta(anyString())).thenReturn("9080111122223333");
        when(cuentaRepository.existsByNumeroCuenta("9080111122223333")).thenReturn(false);
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CuentaResponse resp = cuentaService.crearCuentaParaCliente(1L, new BigDecimal("200.00"));

        assertNotNull(resp);
        assertEquals("9080111122223333", resp.getNumeroCuenta());
        assertEquals(new BigDecimal("200.00"), resp.getSaldo());
        assertEquals(EstatusCuenta.ACTIVA.name(), resp.getEstatus());
        verify(cuentaRepository).save(any(Cuenta.class));
    }

    @Test
    @DisplayName("Crear cuenta con saldo inicial nulo asigna saldo cero")
    void testCrearCuentaSaldoNuloAsignaCero() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(clienteActivo));
        when(generadorCuentaUtil.generarNumeroCuenta(anyString())).thenReturn("9080111122223333");
        when(cuentaRepository.existsByNumeroCuenta("9080111122223333")).thenReturn(false);
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CuentaResponse resp = cuentaService.crearCuentaParaCliente(1L, null);

        assertNotNull(resp);
        assertEquals(BigDecimal.ZERO, resp.getSaldo());
    }

    @Test
    @DisplayName("Crear cuenta falla si el cliente no existe")
    void testCrearCuentaClienteNoExiste() {
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                cuentaService.crearCuentaParaCliente(99L, BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Crear cuenta falla si el cliente está inactivo")
    void testCrearCuentaClienteInactivo() {
        when(clienteRepository.findById(2L)).thenReturn(Optional.of(clienteInactivo));

        assertThrows(BusinessRuleException.class, () ->
                cuentaService.crearCuentaParaCliente(2L, BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Crear cuenta falla si el saldo inicial es negativo")
    void testCrearCuentaSaldoNegativo() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(clienteActivo));

        assertThrows(BusinessRuleException.class, () ->
                cuentaService.crearCuentaParaCliente(1L, new BigDecimal("-50.00")));
    }

    @Test
    @DisplayName("Consultar por número exitoso")
    void testConsultarPorNumeroExitoso() {
        when(cuentaRepository.findByNumeroCuenta("9080123456789012")).thenReturn(Optional.of(cuentaActiva));

        CuentaResponse resp = cuentaService.consultarPorNumero("9080123456789012");

        assertNotNull(resp);
        assertEquals("9080123456789012", resp.getNumeroCuenta());
        assertEquals("Juan Pérez", resp.getNombreTitular());
    }

    @Test
    @DisplayName("Consultar por número con parámetro nulo o en blanco lanza ResourceNotFoundException")
    void testConsultarPorNumeroInvalido() {
        assertThrows(ResourceNotFoundException.class, () -> cuentaService.consultarPorNumero(null));
        assertThrows(ResourceNotFoundException.class, () -> cuentaService.consultarPorNumero("   "));
    }

    @Test
    @DisplayName("Consultar por cliente ID retorna lista de cuentas")
    void testConsultarPorClienteId() {
        when(cuentaRepository.findByClienteId(1L)).thenReturn(List.of(cuentaActiva));

        List<CuentaResponse> resp = cuentaService.consultarPorClienteId(1L);

        assertEquals(1, resp.size());
        assertEquals("9080123456789012", resp.get(0).getNumeroCuenta());
    }

    @Test
    @DisplayName("Consultar por estatus retorna lista de cuentas")
    void testConsultarPorEstatus() {
        when(cuentaRepository.findByEstatus(EstatusCuenta.ACTIVA)).thenReturn(List.of(cuentaActiva));

        List<CuentaResponse> resp = cuentaService.consultarPorEstatus(EstatusCuenta.ACTIVA);

        assertEquals(1, resp.size());
    }

    @Test
    @DisplayName("Consultar cuentas activas retorna lista")
    void testConsultarCuentasActivas() {
        when(cuentaRepository.findByActivaTrue()).thenReturn(List.of(cuentaActiva));

        List<CuentaResponse> resp = cuentaService.consultarCuentasActivas();

        assertEquals(1, resp.size());
    }

    @Test
    @DisplayName("Consultar saldo retorna el saldo actual")
    void testConsultarSaldo() {
        when(cuentaRepository.findByNumeroCuenta("9080123456789012")).thenReturn(Optional.of(cuentaActiva));

        BigDecimal saldo = cuentaService.consultarSaldo("9080123456789012");

        assertEquals(new BigDecimal("1500.00"), saldo);
    }

    @Test
    @DisplayName("Bloquear cuenta exitoso")
    void testBloquearCuentaExitoso() {
        when(cuentaRepository.findByNumeroCuenta("9080123456789012")).thenReturn(Optional.of(cuentaActiva));
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BloqueoDesbloqueoCuentaRequest req = new BloqueoDesbloqueoCuentaRequest("Sospecha fraude", "OPERADOR1");
        CuentaResponse resp = cuentaService.bloquearCuenta("9080123456789012", req);

        assertNotNull(resp);
        assertEquals(EstatusCuenta.BLOQUEADA.name(), resp.getEstatus());
        assertFalse(resp.getActiva());
    }

    @Test
    @DisplayName("Bloquear cuenta falla si ya está bloqueada")
    void testBloquearCuentaYaBloqueada() {
        when(cuentaRepository.findByNumeroCuenta("9080987654321098")).thenReturn(Optional.of(cuentaBloqueada));

        BloqueoDesbloqueoCuentaRequest req = new BloqueoDesbloqueoCuentaRequest("Motivo", "OP");
        assertThrows(BusinessRuleException.class, () ->
                cuentaService.bloquearCuenta("9080987654321098", req));
    }

    @Test
    @DisplayName("Bloquear cuenta falla si está cancelada")
    void testBloquearCuentaCancelada() {
        Cuenta cancelada = Cuenta.builder()
                .numeroCuenta("9080000000000000")
                .estatus(EstatusCuenta.CANCELADA)
                .build();
        when(cuentaRepository.findByNumeroCuenta("9080000000000000")).thenReturn(Optional.of(cancelada));

        BloqueoDesbloqueoCuentaRequest req = new BloqueoDesbloqueoCuentaRequest("Motivo", "OP");
        assertThrows(BusinessRuleException.class, () ->
                cuentaService.bloquearCuenta("9080000000000000", req));
    }

    @Test
    @DisplayName("Desbloquear cuenta exitoso")
    void testDesbloquearCuentaExitoso() {
        when(cuentaRepository.findByNumeroCuenta("9080987654321098")).thenReturn(Optional.of(cuentaBloqueada));
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BloqueoDesbloqueoCuentaRequest req = new BloqueoDesbloqueoCuentaRequest("Aclaración realizada", "OPERADOR1");
        CuentaResponse resp = cuentaService.desbloquearCuenta("9080987654321098", req);

        assertNotNull(resp);
        assertEquals(EstatusCuenta.ACTIVA.name(), resp.getEstatus());
        assertTrue(resp.getActiva());
    }

    @Test
    @DisplayName("Desbloquear cuenta falla si no estaba bloqueada")
    void testDesbloquearCuentaNoBloqueada() {
        when(cuentaRepository.findByNumeroCuenta("9080123456789012")).thenReturn(Optional.of(cuentaActiva));

        BloqueoDesbloqueoCuentaRequest req = new BloqueoDesbloqueoCuentaRequest("Motivo", "OP");
        assertThrows(BusinessRuleException.class, () ->
                cuentaService.desbloquearCuenta("9080123456789012", req));
    }

    @Test
    @DisplayName("Desbloquear cuenta falla si el cliente titular está inactivo o nulo")
    void testDesbloquearCuentaClienteInactivo() {
        Cuenta cuentaConClienteInactivo = Cuenta.builder()
                .numeroCuenta("9080987654321098")
                .cliente(clienteInactivo)
                .estatus(EstatusCuenta.BLOQUEADA)
                .build();
        when(cuentaRepository.findByNumeroCuenta("9080987654321098")).thenReturn(Optional.of(cuentaConClienteInactivo));

        BloqueoDesbloqueoCuentaRequest req = new BloqueoDesbloqueoCuentaRequest("Motivo", "OP");
        assertThrows(BusinessRuleException.class, () ->
                cuentaService.desbloquearCuenta("9080987654321098", req));

        // Cliente nulo
        cuentaConClienteInactivo.setCliente(null);
        assertThrows(BusinessRuleException.class, () ->
                cuentaService.desbloquearCuenta("9080987654321098", req));
    }

    @Test
    @DisplayName("Patch cuenta falla si intenta modificar el saldo directamente")
    void testPatchCuentaSaldoModificarFalla() {
        when(cuentaRepository.findByNumeroCuenta("9080123456789012")).thenReturn(Optional.of(cuentaActiva));

        CuentaPatchRequest req = new CuentaPatchRequest();
        req.setSaldo(new BigDecimal("9999.00"));

        assertThrows(BusinessRuleException.class, () ->
                cuentaService.patchCuenta("9080123456789012", req));
    }

    @Test
    @DisplayName("Patch cuenta cambiando estatus a BLOQUEADA")
    void testPatchCuentaCambiaABloqueada() {
        when(cuentaRepository.findByNumeroCuenta("9080123456789012")).thenReturn(Optional.of(cuentaActiva));
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CuentaPatchRequest req = new CuentaPatchRequest();
        req.setEstatus(EstatusCuenta.BLOQUEADA);
        req.setMotivo("Bloqueo por parche");

        CuentaResponse resp = cuentaService.patchCuenta("9080123456789012", req);

        assertNotNull(resp);
        assertEquals(EstatusCuenta.BLOQUEADA.name(), resp.getEstatus());
    }

    @Test
    @DisplayName("Patch cuenta cambiando estatus a ACTIVA")
    void testPatchCuentaCambiaAActiva() {
        when(cuentaRepository.findByNumeroCuenta("9080987654321098")).thenReturn(Optional.of(cuentaBloqueada));
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CuentaPatchRequest req = new CuentaPatchRequest();
        req.setEstatus(EstatusCuenta.ACTIVA);
        req.setMotivo("Desbloqueo por parche");

        CuentaResponse resp = cuentaService.patchCuenta("9080987654321098", req);

        assertNotNull(resp);
        assertEquals(EstatusCuenta.ACTIVA.name(), resp.getEstatus());
    }

    @Test
    @DisplayName("Patch cuenta con mismo estatus o estatus CANCELADA")
    void testPatchCuentaMismoEstatusOCancelada() {
        when(cuentaRepository.findByNumeroCuenta("9080123456789012")).thenReturn(Optional.of(cuentaActiva));
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Mismo estatus (no entra al if)
        CuentaPatchRequest reqMismo = new CuentaPatchRequest();
        reqMismo.setEstatus(EstatusCuenta.ACTIVA);
        assertNotNull(cuentaService.patchCuenta("9080123456789012", reqMismo));

        // Estatus CANCELADA (entra al if exterior, pero no es ni BLOQUEADA ni ACTIVA)
        CuentaPatchRequest reqCancelada = new CuentaPatchRequest();
        reqCancelada.setEstatus(EstatusCuenta.CANCELADA);
        assertNotNull(cuentaService.patchCuenta("9080123456789012", reqCancelada));

        // Estatus nulo (cubre request.getEstatus() == null en línea 158)
        CuentaPatchRequest reqEstatusNulo = new CuentaPatchRequest();
        reqEstatusNulo.setEstatus(null);
        reqEstatusNulo.setMotivo("Solo motivo");
        assertNotNull(cuentaService.patchCuenta("9080123456789012", reqEstatusNulo));
    }

    @Test
    @DisplayName("Crear cuenta reintenta si el número generado ya existe (colisión)")
    void testCrearCuentaColisionNumero() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(clienteActivo));
        when(generadorCuentaUtil.generarNumeroCuenta(anyString()))
                .thenReturn("9080111122223333", "9080999988887777");
        when(cuentaRepository.existsByNumeroCuenta("9080111122223333")).thenReturn(true);
        when(cuentaRepository.existsByNumeroCuenta("9080999988887777")).thenReturn(false);
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CuentaResponse resp = cuentaService.crearCuentaParaCliente(1L, null);
        assertNotNull(resp);
        assertEquals("9080999988887777", resp.getNumeroCuenta());
    }

    @Test
    @DisplayName("Consultar por número con cliente nulo y estatus nulo")
    void testConsultarCuentaSinClienteYSinEstatus() {
        Cuenta cuentaSinCliente = Cuenta.builder()
                .numeroCuenta("9080555555555555")
                .cliente(null)
                .estatus(null)
                .saldo(BigDecimal.ZERO)
                .build();
        when(cuentaRepository.findByNumeroCuenta("9080555555555555")).thenReturn(Optional.of(cuentaSinCliente));

        CuentaResponse resp = cuentaService.consultarPorNumero("9080555555555555");
        assertNotNull(resp);
        assertNull(resp.getClienteId());
        assertEquals("", resp.getNombreTitular());
        assertNull(resp.getEstatus());
    }

    @Test
    @DisplayName("buscarPorNumero con número nulo, en blanco o no encontrado lanza ResourceNotFoundException")
    void testBuscarPorNumeroCasosNoEncontrado() {
        assertThrows(ResourceNotFoundException.class, () -> cuentaService.consultarPorNumero(null));
        assertThrows(ResourceNotFoundException.class, () -> cuentaService.consultarPorNumero("   "));

        when(cuentaRepository.findByNumeroCuenta("9080999999999999")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> cuentaService.consultarPorNumero("9080999999999999"));
    }
}

