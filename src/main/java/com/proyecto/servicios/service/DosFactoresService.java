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
}
