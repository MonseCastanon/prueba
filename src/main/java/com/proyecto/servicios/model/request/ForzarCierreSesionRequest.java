package com.proyecto.servicios.model.request;

import com.proyecto.servicios.enums.Plataforma;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ForzarCierreSesionRequest(
        @NotBlank(message = "El correo electrónico es obligatorio")
        @Email(message = "Formato de correo electrónico inválido")
        String correo,

        @NotBlank(message = "La contraseña es obligatoria")
        String password,

        @NotNull(message = "La plataforma es obligatoria (WEB o MOBILE)")
        Plataforma plataforma
) {
}
