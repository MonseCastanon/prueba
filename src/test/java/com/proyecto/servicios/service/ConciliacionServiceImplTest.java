package com.proyecto.servicios.service;

import com.proyecto.servicios.client.GestoPagoSendTxClient;
import com.proyecto.servicios.entity.sf.Transaccion;
import com.proyecto.servicios.enums.AccionTransaccion;
import com.proyecto.servicios.enums.EstadoTransaccion;
import com.proyecto.servicios.model.gestopago.xml.GestoPagoConfirmTxResponse;
import com.proyecto.servicios.repositorys.sf.TransaccionRepository;
import com.proyecto.servicios.service.Impl.ConciliacionServiceImpl;
import com.proyecto.servicios.util.JaxbXmlParserUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConciliacionServiceImplTest {

    @Mock
    private GestoPagoSendTxClient sendTxClient;
    @Mock
    private JaxbXmlParserUtil xmlParser;
    @Mock
    private GestoPagoRespuestaClassifier classifier;
    @Mock
    private PagoTxService pagoTxService;
    @Mock
    private TransaccionRepository transaccionRepository;
    @Mock
    private GestoPagoTokenProvider tokenProvider;

    @InjectMocks
    private ConciliacionServiceImpl conciliacionService;

    private Transaccion transaccionIncierta;

    @BeforeEach
    void setUp() {
        transaccionIncierta = Transaccion.builder()
                .id(UUID.randomUUID())
                .upc("U000000100001")
                .estado(EstadoTransaccion.INCIERTA)
                .payloadCifrado("payloadCifradoBase64")
                .fechaEnvio(OffsetDateTime.now().minusSeconds(100)) // Hace 100 segundos (> 62s y < 24h)
                .intentosConciliacion((short) 0)
                .build();
    }

    @Test
    @DisplayName("Regla PuntoRed confirmTx: Respuesta '06' confirma que el pago SÍ fue aplicado")
    void testConciliacionExitosaCodigo06() {
        when(sendTxClient.confirmTxXml(any())).thenReturn("<RESPONSE><MENSAJE><CODIGO>06</CODIGO></MENSAJE></RESPONSE>");

        GestoPagoConfirmTxResponse resp = new GestoPagoConfirmTxResponse();
        resp.setNumAutorizacion("AUT-CONF-8899");
        resp.setIdTx("TX-CONF-7766");
        GestoPagoConfirmTxResponse.MensajeNode node = new GestoPagoConfirmTxResponse.MensajeNode();
        node.setCodigo("06");
        node.setTexto("La transaccion fue aplicada exitosamente");
        resp.setMensaje(node);

        when(xmlParser.parseXmlString(any(), eq(GestoPagoConfirmTxResponse.class))).thenReturn(resp);
        when(classifier.clasificarConfirmTx(resp)).thenReturn(AccionTransaccion.CONFIRMAR_EXITO);

        conciliacionService.conciliarTransaccion(transaccionIncierta);

        verify(pagoTxService, times(1)).confirmarExitosa(transaccionIncierta.getId(), "AUT-CONF-8899", "TX-CONF-7766", "06");
        verify(pagoTxService, never()).reversarTransaccion(any(), any());
    }

    @Test
    @DisplayName("Regla PuntoRed confirmTx: Respuesta '70' confirma que la transacción NO fue aplicada, reversando el saldo")
    void testConciliacionReversoCodigo70() {
        when(sendTxClient.confirmTxXml(any())).thenReturn("<RESPONSE><MENSAJE><CODIGO>70</CODIGO></MENSAJE></RESPONSE>");

        GestoPagoConfirmTxResponse resp = new GestoPagoConfirmTxResponse();
        GestoPagoConfirmTxResponse.MensajeNode node = new GestoPagoConfirmTxResponse.MensajeNode();
        node.setCodigo("70");
        node.setTexto("La transaccion NO fue aplicada");
        resp.setMensaje(node);

        when(xmlParser.parseXmlString(any(), eq(GestoPagoConfirmTxResponse.class))).thenReturn(resp);
        when(classifier.clasificarConfirmTx(resp)).thenReturn(AccionTransaccion.REVERSAR_SALDO);

        conciliacionService.conciliarTransaccion(transaccionIncierta);

        verify(pagoTxService, times(1)).reversarTransaccion(eq(transaccionIncierta.getId()), contains("NO fue aplicada"));
        verify(pagoTxService, never()).confirmarExitosa(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Regla PuntoRed: No ejecutar confirmTx antes de 62 segundos (evita falsos negativos)")
    void testOmitirSiMenorA62Segundos() {
        transaccionIncierta.setFechaEnvio(OffsetDateTime.now().minusSeconds(30)); // 30s (< 62s)

        conciliacionService.conciliarTransaccion(transaccionIncierta);

        verify(sendTxClient, never()).confirmTxXml(any());
        verify(pagoTxService, never()).confirmarExitosa(any(), any(), any(), any());
        verify(pagoTxService, never()).reversarTransaccion(any(), any());
    }

    @Test
    @DisplayName("Regla PuntoRed: Si excede las 24 horas, pasa a REVISION_MANUAL sin reintentar confirmTx")
    void testExpiracionMayorA24Horas() {
        transaccionIncierta.setFechaEnvio(OffsetDateTime.now().minusHours(25)); // 25h (> 24h)

        conciliacionService.conciliarTransaccion(transaccionIncierta);

        assertEquals(EstadoTransaccion.REVISION_MANUAL, transaccionIncierta.getEstado());
        verify(transaccionRepository, times(1)).save(transaccionIncierta);
        verify(sendTxClient, never()).confirmTxXml(any());
    }

    @Test
    @DisplayName("Timeout o fallo en confirmTx incrementa contador de intentos y reprograma")
    void testFalloComunicacionReprograma() {
        when(sendTxClient.confirmTxXml(any())).thenThrow(new RuntimeException("Timeout en confirmTx"));

        conciliacionService.conciliarTransaccion(transaccionIncierta);

        assertEquals((short) 1, transaccionIncierta.getIntentosConciliacion());
        verify(transaccionRepository, times(1)).save(transaccionIncierta);
        verify(pagoTxService, never()).confirmarExitosa(any(), any(), any(), any());
        verify(pagoTxService, never()).reversarTransaccion(any(), any());
    }

    @Test
    @DisplayName("Transacción nula o sin payload cifrado no se procesa")
    void testTxNulaOSinPayload() {
        conciliacionService.conciliarTransaccion(null);

        Transaccion txSinPayload = Transaccion.builder().id(UUID.randomUUID()).payloadCifrado(null).build();
        conciliacionService.conciliarTransaccion(txSinPayload);

        Transaccion txPayloadVacio = Transaccion.builder().id(UUID.randomUUID()).payloadCifrado("   ").build();
        conciliacionService.conciliarTransaccion(txPayloadVacio);

        verifyNoInteractions(sendTxClient);
        verifyNoInteractions(transaccionRepository);
    }

    @Test
    @DisplayName("Transacción en estado terminal no se procesa")
    void testTxEstadoTerminalOmitida() {
        Transaccion txTerminal = Transaccion.builder()
                .id(UUID.randomUUID())
                .payloadCifrado("cifrado")
                .estado(EstadoTransaccion.EXITOSA)
                .build();

        conciliacionService.conciliarTransaccion(txTerminal);

        verifyNoInteractions(sendTxClient);
        verifyNoInteractions(transaccionRepository);
    }

    @Test
    @DisplayName("Conciliación exitosa y reverso sin nodo de mensaje usan valores por defecto")
    void testConciliacionSinMensajeNode() {
        when(sendTxClient.confirmTxXml(any())).thenReturn("<RESPONSE/>");

        // Caso Exitoso sin mensaje
        GestoPagoConfirmTxResponse respExito = new GestoPagoConfirmTxResponse();
        respExito.setNumAutorizacion("AUTH123");
        respExito.setIdTx("TX123");
        respExito.setMensaje(null);

        when(xmlParser.parseXmlString(any(), eq(GestoPagoConfirmTxResponse.class))).thenReturn(respExito);
        when(classifier.clasificarConfirmTx(respExito)).thenReturn(AccionTransaccion.CONFIRMAR_EXITO);

        conciliacionService.conciliarTransaccion(transaccionIncierta);
        verify(pagoTxService).confirmarExitosa(transaccionIncierta.getId(), "AUTH123", "TX123", "06");

        // Caso Reverso sin mensaje
        GestoPagoConfirmTxResponse respReverso = new GestoPagoConfirmTxResponse();
        respReverso.setMensaje(null);

        when(xmlParser.parseXmlString(any(), eq(GestoPagoConfirmTxResponse.class))).thenReturn(respReverso);
        when(classifier.clasificarConfirmTx(respReverso)).thenReturn(AccionTransaccion.REVERSAR_SALDO);

        conciliacionService.conciliarTransaccion(transaccionIncierta);
        verify(pagoTxService).reversarTransaccion(transaccionIncierta.getId(), "Transacción no aplicada (Código 70)");
    }

    @Test
    @DisplayName("Acción indeterminada y tx con intentos nulos reprograma correctamente")
    void testConciliacionAccionIndeterminadaEIntentosNulos() {
        when(sendTxClient.confirmTxXml(any())).thenReturn("<RESPONSE/>");

        GestoPagoConfirmTxResponse resp = new GestoPagoConfirmTxResponse();
        when(xmlParser.parseXmlString(any(), eq(GestoPagoConfirmTxResponse.class))).thenReturn(resp);
        when(classifier.clasificarConfirmTx(resp)).thenReturn(AccionTransaccion.MARCAR_INCIERTA_PARA_CONCILIACION);

        transaccionIncierta.setIntentosConciliacion(null);
        transaccionIncierta.setFechaEnvio(null); // rama fechaEnvio == null

        conciliacionService.conciliarTransaccion(transaccionIncierta);

        assertEquals((short) 1, transaccionIncierta.getIntentosConciliacion());
        verify(transaccionRepository).save(transaccionIncierta);
    }

    @Test
    @DisplayName("Transacción con estado nulo procede a conciliar")
    void testTxEstadoNuloProcede() {
        when(sendTxClient.confirmTxXml(any())).thenReturn("<RESPONSE/>");
        GestoPagoConfirmTxResponse resp = new GestoPagoConfirmTxResponse();
        when(xmlParser.parseXmlString(any(), eq(GestoPagoConfirmTxResponse.class))).thenReturn(resp);
        when(classifier.clasificarConfirmTx(resp)).thenReturn(AccionTransaccion.MARCAR_INCIERTA_PARA_CONCILIACION);

        transaccionIncierta.setEstado(null);
        conciliacionService.conciliarTransaccion(transaccionIncierta);

        verify(transaccionRepository).save(transaccionIncierta);
    }
}

