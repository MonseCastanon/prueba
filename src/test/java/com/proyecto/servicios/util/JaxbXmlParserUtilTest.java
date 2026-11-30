package com.proyecto.servicios.util;

import com.proyecto.servicios.exception.ExternalServiceException;
import com.proyecto.servicios.exception.ProviderRejectedException;
import com.proyecto.servicios.model.gestopago.xml.GestoPagoSendTxResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JaxbXmlParserUtilTest {

    private final JaxbXmlParserUtil parser = new JaxbXmlParserUtil();

    @Test
    @DisplayName("Parse XML válido exitoso")
    void testParseXmlValido() {
        String xml = """
                <RESPONSE>
                    <ID_TX>291437188</ID_TX>
                    <NUM_AUTORIZACION>100024988</NUM_AUTORIZACION>
                    <SALDO>157731.83</SALDO>
                    <MENSAJE>
                        <CODIGO>01</CODIGO>
                        <TEXTO>Operacion realizada con exito</TEXTO>
                    </MENSAJE>
                </RESPONSE>
                """;
        GestoPagoSendTxResponse dto = parser.parseXmlString(xml, GestoPagoSendTxResponse.class);

        assertNotNull(dto);
        assertEquals("291437188", dto.getIdTx());
        assertEquals("100024988", dto.getNumAutorizacion());
        assertEquals("01", dto.getMensaje().getCodigo());
    }

    @Test
    @DisplayName("Parse XML con contenido nulo o vacío lanza ExternalServiceException")
    void testParseXmlVacio() {
        assertThrows(ExternalServiceException.class, () -> parser.parseXmlString(null, GestoPagoSendTxResponse.class));
        assertThrows(ExternalServiceException.class, () -> parser.parseXmlString("   ", GestoPagoSendTxResponse.class));
    }

    @Test
    @DisplayName("Parse XML malformado lanza ExternalServiceException")
    void testParseXmlMalformado() {
        assertThrows(ExternalServiceException.class, () -> parser.parseXmlString("<invalido", GestoPagoSendTxResponse.class));
    }

    @Test
    @DisplayName("ProviderRejectedException instancia correctamente con mensaje")
    void testProviderRejectedException() {
        ProviderRejectedException ex = new ProviderRejectedException("Rechazado por proveedor");
        assertEquals("Rechazado por proveedor", ex.getMessage());
    }
}

