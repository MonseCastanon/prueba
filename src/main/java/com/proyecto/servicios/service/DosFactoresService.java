package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.sf.Usuario;

public interface DosFactoresService {

    /**
     * Genera un nuevo OTP (invalidando los pendientes) y lo envía por correo.
     */
    void generarYEnviar(Usuario usuario);

    /**
     * Igual que {@link #generarYEnviar(Usuario)} pero respetando 60 s entre envíos.
     *
     * @throws com.proyecto.servicios.exception.TooManyRequestsException si se solicita antes del bloqueo temporal
     */
    void reenviar(Usuario usuario);

    /**
     * Valida el OTP vigente del usuario y lo consume.
     *
     * @throws com.proyecto.servicios.exception.OtpInvalidoException si es inválido, expirado o agotó sus intentos
     */
    void validar(Long usuarioId, String codigo);

    /**
     * Genera y envía un código OTP de 6 dígitos para verificar que un correo electrónico exista durante el registro.
     */
    void enviarCodigoVerificacionCorreo(String correo);

    /**
     * Valida el código OTP de 6 dígitos enviado al correo electrónico durante el registro.
     */
    void validarCodigoVerificacionCorreo(String correo, String codigo);
}
