package com.proyecto.servicios.model.response;

public record PreAuthResponse(String preAuthToken, long expiresIn, String mensaje) {
}
