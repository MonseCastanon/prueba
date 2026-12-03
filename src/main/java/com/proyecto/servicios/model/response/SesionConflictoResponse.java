package com.proyecto.servicios.model.response;

import com.proyecto.servicios.enums.Plataforma;

import java.time.Instant;

public record SesionConflictoResponse(Plataforma plataforma, Instant fecha, String mensaje) {
}
