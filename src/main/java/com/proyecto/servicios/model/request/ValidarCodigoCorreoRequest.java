package com.proyecto.servicios.model.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ValidarCodigoCorreoRequest(
        @NotBlank(message = "El correo electrónico es obligatorio")
        @Email(message = "Formato de correo electrónico inválido")
        @Size(max = 100, message = "El correo no puede exceder 100 caracteres")
        String correo,

        @NotBlank(message = "El código de verificación es obligatorio")
        @Pattern(regexp = "^\\d{6}$", message = "El código debe contener exactamente 6 dígitos numéricos")
        String codigo
) {
}
