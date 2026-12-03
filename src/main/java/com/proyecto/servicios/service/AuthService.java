package com.proyecto.servicios.service;

import com.proyecto.servicios.model.LoginRequest;
import com.proyecto.servicios.model.request.ForzarCierreSesionRequest;
import com.proyecto.servicios.model.request.ReenvioOtpRequest;
import com.proyecto.servicios.model.request.VerificacionOtpRequest;
import com.proyecto.servicios.model.response.AuthTokenResponse;
import com.proyecto.servicios.model.response.PreAuthResponse;

public interface AuthService {

    /**
     * Valida credenciales y sesión única; emite un preAuthToken y envía el OTP por correo.
     *
     * @throws com.proyecto.servicios.exception.SesionActivaExistenteException si ya existe una sesión activa (HTTP 409)
     */
    PreAuthResponse login(LoginRequest request);

    /**
     * Valida credenciales, revoca las sesiones previas y continúa con el segundo factor.
     */
    PreAuthResponse forzarCierreSesion(ForzarCierreSesionRequest request);

    /**
     * Valida el OTP y emite el JWT definitivo registrando la sesión activa.
     */
    AuthTokenResponse validarOtp(VerificacionOtpRequest request, String ipOrigen, String dispositivoInfo);

    void reenviarOtp(ReenvioOtpRequest request);

    void logout(String authorizationHeader);

    void enviarCodigoVerificacionRegistro(String correo);

    void validarCodigoVerificacionRegistro(String correo, String codigo);
}
