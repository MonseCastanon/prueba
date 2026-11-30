package com.proyecto.servicios.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Reloj mutable para pruebas de expiración sin esperas reales.
 */
public class MutableClock extends Clock {

    private Instant instante;

    public MutableClock(Instant inicial) {
        this.instante = inicial;
    }

    public void avanzar(Duration duracion) {
        this.instante = instante.plus(duracion);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return instante;
    }
}
