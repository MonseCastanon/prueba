package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.enums.EstadoTransaccion;
import com.proyecto.servicios.model.PagoServicioResponse;
import com.proyecto.servicios.service.ComprobantePagoCorreoService;
import freemarker.template.Configuration;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.StringWriter;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@SuppressWarnings({"java:S120", "squid:S120"})
public class ComprobantePagoCorreoServiceImpl implements ComprobantePagoCorreoService {

    private static final String PLANTILLA = "comprobante-pago-email.ftlh";
    private static final String ASUNTO_EXITOSO = "Comprobante de pago confirmado";
    private static final String ASUNTO_EN_PROCESO = "Comprobante de pago en proceso";
    private static final String NOMBRE_REMITENTE = "Comprobantes Ecommerce";
    private static final Path ARCHIVO_RESPALDO = Path.of("ultimo-comprobante.html");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.of("America/Mexico_City"));

    private final OtpCorreoServiceImpl correoTransporte;
    private final Configuration freemarker;

    public ComprobantePagoCorreoServiceImpl(OtpCorreoServiceImpl correoTransporte) {
        this.correoTransporte = correoTransporte;
        this.freemarker = crearConfiguracion();
    }

    @Override
    public void enviarComprobante(String destinatario, PagoServicioResponse comprobante, String producto, String servicio, String leyenda) {
        if (destinatario == null || destinatario.isBlank() || comprobante == null) {
            log.warn("No se envió comprobante de pago por correo: destinatario o comprobante nulo");
            return;
        }

        boolean esExitoso = comprobante.estado() == EstadoTransaccion.EXITOSA;
        String asunto = esExitoso ? ASUNTO_EXITOSO : ASUNTO_EN_PROCESO;
        String leyendaResuelta = (leyenda != null && !leyenda.isBlank()) ? leyenda : comprobante.legend();

        try {
            String html = renderizar(comprobante, producto, servicio, leyendaResuelta, esExitoso);
            correoTransporte.enviarCorreoHtml(
                    destinatario.trim(),
                    asunto,
                    html,
                    NOMBRE_REMITENTE,
                    ARCHIVO_RESPALDO
            );
        } catch (Exception ex) {
            log.warn("No se pudo enviar el comprobante {} al correo {}: {}",
                    comprobante.idDocumento(), destinatario, ex.getMessage());
        }
    }

    private String renderizar(PagoServicioResponse comprobante, String producto, String servicio, String leyenda, boolean esExitoso)
            throws IOException, TemplateException {
        Map<String, Object> modelo = new HashMap<>();
        modelo.put("colorEncabezado", esExitoso ? "#0b4f6c" : "#b45309");
        modelo.put("tituloEstado", esExitoso ? "Pago Realizado con Éxito" : "Pago en Proceso");
        modelo.put("etiquetaEstado", esExitoso ? "EXITOSA" : "EN PROCESO");
        modelo.put("descripcionEstado", esExitoso
                ? "Tu operación ha sido confirmada correctamente. A continuación encontrarás el detalle de tu comprobante:"
                : "Hemos registrado tu solicitud de pago y se encuentra marcada como EN PROCESO. A continuación encontrarás el detalle de tu comprobante:");
        modelo.put("monto", comprobante.monto() != null
                ? comprobante.monto().setScale(2, RoundingMode.HALF_UP).toPlainString()
                : "0.00");
        modelo.put("producto", valorONoDisponible(producto, "Producto #" + comprobante.idProducto()));
        modelo.put("servicio", valorONoDisponible(servicio, "Servicio #" + comprobante.idServicio()));
        modelo.put("referencia", valorONoDisponible(comprobante.referencia(), "—"));
        modelo.put("numeroCuenta", valorONoDisponible(comprobante.numeroCuenta(), "—"));
        modelo.put("numAutorizacion", valorONoDisponible(comprobante.numAutorizacion(), esExitoso ? "N/A" : "En proceso"));
        modelo.put("idDocumento", valorONoDisponible(comprobante.idDocumento(), "—"));
        modelo.put("upc", valorONoDisponible(comprobante.upc(), "—"));
        modelo.put("fecha", comprobante.fecha() != null ? FORMATO_FECHA.format(comprobante.fecha()) : "—");
        modelo.put("leyenda", valorONoDisponible(leyenda, ""));

        StringWriter salida = new StringWriter();
        freemarker.getTemplate(PLANTILLA).process(modelo, salida);
        return salida.toString();
    }

    private static String valorONoDisponible(String valor, String fallback) {
        return (valor != null && !valor.isBlank()) ? valor.trim() : fallback;
    }

    private static Configuration crearConfiguracion() {
        Configuration configuracion = new Configuration(Configuration.VERSION_2_3_32);
        configuracion.setClassForTemplateLoading(ComprobantePagoCorreoServiceImpl.class, "/templates");
        configuracion.setDefaultEncoding(StandardCharsets.UTF_8.name());
        configuracion.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        configuracion.setLogTemplateExceptions(false);
        return configuracion;
    }
}
