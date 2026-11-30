package com.proyecto.servicios.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class OtpInvalidoException extends RuntimeException {

    public enum Motivo {
        CODIGO_INVALIDO(HttpStatus.BAD_REQUEST, "El código de verificación es incorrecto"),
        CODIGO_EXPIRADO(HttpStatus.BAD_REQUEST, "El código de verificación ha expirado"),
        INTENTOS_AGOTADOS(HttpStatus.TOO_MANY_REQUESTS, "Se agotaron los intentos de verificación");

        private final HttpStatus estado;
        private final String mensaje;

        Motivo(HttpStatus estado, String mensaje) {
            this.estado = estado;
            this.mensaje = mensaje;
        }
    }

    private final transient Motivo motivo;

    public OtpInvalidoException(Motivo motivo) {
        super(motivo.mensaje);
        this.motivo = motivo;
    }

    public HttpStatus getEstado() {
        return motivo.estado;
    }

    public String getCodigo() {
        return motivo.name();
    }
}
