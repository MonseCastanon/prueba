package com.proyecto.servicios.model.response;

import com.proyecto.servicios.enums.Plataforma;

public record AuthTokenResponse(
        String token,
        String tokenType,
        long expiresIn,
        String correo,
        String rol,
        Long clienteId,
        Plataforma plataforma
) {
}
