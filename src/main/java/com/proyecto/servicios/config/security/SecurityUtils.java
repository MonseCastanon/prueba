package com.proyecto.servicios.config.security;

import com.proyecto.servicios.exception.InvalidCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    /**
     * Identificador del usuario autenticado según el contexto de seguridad.
     *
     * @throws InvalidCredentialsException si no hay un usuario autenticado
     */
    public static Long getAuthenticatedUserId() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof AuthenticatedUser usuario) {
            return usuario.usuarioId();
        }
        throw new InvalidCredentialsException("Usuario no autenticado");
    }
}
