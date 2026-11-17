package com.proyecto.servicios.service;

import com.proyecto.servicios.config.security.JwtTokenProvider;
import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.Usuario;
import com.proyecto.servicios.enums.Plataforma;
import com.proyecto.servicios.exception.InvalidCredentialsException;
import com.proyecto.servicios.exception.OtpInvalidoException;
import com.proyecto.servicios.exception.SesionActivaExistenteException;
import com.proyecto.servicios.model.LoginRequest;
import com.proyecto.servicios.model.request.ForzarCierreSesionRequest;
import com.proyecto.servicios.model.request.ReenvioOtpRequest;
import com.proyecto.servicios.model.request.VerificacionOtpRequest;
import com.proyecto.servicios.model.response.AuthTokenResponse;
import com.proyecto.servicios.model.response.PreAuthResponse;
import com.proyecto.servicios.repositorys.sf.UsuarioRepository;
import com.proyecto.servicios.service.Impl.AuthServiceImpl;
import com.proyecto.servicios.util.HashUtil;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider tokenProvider;
    @Mock
    private SesionService sesionService;
    @Mock
    private DosFactoresService dosFactoresService;
    @Mock
    private Claims claims;

    private AuthServiceImpl authService;
    private Usuario usuario;
    private LoginRequest request;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(usuarioRepository, passwordEncoder, tokenProvider,
                sesionService, dosFactoresService);

        Cliente cliente = Cliente.builder().id(10L).activo(true).build();
        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setCorreo("test@empresa.com");
        usuario.setPasswordHash("hashedPassword");
        usuario.setRol("ROLE_CLIENTE");
        usuario.setActivo(true);
        usuario.setCliente(cliente);

        request = new LoginRequest("TEST@EMPRESA.COM", "PlainPassword123", Plataforma.WEB);
    }

    private void credencialesValidas() {
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("PlainPassword123", "hashedPassword")).thenReturn(true);
    }

    private void preAuthValido(String token) {
        when(tokenProvider.parseClaims(token)).thenReturn(Optional.of(claims));
        when(tokenProvider.esTokenPreAuth(claims)).thenReturn(true);
        when(claims.getSubject()).thenReturn("test@empresa.com");
    }

    // ----------------------------------------------------------------- login

    @Test
    @DisplayName("Login exitoso verifica la sesión, envía el OTP y emite solo un preAuthToken")
    void loginExitoso() {
        credencialesValidas();
        when(tokenProvider.generatePreAuthToken("test@empresa.com", Plataforma.WEB)).thenReturn("pre.auth.token");
        when(tokenProvider.getPreAuthExpirationTime()).thenReturn(300000L);

        PreAuthResponse resp = authService.login(request);

        assertEquals("pre.auth.token", resp.preAuthToken());
        assertEquals(300000L, resp.expiresIn());
        InOrder orden = inOrder(sesionService, dosFactoresService);
        orden.verify(sesionService).verificarSinConflicto(1L);
        orden.verify(dosFactoresService).generarYEnviar(usuario);
        verify(tokenProvider, never()).generateToken(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Login con sesión activa lanza conflicto y no envía OTP ni emite token")
    void loginConSesionActivaGeneraConflicto() {
        credencialesValidas();
        doThrow(new SesionActivaExistenteException(Plataforma.MOBILE, Instant.now()))
                .when(sesionService).verificarSinConflicto(1L);

        assertThrows(SesionActivaExistenteException.class, () -> authService.login(request));

        verifyNoInteractions(dosFactoresService);
        verify(tokenProvider, never()).generatePreAuthToken(any(), any());
    }

    @Test
    @DisplayName("Login falla si el usuario no existe")
    void loginUsuarioNoExiste() {
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));

        verifyNoInteractions(sesionService, dosFactoresService);
    }

    @Test
    @DisplayName("Login falla si el usuario está inactivo")
    void loginUsuarioInactivo() {
        usuario.setActivo(false);
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuario));

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
    }

    @Test
    @DisplayName("Login falla si el cliente asociado está inactivo")
    void loginClienteInactivo() {
        usuario.getCliente().setActivo(false);
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuario));

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
    }

    @Test
    @DisplayName("Login falla si la contraseña no coincide")
    void loginPasswordIncorrecto() {
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("PlainPassword123", "hashedPassword")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));

        verifyNoInteractions(sesionService, dosFactoresService);
    }

    @Test
    @DisplayName("Login de un usuario sin cliente asociado (administrador) es válido")
    void loginSinCliente() {
        usuario.setCliente(null);
        credencialesValidas();
        when(tokenProvider.generatePreAuthToken("test@empresa.com", Plataforma.WEB)).thenReturn("pre");

        assertEquals("pre", authService.login(request).preAuthToken());
    }

    // ------------------------------------------------------- forzar cierre

    @Test
    @DisplayName("Forzar cierre invalida sesiones previas y continúa con el 2FA")
    void forzarCierre() {
        credencialesValidas();
        when(tokenProvider.generatePreAuthToken("test@empresa.com", Plataforma.WEB)).thenReturn("pre.auth.token");

        PreAuthResponse resp = authService.forzarCierreSesion(
                new ForzarCierreSesionRequest("Test@Empresa.com ", "PlainPassword123", Plataforma.WEB));

        assertEquals("pre.auth.token", resp.preAuthToken());
        InOrder orden = inOrder(sesionService, dosFactoresService);
        orden.verify(sesionService).invalidarSesionesPrevias(1L);
        orden.verify(dosFactoresService).generarYEnviar(usuario);
        verify(sesionService, never()).verificarSinConflicto(any());
    }

    @Test
    @DisplayName("Forzar cierre con credenciales inválidas no revoca ninguna sesión")
    void forzarCierreCredencialesInvalidas() {
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("mala", "hashedPassword")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.forzarCierreSesion(
                new ForzarCierreSesionRequest("test@empresa.com", "mala", Plataforma.WEB)));

        verifyNoInteractions(sesionService);
    }

    // ------------------------------------------------------------ validar OTP

    @Test
    @DisplayName("Validar OTP correcto emite el JWT final y registra la sesión con el hash del token")
    void validarOtpExitoso() {
        preAuthValido("pre");
        when(claims.get(JwtTokenProvider.CLAIM_PLATAFORMA, String.class)).thenReturn("MOBILE");
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuario));
        when(tokenProvider.generateToken(eq("test@empresa.com"), eq("ROLE_CLIENTE"), eq(10L), any(UUID.class),
                eq(Plataforma.MOBILE))).thenReturn("jwt.final");
        when(tokenProvider.getExpirationTime()).thenReturn(86400000L);

        AuthTokenResponse resp = authService.validarOtp(
                new VerificacionOtpRequest("pre", "123456"), "10.0.0.1", "Dart/3");

        assertEquals("jwt.final", resp.token());
        assertEquals("Bearer", resp.tokenType());
        assertEquals(86400000L, resp.expiresIn());
        assertEquals("ROLE_CLIENTE", resp.rol());
        assertEquals(10L, resp.clienteId());
        assertEquals(Plataforma.MOBILE, resp.plataforma());

        ArgumentCaptor<UUID> sid = ArgumentCaptor.forClass(UUID.class);
        InOrder orden = inOrder(dosFactoresService, sesionService);
        orden.verify(dosFactoresService).validar(1L, "123456");
        orden.verify(sesionService).registrar(sid.capture(), eq(1L), eq(HashUtil.sha256Hex("jwt.final")),
                eq(Plataforma.MOBILE), eq("Dart/3"), eq("10.0.0.1"));
        verify(tokenProvider).generateToken(any(), any(), any(), eq(sid.getValue()), any());
    }

    @Test
    @DisplayName("Validar OTP con token que no es de preautenticación se rechaza")
    void validarOtpTokenIncorrecto() {
        when(tokenProvider.parseClaims("acceso")).thenReturn(Optional.of(claims));
        when(tokenProvider.esTokenPreAuth(claims)).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.validarOtp(new VerificacionOtpRequest("acceso", "123456"), "ip", "ua"));

        verifyNoInteractions(dosFactoresService, sesionService);
    }

    @Test
    @DisplayName("Validar OTP con preAuthToken expirado o inválido se rechaza")
    void validarOtpTokenExpirado() {
        when(tokenProvider.parseClaims("vencido")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.validarOtp(new VerificacionOtpRequest("vencido", "123456"), "ip", "ua"));
    }

    @Test
    @DisplayName("Validar OTP no emite token si el código es inválido")
    void validarOtpCodigoInvalido() {
        preAuthValido("pre");
        when(claims.get(JwtTokenProvider.CLAIM_PLATAFORMA, String.class)).thenReturn("WEB");
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuario));
        doThrow(new OtpInvalidoException(OtpInvalidoException.Motivo.CODIGO_INVALIDO))
                .when(dosFactoresService).validar(1L, "000000");

        assertThrows(OtpInvalidoException.class,
                () -> authService.validarOtp(new VerificacionOtpRequest("pre", "000000"), "ip", "ua"));

        verify(tokenProvider, never()).generateToken(any(), any(), any(), any(), any());
        verifyNoInteractions(sesionService);
    }

    @Test
    @DisplayName("Validar OTP rechaza si el usuario del token ya no existe")
    void validarOtpUsuarioInexistente() {
        preAuthValido("pre");
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.validarOtp(new VerificacionOtpRequest("pre", "123456"), "ip", "ua"));
    }

    @Test
    @DisplayName("Validar OTP sin cliente asociado emite token con clienteId nulo")
    void validarOtpSinCliente() {
        usuario.setCliente(null);
        usuario.setRol("ROLE_ADMIN");
        preAuthValido("pre");
        when(claims.get(JwtTokenProvider.CLAIM_PLATAFORMA, String.class)).thenReturn("WEB");
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuario));
        when(tokenProvider.generateToken(eq("test@empresa.com"), eq("ROLE_ADMIN"), eq(null), any(UUID.class),
                eq(Plataforma.WEB))).thenReturn("jwt.admin");

        AuthTokenResponse resp = authService.validarOtp(new VerificacionOtpRequest("pre", "123456"), "ip", "ua");

        assertNull(resp.clienteId());
    }

    // --------------------------------------------------------------- reenvío

    @Test
    @DisplayName("Reenviar delega en el servicio 2FA con el usuario del preAuthToken")
    void reenviar() {
        preAuthValido("pre");
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuario));

        authService.reenviarOtp(new ReenvioOtpRequest("pre"));

        verify(dosFactoresService).reenviar(usuario);
    }

    // ---------------------------------------------------------------- logout

    @Test
    @DisplayName("Logout invalida la sesión por el hash del token")
    void logout() {
        authService.logout("Bearer abc.def.ghi");

        verify(sesionService).invalidar(HashUtil.sha256Hex("abc.def.ghi"));
    }

    @Test
    @DisplayName("Logout sin cabecera Bearer se rechaza")
    void logoutSinBearer() {
        assertThrows(InvalidCredentialsException.class, () -> authService.logout(null));
        assertThrows(InvalidCredentialsException.class, () -> authService.logout("Basic xyz"));

        verifyNoInteractions(sesionService);
    }
}
