package com.proyecto.servicios.service;

import com.proyecto.servicios.enums.EstadoTransaccion;
import com.proyecto.servicios.model.PagoServicioResponse;
import com.proyecto.servicios.service.Impl.ComprobantePagoCorreoServiceImpl;
import com.proyecto.servicios.service.Impl.OtpCorreoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComprobantePagoCorreoServiceTest {

    @Mock
    private OtpCorreoServiceImpl correoTransporte;

    private ComprobantePagoCorreoServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ComprobantePagoCorreoServiceImpl(correoTransporte);
    }

    @Test
    @DisplayName("Renderiza la plantilla HTML del comprobante de pago y la envía al correo del cliente")
    void enviaComprobanteHtml() {
        PagoServicioResponse resp = PagoServicioResponse.builder()
                .idTransaccion(UUID.randomUUID())
                .idDocumento("DOC-20261201-ABCD1234")
                .upc("U000000100001")
                .numeroCuenta("****2384")
                .idProducto(101)
                .idServicio(1)
                .referencia("******5678")
                .monto(new BigDecimal("150.00"))
                .estado(EstadoTransaccion.EXITOSA)
                .mensaje("Operación realizada con éxito")
                .numAutorizacion("AUTH-789")
                .fecha(OffsetDateTime.now())
                .legend("Aplica en todo México con vigencia de 30 días")
                .build();

        service.enviarComprobante("cliente@correo.com", resp, "Recarga Telcel $150", "Telefonía");

        ArgumentCaptor<String> htmlCaptor = ArgumentCaptor.forClass(String.class);
        verify(correoTransporte).enviarCorreoHtml(
                eq("cliente@correo.com"),
                eq("Comprobante de pago confirmado"),
                htmlCaptor.capture(),
                eq("Comprobantes Ecommerce"),
                any(Path.class)
        );
        String html = htmlCaptor.getValue();
        assertTrue(html.contains("DOC-20261201-ABCD1234"));
        assertTrue(html.contains("AUTH-789"));
        assertTrue(html.contains("150.00"));
        assertTrue(html.contains("Recarga Telcel $150"));
        assertTrue(html.contains("EXITOSA"));
        assertTrue(html.contains("Leyenda del producto"));
        assertTrue(html.contains("Aplica en todo México con vigencia de 30 días"));
    }

    @Test
    @DisplayName("Envía comprobante marcado como EN PROCESO cuando el pago no se concreta o queda pendiente/reversado")
    void enviaComprobanteEnProceso() {
        PagoServicioResponse resp = PagoServicioResponse.builder()
                .idTransaccion(UUID.randomUUID())
                .idDocumento("DOC-20261201-PROC0001")
                .upc("U000000100002")
                .numeroCuenta("****2384")
                .idProducto(101)
                .idServicio(1)
                .referencia("******5678")
                .monto(new BigDecimal("100.00"))
                .estado(EstadoTransaccion.REVERSADA)
                .mensaje("No se concretó el cargo")
                .fecha(OffsetDateTime.now())
                .build();

        service.enviarComprobante("cliente@correo.com", resp, "Recarga Telcel $100", "Telefonía", "Sujeto a confirmación del proveedor");

        ArgumentCaptor<String> htmlCaptor = ArgumentCaptor.forClass(String.class);
        verify(correoTransporte).enviarCorreoHtml(
                eq("cliente@correo.com"),
                eq("Comprobante de pago en proceso"),
                htmlCaptor.capture(),
                eq("Comprobantes Ecommerce"),
                any(Path.class)
        );
        String html = htmlCaptor.getValue();
        assertTrue(html.contains("Pago en Proceso"));
        assertTrue(html.contains("EN PROCESO"));
        assertTrue(html.contains("DOC-20261201-PROC0001"));
        assertTrue(html.contains("Sujeto a confirmación del proveedor"));
    }

    @Test
    @DisplayName("Omite envío si destinatario o comprobante es nulo y tolera fallos del transporte sin interrumpir el pago")
    void omiteNulosYToleraFallo() {
        service.enviarComprobante("   ", null, null, null);
        verifyNoInteractions(correoTransporte);

        PagoServicioResponse resp = PagoServicioResponse.builder()
                .idDocumento("DOC-20261201-FAIL0001")
                .idProducto(10)
                .idServicio(2)
                .build();
        doThrow(new RuntimeException("Brevo caído")).when(correoTransporte)
                .enviarCorreoHtml(anyString(), anyString(), anyString(), anyString(), any(Path.class));

        assertDoesNotThrow(() -> service.enviarComprobante("cliente@correo.com", resp, null, null));
    }
}
