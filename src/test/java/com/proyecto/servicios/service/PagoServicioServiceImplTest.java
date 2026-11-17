package com.proyecto.servicios.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.client.GestoPagoSendTxClient;
import com.proyecto.servicios.config.GestoPagoProperties;
import com.proyecto.servicios.config.security.AuthenticatedUser;
import com.proyecto.servicios.entity.mongo.CatProductoDocument;
import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.Cuenta;
import com.proyecto.servicios.entity.sf.Transaccion;
import com.proyecto.servicios.enums.AccionTransaccion;
import com.proyecto.servicios.enums.EstadoTransaccion;
import com.proyecto.servicios.exception.ResourceNotFoundException;
import com.proyecto.servicios.model.PagoServicioRequest;
import com.proyecto.servicios.model.PagoServicioResponse;
import com.proyecto.servicios.model.gestopago.xml.GestoPagoSendTxResponse;
import com.proyecto.servicios.repositorys.sf.TransaccionRepository;
import com.proyecto.servicios.service.Impl.PagoServicioServiceImpl;
import com.proyecto.servicios.service.validation.CatalogoPagoValidator;
import com.proyecto.servicios.service.validation.LimitesPago;
import com.proyecto.servicios.service.validation.MontoValidator;
import com.proyecto.servicios.service.validation.ReglaMonto;
import com.proyecto.servicios.util.AesPayloadCipher;
import com.proyecto.servicios.util.JaxbXmlParserUtil;
import com.proyecto.servicios.util.UpcGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PagoServicioServiceImplTest {

    @Mock
    private PinService pinService;
    @Mock
    private CatalogoPagoValidator catalogoValidator;
    @Mock
    private MontoValidator montoValidator;
    @Mock
    private LimitesPago limites;
    @Mock
    private IdempotenciaService idempotenciaService;
    @Mock
    private GestoPagoTokenProvider tokenProvider;
    @Mock
    private PagoTxService pagoTxService;
    @Mock
    private UpcGenerator upcGenerator;
    @Mock
    private AesPayloadCipher cipher;
    @Mock
    private GestoPagoSendTxClient sendTxClient;
    @Mock
    private JaxbXmlParserUtil xmlParser;
    @Mock
    private GestoPagoRespuestaClassifier classifier;
    @Mock
    private TransaccionRepository transaccionRepository;
    @Mock
    private GestoPagoProperties properties;
    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private PagoServicioServiceImpl pagoServicioService;

    private AuthenticatedUser authUser;
    private PagoServicioRequest request;
    private CatProductoDocument productoMock;
    private Transaccion transaccionMock;
    private Cuenta cuentaMock;

    @BeforeEach
    void setUp() {
        authUser = new AuthenticatedUser(
                1L, 1001L, "cliente@banco.com", "hash", "ROLE_CLIENTE", Collections.emptyList(), true);

        request = new PagoServicioRequest(
                "9080512384", 5, 101, "DOC-12345678", "CONTRATO-5555", new BigDecimal("150.00"), "1234");

        productoMock = CatProductoDocument.builder()
                .idProducto(101)
                .idServicio(5)
                .tipoFront(2)
                .precio("12.00")
                .activo(true)
                .build();

        Cliente cliente = Cliente.builder().id(1001L).build();
        cuentaMock = Cuenta.builder().id(10L).numeroCuenta("9080512384").cliente(cliente).build();

        transaccionMock = Transaccion.builder()
                .id(UUID.randomUUID())
                .cuenta(cuentaMock)
                .idDocumento("DOC-12345678")
                .upc("U000000100001")
                .horaLocal("20261028143000")
                .idProducto(101)
                .idServicio(5)
                .referenciaEnmascarada("****5555")
                .monto(new BigDecimal("150.00"))
                .estado(EstadoTransaccion.PENDIENTE)
                .fechaCreacion(OffsetDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Flujo exitoso: respuesta '01' de Gestopago confirma débito y retorna estado EXITOSA")
    void testPagarExitoso() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(ReglaMonto.class), eq(new BigDecimal("150.00")))).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(anyString(), anyInt(), anyInt(), anyString(), any(BigDecimal.class))).thenReturn("fakeHash");
        when(idempotenciaService.validarYObtenerPrevia(eq("DOC-12345678"), isNull(), eq("fakeHash"))).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), anyString(), anyString(), anyString())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"json\":true}");
        when(cipher.cifrarJson(anyString())).thenReturn("payloadCifradoBase64");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE><MENSAJE><CODIGO>01</CODIGO></MENSAJE></RESPONSE>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        respGp.setNumAutorizacion("AUT-998877");
        respGp.setIdTx("TX-123");
        GestoPagoSendTxResponse.MensajeNode node = new GestoPagoSendTxResponse.MensajeNode();
        node.setCodigo("01");
        node.setTexto("Operacion exitosa");
        respGp.setMensaje(node);

        when(xmlParser.parseXmlString(anyString(), eq(GestoPagoSendTxResponse.class))).thenReturn(respGp);
        when(classifier.clasificarSendTx(respGp)).thenReturn(AccionTransaccion.CONFIRMAR_EXITO);

        PagoServicioResponse respuesta = pagoServicioService.pagar(request, authUser);

        assertNotNull(respuesta);
        assertEquals(EstadoTransaccion.EXITOSA, respuesta.estado());
        assertEquals("AUT-998877", respuesta.numAutorizacion());
        verify(pagoTxService, times(1)).marcarEnviada(eq(transaccionMock.getId()), eq("payloadCifradoBase64"));
        verify(pagoTxService, times(1)).confirmarExitosa(eq(transaccionMock.getId()), eq("AUT-998877"), eq("TX-123"), eq("01"));
        verify(pagoTxService, never()).reversarTransaccion(any(), any());
    }

    @Test
    @DisplayName("Rechazo definitivo: código '02' (saldo mayorista insuficiente) reversa el saldo retenido")
    void testPagarRechazoDefinitivo() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(ReglaMonto.class), eq(new BigDecimal("150.00")))).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(anyString(), anyInt(), anyInt(), anyString(), any(BigDecimal.class))).thenReturn("fakeHash");
        when(idempotenciaService.validarYObtenerPrevia(eq("DOC-12345678"), isNull(), eq("fakeHash"))).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), anyString(), anyString(), anyString())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"json\":true}");
        when(cipher.cifrarJson(anyString())).thenReturn("payloadCifradoBase64");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE><MENSAJE><CODIGO>02</CODIGO></MENSAJE></RESPONSE>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        GestoPagoSendTxResponse.MensajeNode node = new GestoPagoSendTxResponse.MensajeNode();
        node.setCodigo("02");
        node.setTexto("Saldo insuficiente de la distribuidora");
        respGp.setMensaje(node);

        when(xmlParser.parseXmlString(anyString(), eq(GestoPagoSendTxResponse.class))).thenReturn(respGp);
        when(classifier.clasificarSendTx(respGp)).thenReturn(AccionTransaccion.REVERSAR_SALDO);

        PagoServicioResponse respuesta = pagoServicioService.pagar(request, authUser);

        assertNotNull(respuesta);
        assertEquals(EstadoTransaccion.REVERSADA, respuesta.estado());
        verify(pagoTxService, times(1)).reversarTransaccion(eq(transaccionMock.getId()), contains("Saldo insuficiente"));
        verify(pagoTxService, never()).confirmarExitosa(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Timeout o caída de red: marca la transacción como INCIERTA, los fondos SIGUEN retenidos y no se reintenta")
    void testPagarTimeoutRed() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(ReglaMonto.class), eq(new BigDecimal("150.00")))).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(anyString(), anyInt(), anyInt(), anyString(), any(BigDecimal.class))).thenReturn("fakeHash");
        when(idempotenciaService.validarYObtenerPrevia(eq("DOC-12345678"), isNull(), eq("fakeHash"))).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), anyString(), anyString(), anyString())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"json\":true}");
        when(cipher.cifrarJson(anyString())).thenReturn("payloadCifradoBase64");
        when(sendTxClient.sendTxXml(any())).thenThrow(new RuntimeException("Read timed out (65s)"));

        PagoServicioResponse respuesta = pagoServicioService.pagar(request, authUser);

        assertNotNull(respuesta);
        assertEquals(EstadoTransaccion.PENDIENTE, respuesta.estado()); // En proceso
        verify(pagoTxService, times(1)).marcarIncierta(eq(transaccionMock.getId()), eq("TIMEOUT_RED"), anyString());
        verify(pagoTxService, never()).reversarTransaccion(any(), any());
        verify(pagoTxService, never()).confirmarExitosa(any(), any(), any(), any());
    }

    @Test
    @DisplayName("SocketTimeoutException de Feign: INCIERTA, un único envío (sin reintento) y se devuelve el idDocumento")
    void testPagarSocketTimeoutNoReintenta() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(ReglaMonto.class), eq(new BigDecimal("150.00")))).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(anyString(), anyInt(), anyInt(), anyString(), any(BigDecimal.class))).thenReturn("fakeHash");
        when(idempotenciaService.validarYObtenerPrevia(eq("DOC-12345678"), isNull(), eq("fakeHash"))).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), anyString(), anyString(), anyString())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"json\":true}");
        when(cipher.cifrarJson(anyString())).thenReturn("payloadCifradoBase64");
        feign.Request feignRequest = feign.Request.create(feign.Request.HttpMethod.POST, "http://localhost/sendTx",
                java.util.Map.of(), null, java.nio.charset.StandardCharsets.UTF_8, null);
        when(sendTxClient.sendTxXml(any())).thenThrow(new feign.RetryableException(-1, "Read timed out",
                feign.Request.HttpMethod.POST, new java.net.SocketTimeoutException("Read timed out"), (Long) null, feignRequest));

        PagoServicioResponse respuesta = pagoServicioService.pagar(request, authUser);

        assertEquals("DOC-12345678", respuesta.idDocumento());
        assertEquals(EstadoTransaccion.PENDIENTE, respuesta.estado());
        verify(sendTxClient, times(1)).sendTxXml(any());
        verify(pagoTxService, times(1)).marcarIncierta(eq(transaccionMock.getId()), eq("TIMEOUT_RED"), anyString());
        verify(pagoTxService, never()).reversarTransaccion(any(), any());
    }

    @Test
    @DisplayName("Idempotencia: Solicitud repetida con mismo IdDocumento devuelve el resultado guardado sin tocar Gestopago")
    void testPagarIdempotenciaPrevia() {
        transaccionMock.setEstado(EstadoTransaccion.EXITOSA);
        transaccionMock.setAutorizacionProveedor("AUT-PREVIA-123");
        transaccionMock.setIdTicketProveedor("TX-PREVIA-456");

        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(ReglaMonto.class), eq(new BigDecimal("150.00")))).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(anyString(), anyInt(), anyInt(), anyString(), any(BigDecimal.class))).thenReturn("fakeHash");
        when(idempotenciaService.validarYObtenerPrevia(eq("DOC-12345678"), isNull(), eq("fakeHash"))).thenReturn(Optional.of(transaccionMock));

        PagoServicioResponse respuesta = pagoServicioService.pagar(request, authUser);

        assertNotNull(respuesta);
        assertEquals(EstadoTransaccion.EXITOSA, respuesta.estado());
        assertEquals("AUT-PREVIA-123", respuesta.numAutorizacion());
        verify(sendTxClient, never()).sendTxXml(any());
        verify(pagoTxService, never()).reservarFondos(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Pago cuando la respuesta clasifica como MARCAR_INCIERTA_PARA_CONCILIACION")
    void testPagarRespuestaIncierta() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(ReglaMonto.class), eq(new BigDecimal("150.00")))).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(anyString(), anyInt(), anyInt(), anyString(), any(BigDecimal.class))).thenReturn("fakeHash");
        when(idempotenciaService.validarYObtenerPrevia(eq("DOC-12345678"), isNull(), eq("fakeHash"))).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), anyString(), anyString(), anyString())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"json\":true}");
        when(cipher.cifrarJson(anyString())).thenReturn("payloadCifradoBase64");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE/>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        when(xmlParser.parseXmlString(anyString(), eq(GestoPagoSendTxResponse.class))).thenReturn(respGp);
        when(classifier.clasificarSendTx(respGp)).thenReturn(AccionTransaccion.MARCAR_INCIERTA_PARA_CONCILIACION);

        PagoServicioResponse respuesta = pagoServicioService.pagar(request, authUser);

        assertNotNull(respuesta);
        assertEquals(EstadoTransaccion.PENDIENTE, respuesta.estado());
        verify(pagoTxService).marcarIncierta(eq(transaccionMock.getId()), anyString(), anyString());
    }

    @Test
    @DisplayName("Consultar transacción exitosa y fallas por IDOR o no encontrada")
    void testConsultarTransaccion() {
        when(transaccionRepository.findByIdDocumento("DOC-12345678")).thenReturn(Optional.of(transaccionMock));

        com.proyecto.servicios.model.PagoServicioConsultaRequest consultaReq =
                new com.proyecto.servicios.model.PagoServicioConsultaRequest("DOC-12345678", "9080512384");

        PagoServicioResponse resp = pagoServicioService.consultar(consultaReq, authUser);
        assertNotNull(resp);

        // Anti IDOR: usuario de otro cliente
        AuthenticatedUser otro = new AuthenticatedUser(2L, 9999L, "otro@mail.com", "h", "R", Collections.emptyList(), true);
        assertThrows(ResourceNotFoundException.class, () -> pagoServicioService.consultar(consultaReq, otro));

        // No encontrada
        when(transaccionRepository.findByIdDocumento("DOC-INEXISTENTE")).thenReturn(Optional.empty());
        com.proyecto.servicios.model.PagoServicioConsultaRequest consultaInexistente =
                new com.proyecto.servicios.model.PagoServicioConsultaRequest("DOC-INEXISTENTE", "9080512384");
        assertThrows(ResourceNotFoundException.class, () -> pagoServicioService.consultar(consultaInexistente, authUser));
    }

    @Test
    @DisplayName("Payload JSON para pines redimibles (idCatTipoServicio=10) y recargas (tipoFront=1)")
    void testConstruirPayloadVariantes() throws Exception {
        productoMock.setIdCatTipoServicio(10);
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE/>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        when(xmlParser.parseXmlString(any(), any())).thenReturn(respGp);
        when(classifier.clasificarSendTx(any())).thenReturn(AccionTransaccion.CONFIRMAR_EXITO);

        assertNotNull(pagoServicioService.pagar(request, authUser));
    }

    @Test
    @DisplayName("DataIntegrityViolationException en reservarFondos con transacción previa existente")
    void testReservarFondosConcurrenciaConPrevia() {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(eq("DOC-12345678"), isNull(), eq("h")))
                .thenReturn(Optional.empty()) // primer chequeo antes del lock
                .thenReturn(Optional.of(transaccionMock)); // chequeo dentro del catch
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any()))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("Duplicado"));

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
    }

    @Test
    @DisplayName("DataIntegrityViolationException en reservarFondos sin transacción previa relanza excepción")
    void testReservarFondosConcurrenciaSinPrevia() {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(eq("DOC-12345678"), isNull(), eq("h")))
                .thenReturn(Optional.empty()) // primer chequeo antes del lock
                .thenReturn(Optional.empty()); // chequeo dentro del catch
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any()))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("Duplicado"));

        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> pagoServicioService.pagar(request, authUser));
    }

    @Test
    @DisplayName("Detección de UPC distinto bajo lock retorna transacción existente")
    void testUpcDistintoBajoLock() {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");

        Transaccion txConOtroUpc = Transaccion.builder()
                .id(UUID.randomUUID())
                .cuenta(cuentaMock)
                .upc("U_DISTINTO_PREVIO")
                .estado(EstadoTransaccion.EXITOSA)
                .build();
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(txConOtroUpc);

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
        assertEquals(EstadoTransaccion.EXITOSA, resp.estado());
        verify(sendTxClient, never()).sendTxXml(any());
    }

    @Test
    @DisplayName("FeignException 401 invalida el token de GestoPago")
    void testFeignException401InvalidaToken() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");

        feign.FeignException feignEx = mock(feign.FeignException.class);
        when(feignEx.status()).thenReturn(401);
        when(sendTxClient.sendTxXml(any())).thenThrow(feignEx);

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
        assertEquals(EstadoTransaccion.PENDIENTE, resp.estado());
        verify(tokenProvider).invalidarToken();
    }

    @Test
    @DisplayName("Payload JSON para recarga telefónica (tipoFront=1) y unidad nula")
    void testPayloadRecargaTipoFront1() throws Exception {
        CatProductoDocument prodRecarga = CatProductoDocument.builder()
                .idProducto(200)
                .idServicio(6)
                .tipoFront(1)
                .precio("100.00")
                .idCatTipoServicio(null)
                .activo(true)
                .build();
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(prodRecarga);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("100.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(properties.unidad()).thenReturn(null); // rama default "083"
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE/>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        respGp.setMensaje(null); // rama mensaje nulo
        when(xmlParser.parseXmlString(any(), any())).thenReturn(respGp);
        when(classifier.clasificarSendTx(any())).thenReturn(AccionTransaccion.REVERSAR_SALDO);

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
        assertEquals(EstadoTransaccion.REVERSADA, resp.estado());
    }

    @Test
    @DisplayName("Payload JSON para entretenimiento (catTipo=11)")
    void testPayloadEntretenimientoCatTipo11() throws Exception {
        CatProductoDocument prodCat11 = CatProductoDocument.builder()
                .idProducto(300)
                .idServicio(7)
                .tipoFront(2)
                .precio("50.00")
                .idCatTipoServicio(11)
                .activo(true)
                .build();
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(prodCat11);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("50.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE/>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        when(xmlParser.parseXmlString(any(), any())).thenReturn(respGp);
        when(classifier.clasificarSendTx(any())).thenReturn(AccionTransaccion.CONFIRMAR_EXITO);

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
    }

    @Test
    @DisplayName("Payload JSON para catTipo=10 y producto con tipoFront nulo")
    void testPayloadCatTipo10YTipoFrontNulo() throws Exception {
        CatProductoDocument prodCat10 = CatProductoDocument.builder()
                .idProducto(301)
                .idServicio(7)
                .precio("50.00")
                .idCatTipoServicio(10) // pines redimibles
                .tipoFront(2)
                .activo(true)
                .build();
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(prodCat10);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("50.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE/>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        when(xmlParser.parseXmlString(any(), any())).thenReturn(respGp);
        when(classifier.clasificarSendTx(any())).thenReturn(AccionTransaccion.CONFIRMAR_EXITO);

        assertNotNull(pagoServicioService.pagar(request, authUser));

        // Ahora producto con catTipo nulo y tipoFront nulo (o distinto de 1 y 2)
        CatProductoDocument prodSinTipos = CatProductoDocument.builder()
                .idProducto(302)
                .idServicio(7)
                .precio("50.00")
                .idCatTipoServicio(null)
                .tipoFront(null)
                .activo(true)
                .build();
        java.lang.reflect.Method payloadMethod = com.proyecto.servicios.service.Impl.PagoServicioServiceImpl.class.getDeclaredMethod(
                "construirPayloadJson", com.proyecto.servicios.entity.sf.Transaccion.class, CatProductoDocument.class,
                String.class, String.class, BigDecimal.class, String.class);
        payloadMethod.setAccessible(true);
        String jsonResult = (String) payloadMethod.invoke(pagoServicioService, transaccionMock, prodSinTipos, "20261114120000", "U000000100001", new BigDecimal("50.00"), "CONTRATO-5555");
        assertNotNull(jsonResult);
    }

    @Test
    @DisplayName("Respuesta ambigua con mensaje completo marca incierta con código y motivo del switch")
    void testMarcarInciertaConMensajeCompleto() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE/>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        GestoPagoSendTxResponse.MensajeNode node = new GestoPagoSendTxResponse.MensajeNode();
        node.setCodigo("82");
        node.setTexto("Timeout interbancario");
        respGp.setMensaje(node);

        when(xmlParser.parseXmlString(any(), any())).thenReturn(respGp);
        when(classifier.clasificarSendTx(any())).thenReturn(AccionTransaccion.MARCAR_INCIERTA_PARA_CONCILIACION);

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
        assertEquals(EstadoTransaccion.PENDIENTE, resp.estado());
        verify(pagoTxService).marcarIncierta(transaccionMock.getId(), "82", "Timeout interbancario");
    }

    @Test
    @DisplayName("Error al serializar JSON en payload lanza IllegalStateException")
    void testErrorSerializarJsonPayload() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenThrow(new com.fasterxml.jackson.core.JsonParseException(null, "Error JSON"));

        assertThrows(IllegalStateException.class, () -> pagoServicioService.pagar(request, authUser));
    }

    @Test
    @DisplayName("Respuesta ambigua con mensaje nulo marca incierta con defaults")
    void testMarcarInciertaMensajeNulo() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE/>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        respGp.setMensaje(null);
        when(xmlParser.parseXmlString(any(), any())).thenReturn(respGp);
        when(classifier.clasificarSendTx(any())).thenReturn(AccionTransaccion.MARCAR_INCIERTA_PARA_CONCILIACION);

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
        assertEquals(EstadoTransaccion.PENDIENTE, resp.estado());
        verify(pagoTxService).marcarIncierta(transaccionMock.getId(), "INDETERMINADO", "Respuesta ambigua");
    }

    @Test
    @DisplayName("FeignException 403 invalida el token de GestoPago")
    void testFeignException403InvalidaToken() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");

        feign.Request feignReq = feign.Request.create(feign.Request.HttpMethod.POST, "http://gestopago/sendTx.do", java.util.Collections.emptyMap(), null, java.nio.charset.StandardCharsets.UTF_8, null);
        when(sendTxClient.sendTxXml(any())).thenThrow(new feign.FeignException.Forbidden("Forbidden", feignReq, null, null));

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
        assertEquals(EstadoTransaccion.PENDIENTE, resp.estado());
        verify(tokenProvider).invalidarToken();
    }

    @Test
    @DisplayName("FeignException 500 no invalida el token de GestoPago")
    void testFeignException500NoInvalidaToken() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");

        feign.Request feignReq = feign.Request.create(feign.Request.HttpMethod.POST, "http://gestopago/sendTx.do", java.util.Collections.emptyMap(), null, java.nio.charset.StandardCharsets.UTF_8, null);
        when(sendTxClient.sendTxXml(any())).thenThrow(new feign.FeignException.InternalServerError("Internal Server Error", feignReq, null, null));

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
        assertEquals(EstadoTransaccion.PENDIENTE, resp.estado());
        verify(tokenProvider, never()).invalidarToken();
    }

    @Test
    @DisplayName("Consultar con usuario sin clienteId (ej. admin) no expone transacciones ajenas")
    void testConsultarSinClienteId() {
        AuthenticatedUser admin = new AuthenticatedUser(1L, null, "admin@banco.com", "h", "ROLE_ADMIN", java.util.Collections.emptyList(), true);
        when(transaccionRepository.findByIdDocumento("DOC-123456")).thenReturn(Optional.of(transaccionMock));

        assertThrows(ResourceNotFoundException.class, () -> pagoServicioService.consultar(
                new com.proyecto.servicios.model.PagoServicioConsultaRequest("DOC-123456", "9080123456789012"), admin));
    }

    @Test
    @DisplayName("Construir payload con unidad configurada no nula")
    void testPayloadConUnidadConfigurada() throws Exception {
        when(catalogoValidator.validar(101, 5, "CONTRATO-5555")).thenReturn(productoMock);
        when(montoValidator.resolver(any(), any())).thenReturn(new BigDecimal("150.00"));
        when(idempotenciaService.calcularRequestHash(any(), any(), any(), any(), any())).thenReturn("h");
        when(idempotenciaService.validarYObtenerPrevia(any(), any(), any())).thenReturn(Optional.empty());
        when(upcGenerator.generarUpc()).thenReturn("U000000100001");
        when(pagoTxService.reservarFondos(any(), any(), any(), any(), any(), any())).thenReturn(transaccionMock);
        when(properties.unidad()).thenReturn("999");
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(cipher.cifrarJson(any())).thenReturn("cifrado");
        when(sendTxClient.sendTxXml(any())).thenReturn("<RESPONSE/>");

        GestoPagoSendTxResponse respGp = new GestoPagoSendTxResponse();
        when(xmlParser.parseXmlString(any(), any())).thenReturn(respGp);
        when(classifier.clasificarSendTx(any())).thenReturn(AccionTransaccion.CONFIRMAR_EXITO);

        PagoServicioResponse resp = pagoServicioService.pagar(request, authUser);
        assertNotNull(resp);
        verify(properties, atLeastOnce()).unidad();
    }
}

