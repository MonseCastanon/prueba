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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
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

    private static final String REMITENTE_DEFAULT = "no-reply@ecommerce.local";
    private static final String SMTP_HOST_BREVO = "smtp-relay.brevo.com";
    private static final int SMTP_PORT_BREVO = 587;
    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";
    private static final String PREFIJO_API_KEY_BREVO = "xkeysib-";

    private final JavaMailSender mailSender;
    private String remitente;
    private String brevoApiKey;
    private final boolean fallbackLocal;
    private final Configuration freemarker;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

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
                ? REMITENTE_DEFAULT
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

        enviarCorreoHtml(destinatario, ASUNTO, html, "Verificación Ecommerce", ARCHIVO_RESPALDO_LOCAL);
    }

    public void enviarCorreoHtml(
            String destinatario,
            String asunto,
            String html,
            String nombreRemitente,
            Path archivoRespaldo) {
        sincronizarCredencialesDesdeEnv();
        String remitenteEfectivo = resolverRemitente();
        String destinatarioEfectivo = destinatario != null ? destinatario.trim() : "";
        String apiKey = resolverBrevoApiKey();

        if (apiKey != null) {
            enviarPorBrevoApi(apiKey, remitenteEfectivo, nombreRemitente, destinatarioEfectivo, asunto, html, archivoRespaldo);
            return;
        }

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, StandardCharsets.UTF_8.name());
            helper.setFrom(remitenteEfectivo);
            helper.setTo(destinatarioEfectivo);
            helper.setSubject(asunto);
            helper.setText(html, true);
            mailSender.send(mensaje);
            respaldarCorreoLocal(archivoRespaldo, html + "\n<!-- Destinatario: " + destinatarioEfectivo + " | SMTP: ENVIADO_OK -->");
            log.info("Correo '{}' enviado exitosamente a {}", asunto, destinatarioEfectivo);
        } catch (MessagingException | MailException e) {
            String causa = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
            manejarFalloEnvio(archivoRespaldo, html, destinatarioEfectivo, remitenteEfectivo, e.getClass().getSimpleName(), causa, e);
        }
    }

    private void enviarPorBrevoApi(
            String apiKey,
            String remitenteEfectivo,
            String nombreRemitente,
            String destinatarioEfectivo,
            String asunto,
            String html,
            Path archivoRespaldo) {
        try {
            String payload = construirPayloadBrevo(remitenteEfectivo, nombreRemitente, destinatarioEfectivo, asunto, html);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BREVO_API_URL))
                    .timeout(Duration.ofSeconds(10))
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                respaldarCorreoLocal(archivoRespaldo, html + "\n<!-- Destinatario: " + destinatarioEfectivo + " | BREVO_API: ENVIADO_OK -->");
                log.info("Correo '{}' enviado exitosamente vía Brevo API a {}", asunto, destinatarioEfectivo);
                return;
            }
            String detalle = "HTTP " + response.statusCode() + " - " + response.body();
            manejarFalloEnvio(archivoRespaldo, html, destinatarioEfectivo, remitenteEfectivo, "BrevoApiError", detalle,
                    new ExternalServiceException(MENSAJE_ERROR, ESTADO_BAD_GATEWAY));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            manejarFalloEnvio(archivoRespaldo, html, destinatarioEfectivo, remitenteEfectivo, e.getClass().getSimpleName(), e.getMessage(), e);
        } catch (IOException e) {
            manejarFalloEnvio(archivoRespaldo, html, destinatarioEfectivo, remitenteEfectivo, e.getClass().getSimpleName(), e.getMessage(), e);
        }
    }

    private void manejarFalloEnvio(Path archivoRespaldo, String html, String destinatarioEfectivo, String remitenteEfectivo,
                                   String tipoError, String causa, Throwable origen) {
        if (fallbackLocal && respaldarCorreoLocal(archivoRespaldo,
                html + "\n<!-- Destinatario: " + destinatarioEfectivo
                        + " | Emisor: " + remitenteEfectivo
                        + " | ERROR: " + tipoError + " - " + causa + " -->")) {
            log.warn("Servicio de correo Brevo no disponible para {} ({}: {}). Se utilizó buzón local {}",
                    remitenteEfectivo, tipoError, causa, archivoRespaldo);
            return;
        }
        if (origen instanceof ExternalServiceException ext) {
            throw ext;
        }
        throw new ExternalServiceException(MENSAJE_ERROR, origen, ESTADO_BAD_GATEWAY);
    }

    private static String construirPayloadBrevo(String from, String senderName, String to, String asunto, String html) {
        String nombreSeguro = (senderName == null || senderName.isBlank()) ? "Verificación Ecommerce" : senderName;
        return "{"
                + "\"sender\":{\"name\":\"" + escaparJson(nombreSeguro) + "\",\"email\":\"" + escaparJson(from) + "\"},"
                + "\"to\":[{\"email\":\"" + escaparJson(to) + "\"}],"
                + "\"subject\":\"" + escaparJson(asunto) + "\","
                + "\"htmlContent\":\"" + escaparJson(html) + "\""
                + "}";
    }

    private static String escaparJson(String texto) {
        if (texto == null) {
            return "";
        }
        return texto
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    private String resolverBrevoApiKey() {
        if (brevoApiKey != null && !brevoApiKey.isBlank()) {
            return brevoApiKey.trim();
        }
        if (mailSender instanceof JavaMailSenderImpl impl
                && impl.getPassword() != null
                && impl.getPassword().trim().startsWith(PREFIJO_API_KEY_BREVO)) {
            return impl.getPassword().trim();
        }
        return null;
    }

    private String resolverRemitente() {
        if (remitente != null && !remitente.isBlank() && !REMITENTE_DEFAULT.equalsIgnoreCase(remitente)) {
            return remitente.trim();
        }
        if (mailSender instanceof JavaMailSenderImpl impl
                && impl.getUsername() != null
                && !impl.getUsername().isBlank()) {
            return impl.getUsername().trim();
        }
        return remitente != null && !remitente.isBlank() ? remitente.trim() : REMITENTE_DEFAULT;
    }

    private void sincronizarCredencialesDesdeEnv() {
        if (!(mailSender instanceof JavaMailSenderImpl impl) || !Files.exists(ARCHIVO_ENV)) {
            return;
        }
        try {
            List<String> lineas = Files.readAllLines(ARCHIVO_ENV, StandardCharsets.UTF_8);
            for (String linea : lineas) {
                aplicarVariableEnv(impl, linea.trim());
            }
            if (impl.getHost() == null || impl.getHost().isBlank()
                    || "localhost".equalsIgnoreCase(impl.getHost())
                    || "smtp.gmail.com".equalsIgnoreCase(impl.getHost())) {
                impl.setHost(SMTP_HOST_BREVO);
                if (impl.getPort() <= 0) {
                    impl.setPort(SMTP_PORT_BREVO);
                }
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

    private void aplicarVariableEnv(JavaMailSenderImpl impl, String limpia) {
        if (limpia.startsWith("MAIL_HOST=")) {
            String host = limpia.substring("MAIL_HOST=".length()).trim();
            if (!host.isEmpty()) {
                impl.setHost(host);
            }
        } else if (limpia.startsWith("MAIL_PORT=")) {
            String portStr = limpia.substring("MAIL_PORT=".length()).trim();
            try {
                impl.setPort(Integer.parseInt(portStr));
            } catch (NumberFormatException ignored) {
                // Mantiene el puerto actual si no es numérico
            }
        } else if (limpia.startsWith("MAIL_USERNAME=")) {
            String user = limpia.substring("MAIL_USERNAME=".length()).trim();
            if (!user.isEmpty()) {
                impl.setUsername(user);
            }
        } else if (limpia.startsWith("MAIL_PASSWORD=")) {
            String pass = limpia.substring("MAIL_PASSWORD=".length()).replace(" ", "").trim();
            if (!pass.isEmpty()) {
                if (impl.getPassword() == null || impl.getPassword().isBlank()) {
                    impl.setPassword(pass);
                }
                if (pass.startsWith(PREFIJO_API_KEY_BREVO)
                        && (impl.getPassword() == null || impl.getPassword().isBlank()
                        || impl.getPassword().startsWith(PREFIJO_API_KEY_BREVO))) {
                    this.brevoApiKey = pass;
                }
            }
        } else if (limpia.startsWith("BREVO_API_KEY=")) {
            String key = limpia.substring("BREVO_API_KEY=".length()).replace(" ", "").trim();
            if (!key.isEmpty()) {
                this.brevoApiKey = key;
            }
        } else if (limpia.startsWith("MAIL_FROM=")) {
            String from = limpia.substring("MAIL_FROM=".length()).trim();
            if (!from.isEmpty()) {
                this.remitente = from;
            }
        }
    }

    private static JavaMailSender normalizarSender(JavaMailSender sender) {
        if (sender instanceof JavaMailSenderImpl impl && impl.getPassword() != null) {
            impl.setPassword(impl.getPassword().replace(" ", ""));
        }
        return sender;
    }

    private boolean respaldarCorreoLocal(Path archivoRespaldo, String html) {
        try {
            Path destino = archivoRespaldo != null ? archivoRespaldo : ARCHIVO_RESPALDO_LOCAL;
            Files.writeString(destino, html, StandardCharsets.UTF_8);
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
