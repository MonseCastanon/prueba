package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.config.security.JwtTokenProvider;
import com.proyecto.servicios.entity.sf.Usuario;
import com.proyecto.servicios.enums.Plataforma;
import com.proyecto.servicios.exception.InvalidCredentialsException;
import com.proyecto.servicios.exception.OtpInvalidoException;
import com.proyecto.servicios.model.LoginRequest;
import com.proyecto.servicios.model.request.ForzarCierreSesionRequest;
import com.proyecto.servicios.model.request.ReenvioOtpRequest;
import com.proyecto.servicios.model.request.VerificacionOtpRequest;
import com.proyecto.servicios.model.response.AuthTokenResponse;
import com.proyecto.servicios.model.response.PreAuthResponse;
import com.proyecto.servicios.repositorys.sf.UsuarioRepository;
import com.proyecto.servicios.service.AuthService;
import com.proyecto.servicios.service.DosFactoresService;
import com.proyecto.servicios.service.SesionService;
import com.proyecto.servicios.util.HashUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    private static final String BEARER = "Bearer ";
    private static final String MENSAJE_OTP_ENVIADO = "Se envió un código de verificación a su correo electrónico";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final SesionService sesionService;
    private final DosFactoresService dosFactoresService;

    public AuthServiceImpl(UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder,
                           JwtTokenProvider tokenProvider,
                           SesionService sesionService,
                           DosFactoresService dosFactoresService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.sesionService = sesionService;
        this.dosFactoresService = dosFactoresService;
    }

    @Override
    @Transactional
    public PreAuthResponse login(LoginRequest request) {
        Usuario usuario = autenticar(request.getCorreo(), request.getPassword());
        sesionService.verificarSinConflicto(usuario.getId());
        return iniciarSegundoFactor(usuario, request.getPlataforma());
    }

    @Override
    @Transactional
    public PreAuthResponse forzarCierreSesion(ForzarCierreSesionRequest request) {
        Usuario usuario = autenticar(request.correo(), request.password());
        sesionService.invalidarSesionesPrevias(usuario.getId());
        return iniciarSegundoFactor(usuario, request.plataforma());
    }

    @Override
    @Transactional(noRollbackFor = OtpInvalidoException.class)
    public AuthTokenResponse validarOtp(VerificacionOtpRequest request, String ipOrigen, String dispositivoInfo) {
        Claims claims = leerPreAuth(request.preAuthToken());
        Usuario usuario = buscarUsuarioHabilitado(claims.getSubject());
        Plataforma plataforma = Plataforma.valueOf(claims.get(JwtTokenProvider.CLAIM_PLATAFORMA, String.class));

        dosFactoresService.validar(usuario.getId(), request.codigo());

        Long clienteId = usuario.getCliente() != null ? usuario.getCliente().getId() : null;
        String nombre = usuario.getCliente() != null ? usuario.getCliente().getNombre() : null;
        String apellidoPaterno = usuario.getCliente() != null ? usuario.getCliente().getApellidoPaterno() : null;
        UUID sesionId = UUID.randomUUID();
        String token = tokenProvider.generateToken(usuario.getCorreo(), usuario.getRol(), clienteId, sesionId, plataforma);
        sesionService.registrar(sesionId, usuario.getId(), HashUtil.sha256Hex(token), plataforma,
                dispositivoInfo, ipOrigen);

        return new AuthTokenResponse(token, "Bearer", tokenProvider.getExpirationTime(),
                usuario.getCorreo(), usuario.getRol(), clienteId, plataforma, nombre, apellidoPaterno);
    }

    @Override
    @Transactional
    public void reenviarOtp(ReenvioOtpRequest request) {
        Claims claims = leerPreAuth(request.preAuthToken());
        dosFactoresService.reenviar(buscarUsuarioHabilitado(claims.getSubject()));
    }

    @Override
    @Transactional
    public void logout(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER)) {
            throw new InvalidCredentialsException("Token de autorización ausente");
        }
        sesionService.invalidar(HashUtil.sha256Hex(authorizationHeader.substring(BEARER.length())));
    }

    @Override
    public void enviarCodigoVerificacionRegistro(String correo) {
        String correoNorm = correo == null ? "" : correo.trim().toLowerCase();
        if (usuarioRepository.findByCorreo(correoNorm).isPresent()) {
            throw new com.proyecto.servicios.exception.DuplicateResourceException(
                    "Ya existe un usuario registrado con el correo: " + correoNorm);
        }
        dosFactoresService.enviarCodigoVerificacionCorreo(correoNorm);
    }

    @Override
    public void validarCodigoVerificacionRegistro(String correo, String codigo) {
        dosFactoresService.validarCodigoVerificacionCorreo(correo, codigo);
    }

    private Usuario autenticar(String correo, String password) {
        Usuario usuario = usuarioRepository.findByCorreo(correo.toLowerCase().trim())
                .orElseThrow(() -> new InvalidCredentialsException("Credenciales inválidas"));
        verificarHabilitado(usuario);
        if (!passwordEncoder.matches(password, usuario.getPasswordHash())) {
            throw new InvalidCredentialsException("Credenciales inválidas");
        }
        return usuario;
    }

    private Usuario buscarUsuarioHabilitado(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new InvalidCredentialsException("Credenciales inválidas"));
        verificarHabilitado(usuario);
        return usuario;
    }

    private void verificarHabilitado(Usuario usuario) {
        boolean clienteInactivo = usuario.getCliente() != null && !Boolean.TRUE.equals(usuario.getCliente().getActivo());
        if (!Boolean.TRUE.equals(usuario.getActivo()) || clienteInactivo) {
            throw new InvalidCredentialsException("Usuario inactivo en el sistema");
        }
    }

    private Claims leerPreAuth(String preAuthToken) {
        return tokenProvider.parseClaims(preAuthToken)
                .filter(tokenProvider::esTokenPreAuth)
                .orElseThrow(() -> new InvalidCredentialsException("Token de preautenticación inválido o expirado"));
    }

    private PreAuthResponse iniciarSegundoFactor(Usuario usuario, Plataforma plataforma) {
        dosFactoresService.generarYEnviar(usuario);
        String preAuthToken = tokenProvider.generatePreAuthToken(usuario.getCorreo(), plataforma);
        return new PreAuthResponse(preAuthToken, tokenProvider.getPreAuthExpirationTime(), MENSAJE_OTP_ENVIADO);
    }
}
