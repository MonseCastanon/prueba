package com.proyecto.servicios.model.request;

import jakarta.validation.constraints.NotBlank;

public record ReenvioOtpRequest(
        @NotBlank(message = "El token de preautenticación es obligatorio")
        String preAuthToken
) {
}
