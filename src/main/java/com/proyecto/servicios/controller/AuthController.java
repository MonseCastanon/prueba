package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.LoginRequest;
import com.proyecto.servicios.model.request.ForzarCierreSesionRequest;
import com.proyecto.servicios.model.request.ReenvioOtpRequest;
import com.proyecto.servicios.model.request.VerificacionOtpRequest;
import com.proyecto.servicios.model.response.AuthTokenResponse;
import com.proyecto.servicios.model.response.PreAuthResponse;
import com.proyecto.servicios.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión con 2FA, sesión única y generación de tokens JWT")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Validar credenciales y enviar OTP; devuelve preAuthToken (409 si hay sesión activa)")
    public ResponseEntity<PreAuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/forzar-cierre-sesion")
    @Operation(summary = "Cerrar la sesión activa en otro dispositivo y continuar con el 2FA")
    public ResponseEntity<PreAuthResponse> forzarCierreSesion(@Valid @RequestBody ForzarCierreSesionRequest request) {
        return ResponseEntity.ok(authService.forzarCierreSesion(request));
    }

    @PostMapping("/2fa/validar")
    @Operation(summary = "Validar el OTP y emitir el JWT definitivo")
    public ResponseEntity<AuthTokenResponse> validarOtp(@Valid @RequestBody VerificacionOtpRequest request,
                                                        HttpServletRequest http) {
        return ResponseEntity.ok(authService.validarOtp(
                request, http.getRemoteAddr(), http.getHeader(HttpHeaders.USER_AGENT)));
    }

    @PostMapping("/2fa/reenviar")
    @Operation(summary = "Reenviar el OTP (bloqueo temporal de 60 segundos)")
    public ResponseEntity<Void> reenviarOtp(@Valid @RequestBody ReenvioOtpRequest request) {
        authService.reenviarOtp(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar la sesión actual")
    public ResponseEntity<Void> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        authService.logout(authorization);
        return ResponseEntity.noContent().build();
    }
}
