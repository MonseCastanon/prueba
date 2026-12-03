package com.proyecto.servicios.service;

/**
 * Envío del correo con el código OTP. El código nunca se registra en logs.
 */
public interface OtpCorreoService {

    void enviarCodigo(String destinatario, String codigo, long minutosVigencia);
}
