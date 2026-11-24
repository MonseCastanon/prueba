package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.exception.ExternalServiceException;
import com.proyecto.servicios.service.OtpCorreoService;
import freemarker.template.Configuration;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;

@Slf4j
@Service
public class OtpCorreoServiceImpl implements OtpCorreoService {

    private static final String PLANTILLA = "otp-email.ftlh";
    private static final String ASUNTO = "Tu código de verificación";
    private static final String MENSAJE_ERROR = "No fue posible enviar el código de verificación";
    private static final int ESTADO_BAD_GATEWAY = 502;
    private static final Path ARCHIVO_RESPALDO_LOCAL = Path.of("ultimo-otp.html");
    private static final Path ARCHIVO_ENV = Path.of(".env");

    private final JavaMailSender mailSender;
    private final String remitente;
    private final boolean fallbackLocal;
    private final Configuration freemarker;

    public OtpCorreoServiceImpl(JavaMailSender mailSender, String remitente) {
        this(mailSender, remitente, false);
    }

    @Autowired
    public OtpCorreoServiceImpl(
            JavaMailSender mailSender,
            @Value("${mail.from:no-reply@ecommerce.local}") String remitente,
            @Value("${mail.fallback-local:true}") boolean fallbackLocal) {
        this.mailSender = normalizarSender(mailSender);
        this.remitente = (remitente == null || remitente.isBlank())
                ? "no-reply@ecommerce.local"
                : remitente.trim();
        this.fallbackLocal = fallbackLocal;
        this.freemarker = crearConfiguracion();
    }

    public OtpCorreoServiceImpl(
            JavaMailSender mailSender,
            String remitente,
            boolean fallbackLocal,
            String ignoredRedireccion) {
        this(mailSender, remitente, fallbackLocal);
    }

    @Override
    public void enviarCodigo(String destinatario, String codigo, long minutosVigencia) {
        String html;
        try {
            html = renderizar(codigo, minutosVigencia);
        } catch (IOException | TemplateException e) {
            throw new ExternalServiceException(MENSAJE_ERROR, e, ESTADO_BAD_GATEWAY);
        }

        sincronizarCredencialesDesdeEnv();
        String remitenteEfectivo = resolverRemitente();
        String destinatarioEfectivo = destinatario != null ? destinatario.trim() : "";

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, StandardCharsets.UTF_8.name());
            helper.setFrom(remitenteEfectivo);
            helper.setTo(destinatarioEfectivo);
            helper.setSubject(ASUNTO);
            helper.setText(html, true);
            mailSender.send(mensaje);
            respaldarCorreoLocal(html + "\n<!-- Destinatario: " + destinatarioEfectivo + " | SMTP: ENVIADO_OK -->");
            log.info("Correo OTP enviado exitosamente a {}", destinatarioEfectivo);
        } catch (MessagingException | MailException e) {
            String causa = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
            if (fallbackLocal && respaldarCorreoLocal(
                    html + "\n<!-- Destinatario: " + destinatarioEfectivo
                            + " | Emisor SMTP: " + remitenteEfectivo
                            + " | SMTP_ERROR: " + e.getClass().getSimpleName() + " - " + causa + " -->")) {
                log.warn("Servidor SMTP no disponible para {} ({}: {}). Se utilizó buzón local ultimo-otp.html",
                        remitenteEfectivo, e.getClass().getSimpleName(), causa);
                return;
            }
            throw new ExternalServiceException(MENSAJE_ERROR, e, ESTADO_BAD_GATEWAY);
        }
    }

    private String resolverRemitente() {
        if (mailSender instanceof JavaMailSenderImpl impl
                && impl.getUsername() != null
                && !impl.getUsername().isBlank()) {
            return impl.getUsername().trim();
        }
        return remitente;
    }

    private void sincronizarCredencialesDesdeEnv() {
        if (!(mailSender instanceof JavaMailSenderImpl impl) || !Files.exists(ARCHIVO_ENV)) {
            return;
        }
        try {
            List<String> lineas = Files.readAllLines(ARCHIVO_ENV, StandardCharsets.UTF_8);
            for (String linea : lineas) {
                String limpia = linea.trim();
                if (limpia.startsWith("MAIL_USERNAME=")) {
                    String user = limpia.substring("MAIL_USERNAME=".length()).trim();
                    if (!user.isEmpty()) {
                        impl.setUsername(user);
                    }
                } else if (limpia.startsWith("MAIL_PASSWORD=")) {
                    String pass = limpia.substring("MAIL_PASSWORD=".length()).replace(" ", "").trim();
                    if (!pass.isEmpty()) {
                        impl.setPassword(pass);
                    }
                }
            }
            if (impl.getHost() == null || impl.getHost().isBlank() || "localhost".equalsIgnoreCase(impl.getHost())) {
                impl.setHost("smtp.gmail.com");
                impl.setPort(587);
            }
            Properties props = impl.getJavaMailProperties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
            props.put("mail.smtp.ssl.trust", "*");
            props.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
        } catch (IOException ignored) {
            // Si no se puede leer .env, mantiene la configuración inyectada por Spring
        }
    }

    private static JavaMailSender normalizarSender(JavaMailSender sender) {
        if (sender instanceof JavaMailSenderImpl impl && impl.getPassword() != null) {
            impl.setPassword(impl.getPassword().replace(" ", ""));
        }
        return sender;
    }

    private boolean respaldarCorreoLocal(String html) {
        try {
            Files.writeString(ARCHIVO_RESPALDO_LOCAL, html, StandardCharsets.UTF_8);
            return true;
        } catch (IOException ioEx) {
            log.warn("No se pudo escribir buzón local de respaldo: {}", ioEx.getClass().getSimpleName());
            return false;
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
