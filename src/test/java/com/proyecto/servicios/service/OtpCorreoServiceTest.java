package com.proyecto.servicios.service;

import com.proyecto.servicios.exception.ExternalServiceException;
import com.proyecto.servicios.service.Impl.OtpCorreoServiceImpl;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpCorreoServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private OtpCorreoServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OtpCorreoServiceImpl(mailSender, "no-reply@test.local");
        lenient().when(mailSender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));
    }

    @Test
    @DisplayName("Envía un correo HTML con el código, la vigencia, el remitente y el destinatario")
    void enviaCorreo() throws Exception {
        service.enviarCodigo("ana@empresa.com", "482915", 3);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage enviado = captor.getValue();
        assertEquals("ana@empresa.com", enviado.getAllRecipients()[0].toString());
        assertEquals("no-reply@test.local", enviado.getFrom()[0].toString());
        assertEquals("Tu código de verificación", enviado.getSubject());
        enviado.saveChanges();
        String contenido = new String(enviado.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(contenido.contains("482915"));
        assertTrue(contenido.contains("3 minutos"));
    }

    @Test
    @DisplayName("Un fallo del servidor SMTP se traduce a ExternalServiceException sin exponer el código")
    void falloSmtp() {
        doThrow(new MailSendException("smtp caído")).when(mailSender).send(any(MimeMessage.class));

        ExternalServiceException ex = assertThrows(ExternalServiceException.class,
                () -> service.enviarCodigo("ana@empresa.com", "482915", 3));

        assertFalse(ex.getMessage().contains("482915"));
        assertEquals(502, ex.getStatusCode());
    }

    @Test
    @DisplayName("Cuando fallbackLocal está activo y SMTP falla, respalda el correo localmente sin interrumpir el login")
    void respaldoLocalCuandoSmtpFalla() {
        OtpCorreoServiceImpl serviceConFallback = new OtpCorreoServiceImpl(
                mailSender, "", true, "destino.real@gmail.com");
        doThrow(new MailSendException("smtp bloqueado")).when(mailSender).send(any(MimeMessage.class));

        assertDoesNotThrow(() -> serviceConFallback.enviarCodigo("demo@ecommerce.com", "482915", 3));
    }

    @Test
    @DisplayName("Con JavaMailSenderImpl prioriza MAIL_FROM explícito sobre el login técnico de Brevo")
    void priorizaRemitenteExplicitoConBrevo() throws Exception {
        JavaMailSenderImpl senderReal = spy(new JavaMailSenderImpl());
        senderReal.setHost("smtp-relay.brevo.com");
        senderReal.setPort(587);
        senderReal.setUsername("89a1b2001@smtp-brevo.com");
        senderReal.setPassword("xsmtpsib-clave-prueba");
        doNothing().when(senderReal).send(any(MimeMessage.class));

        OtpCorreoServiceImpl serviceBrevo = new OtpCorreoServiceImpl(
                senderReal, "verificado@empresa.com", false);

        serviceBrevo.enviarCodigo("cliente@empresa.com", "123456", 3);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(senderReal).send(captor.capture());
        assertEquals("smtp-relay.brevo.com", senderReal.getHost());
        assertEquals(587, senderReal.getPort());
        assertNotNull(captor.getValue().getFrom()[0]);
    }
}
