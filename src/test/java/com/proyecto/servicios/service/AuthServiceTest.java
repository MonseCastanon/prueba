package com.proyecto.servicios.service;

import com.proyecto.servicios.config.security.JwtTokenProvider;
import com.proyecto.servicios.entity.sf.Cliente;
import com.proyecto.servicios.entity.sf.Usuario;
import com.proyecto.servicios.exception.InvalidCredentialsException;
import com.proyecto.servicios.model.LoginRequest;
import com.proyecto.servicios.model.LoginResponse;
import com.proyecto.servicios.repositorys.sf.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider tokenProvider;

    @InjectMocks
    private AuthService authService;

    private Usuario usuarioActivo;
    private LoginRequest request;

    @BeforeEach
    void setUp() {
        Cliente cliente = Cliente.builder().id(10L).activo(true).build();
        usuarioActivo = new Usuario();
        usuarioActivo.setId(1L);
        usuarioActivo.setCorreo("test@empresa.com");
        usuarioActivo.setPasswordHash("hashedPassword");
        usuarioActivo.setRol("ROLE_CLIENTE");
        usuarioActivo.setActivo(true);
        usuarioActivo.setCliente(cliente);

        request = new LoginRequest();
        request.setCorreo("TEST@EMPRESA.COM");
        request.setPassword("PlainPassword123");
    }

    @Test
    @DisplayName("Login exitoso retorna token y datos del usuario")
    void testLoginExitoso() {
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuarioActivo));
        when(passwordEncoder.matches("PlainPassword123", "hashedPassword")).thenReturn(true);
        when(tokenProvider.generateToken("test@empresa.com", "ROLE_CLIENTE", 10L)).thenReturn("jwt.token.valido");
        when(tokenProvider.getExpirationTime()).thenReturn(86400000L);

        LoginResponse resp = authService.login(request);

        assertNotNull(resp);
        assertEquals("jwt.token.valido", resp.getToken());
        assertEquals("Bearer", resp.getTokenType());
        assertEquals(86400000L, resp.getExpiresIn());
        assertEquals("test@empresa.com", resp.getCorreo());
        assertEquals("ROLE_CLIENTE", resp.getRol());
        assertEquals(10L, resp.getClienteId());
    }

    @Test
    @DisplayName("Login falla si el usuario no existe")
    void testLoginUsuarioNoExiste() {
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
    }

    @Test
    @DisplayName("Login falla si el usuario está inactivo")
    void testLoginUsuarioInactivo() {
        usuarioActivo.setActivo(false);
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuarioActivo));

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
    }

    @Test
    @DisplayName("Login falla si el cliente asociado está inactivo")
    void testLoginClienteInactivo() {
        usuarioActivo.getCliente().setActivo(false);
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuarioActivo));

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
    }

    @Test
    @DisplayName("Login exitoso sin cliente asociado (ej. administrador)")
    void testLoginExitosoSinClienteAsociado() {
        usuarioActivo.setCliente(null);
        usuarioActivo.setRol("ROLE_ADMIN");
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuarioActivo));
        when(passwordEncoder.matches("PlainPassword123", "hashedPassword")).thenReturn(true);
        when(tokenProvider.generateToken("test@empresa.com", "ROLE_ADMIN", null)).thenReturn("jwt.admin.token");
        when(tokenProvider.getExpirationTime()).thenReturn(86400000L);

        LoginResponse resp = authService.login(request);

        assertNotNull(resp);
        assertEquals("jwt.admin.token", resp.getToken());
        assertNull(resp.getClienteId());
    }

    @Test
    @DisplayName("Login falla si la contraseña no coincide")
    void testLoginPasswordIncorrecto() {
        when(usuarioRepository.findByCorreo("test@empresa.com")).thenReturn(Optional.of(usuarioActivo));
        when(passwordEncoder.matches("PlainPassword123", "hashedPassword")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
    }
}

