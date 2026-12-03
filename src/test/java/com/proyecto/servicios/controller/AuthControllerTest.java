package com.proyecto.servicios.controller;

import com.proyecto.servicios.enums.Plataforma;
import com.proyecto.servicios.exception.GlobalExceptionHandler;
import com.proyecto.servicios.exception.OtpInvalidoException;
import com.proyecto.servicios.exception.SesionActivaExistenteException;
import com.proyecto.servicios.exception.TooManyRequestsException;
import com.proyecto.servicios.model.LoginRequest;
import com.proyecto.servicios.model.request.ForzarCierreSesionRequest;
import com.proyecto.servicios.model.request.ReenvioOtpRequest;
import com.proyecto.servicios.model.request.VerificacionOtpRequest;
import com.proyecto.servicios.model.response.AuthTokenResponse;
import com.proyecto.servicios.model.response.PreAuthResponse;
import com.proyecto.servicios.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
                .build();
    }

    private static final String LOGIN_JSON = "{\"correo\":\"ana@empresa.com\",\"password\":\"Secreta123\",\"plataforma\":\"WEB\"}";

    @Test
    @DisplayName("POST /auth/login devuelve 200 con el preAuthToken")
    void loginOk() throws Exception {
        when(authService.login(any(LoginRequest.class))).thenReturn(new PreAuthResponse("pre.token", 300000L, "ok"));

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preAuthToken").value("pre.token"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    @DisplayName("POST /auth/login con sesión activa devuelve 409 con plataforma, fecha y mensaje")
    void loginConflicto() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new SesionActivaExistenteException(Plataforma.MOBILE, Instant.parse("2026-01-01T10:00:00Z")));

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.plataforma").value("MOBILE"))
                .andExpect(jsonPath("$.fecha").exists())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    @DisplayName("POST /auth/login sin plataforma devuelve 400 de validación")
    void loginSinPlataforma() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"ana@empresa.com\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("POST /auth/forzar-cierre-sesion devuelve 200 con un nuevo preAuthToken")
    void forzarCierre() throws Exception {
        when(authService.forzarCierreSesion(any(ForzarCierreSesionRequest.class)))
                .thenReturn(new PreAuthResponse("pre2", 300000L, "ok"));

        mockMvc.perform(post("/auth/forzar-cierre-sesion").contentType(MediaType.APPLICATION_JSON).content(LOGIN_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preAuthToken").value("pre2"));
    }

    @Test
    @DisplayName("POST /auth/2fa/validar devuelve el JWT final")
    void validarOk() throws Exception {
        when(authService.validarOtp(any(VerificacionOtpRequest.class), any(), any())).thenReturn(
                new AuthTokenResponse("jwt.final", "Bearer", 1000L, "ana@empresa.com", "ROLE_CLIENTE", 1L, Plataforma.WEB));

        mockMvc.perform(post("/auth/2fa/validar").contentType(MediaType.APPLICATION_JSON)
                        .header("User-Agent", "JUnit")
                        .content("{\"preAuthToken\":\"pre\",\"codigo\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt.final"));

        verify(authService).validarOtp(any(), any(), eq("JUnit"));
    }

    @Test
    @DisplayName("POST /auth/2fa/validar con código mal formado devuelve 400 sin invocar el servicio")
    void validarCodigoMalFormado() throws Exception {
        mockMvc.perform(post("/auth/2fa/validar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preAuthToken\":\"pre\",\"codigo\":\"12ab\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("OTP expirado devuelve 400 con el código CODIGO_EXPIRADO")
    void otpExpirado() throws Exception {
        when(authService.validarOtp(any(), any(), any()))
                .thenThrow(new OtpInvalidoException(OtpInvalidoException.Motivo.CODIGO_EXPIRADO));

        mockMvc.perform(post("/auth/2fa/validar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preAuthToken\":\"pre\",\"codigo\":\"123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.codigo").value("CODIGO_EXPIRADO"));
    }

    @Test
    @DisplayName("OTP con intentos agotados devuelve 429 INTENTOS_AGOTADOS")
    void otpAgotado() throws Exception {
        when(authService.validarOtp(any(), any(), any()))
                .thenThrow(new OtpInvalidoException(OtpInvalidoException.Motivo.INTENTOS_AGOTADOS));

        mockMvc.perform(post("/auth/2fa/validar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preAuthToken\":\"pre\",\"codigo\":\"123456\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detalles.codigo").value("INTENTOS_AGOTADOS"));
    }

    @Test
    @DisplayName("POST /auth/2fa/reenviar devuelve 204 y respeta el bloqueo de 60 s con 429")
    void reenviar() throws Exception {
        mockMvc.perform(post("/auth/2fa/reenviar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preAuthToken\":\"pre\"}"))
                .andExpect(status().isNoContent());

        doThrow(new TooManyRequestsException("espere")).when(authService).reenviarOtp(any(ReenvioOtpRequest.class));

        mockMvc.perform(post("/auth/2fa/reenviar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preAuthToken\":\"pre\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("POST /auth/logout delega la cabecera Authorization y devuelve 204")
    void logout() throws Exception {
        mockMvc.perform(post("/auth/logout").header("Authorization", "Bearer tok"))
                .andExpect(status().isNoContent());

        verify(authService).logout("Bearer tok");
    }
}
