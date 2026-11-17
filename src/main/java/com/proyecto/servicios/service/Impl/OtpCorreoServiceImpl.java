package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.exception.ExternalServiceException;
import com.proyecto.servicios.service.OtpCorreoService;
import freemarker.template.Configuration;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
public class OtpCorreoServiceImpl implements OtpCorreoService {

    private static final String PLANTILLA = "otp-email.ftlh";
    private static final String ASUNTO = "Tu código de verificación";
    private static final String MENSAJE_ERROR = "No fue posible enviar el código de verificación";
    private static final int ESTADO_BAD_GATEWAY = 502;

    private final JavaMailSender mailSender;
    private final String remitente;
    private final Configuration freemarker;

    public OtpCorreoServiceImpl(JavaMailSender mailSender,
                                @Value("${mail.from:no-reply@ecommerce.local}") String remitente) {
        this.mailSender = mailSender;
        this.remitente = remitente;
        this.freemarker = crearConfiguracion();
    }

    @Override
    public void enviarCodigo(String destinatario, String codigo, long minutosVigencia) {
        try {
            String html = renderizar(codigo, minutosVigencia);
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, StandardCharsets.UTF_8.name());
            helper.setFrom(remitente);
            helper.setTo(destinatario);
            helper.setSubject(ASUNTO);
            helper.setText(html, true);
            mailSender.send(mensaje);
        } catch (MessagingException | IOException | TemplateException | MailException e) {
            throw new ExternalServiceException(MENSAJE_ERROR, e, ESTADO_BAD_GATEWAY);
        }
    }

    private String renderizar(String codigo, long minutosVigencia) throws IOException, TemplateException {
        StringWriter salida = new StringWriter();
        freemarker.getTemplate(PLANTILLA).process(
                Map.of("codigo", codigo, "minutosVigencia", minutosVigencia), salida);
        return salida.toString();
    }

    private static Configuration crearConfiguracion() {
        Configuration configuracion = new Configuration(Configuration.VERSION_2_3_32);
        configuracion.setClassForTemplateLoading(OtpCorreoServiceImpl.class, "/templates");
        configuracion.setDefaultEncoding(StandardCharsets.UTF_8.name());
        configuracion.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        configuracion.setLogTemplateExceptions(false);
        return configuracion;
    }
}
