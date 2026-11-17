package com.proyecto.servicios.exception;

import com.proyecto.servicios.enums.Plataforma;
import lombok.Getter;

import java.time.Instant;

@Getter
public class SesionActivaExistenteException extends RuntimeException {

    private final transient Plataforma plataforma;
    private final transient Instant fecha;

    public SesionActivaExistenteException(Plataforma plataforma, Instant fecha) {
        super("Ya existe una sesión activa en la plataforma " + plataforma);
        this.plataforma = plataforma;
        this.fecha = fecha;
    }
}
