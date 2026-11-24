package com.proyecto.servicios.model.response;

import com.proyecto.servicios.enums.Plataforma;

public record AuthTokenResponse(
        String token,
        String tokenType,
        long expiresIn,
        String correo,
        String rol,
        Long clienteId,
        Plataforma plataforma,
        String nombre,
        String apellidoPaterno
) {
    public AuthTokenResponse(
            String token,
            String tokenType,
            long expiresIn,
            String correo,
            String rol,
            Long clienteId,
            Plataforma plataforma
    ) {
        this(token, tokenType, expiresIn, correo, rol, clienteId, plataforma, null, null);
    }
}
