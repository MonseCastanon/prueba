package com.proyecto.servicios.config.security;

import com.proyecto.servicios.service.SesionService;
import com.proyecto.servicios.util.HashUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenProvider tokenProvider;
    @Mock
    private UserDetailsService userDetailsService;
    @Mock
    private SesionService sesionService;
    @Mock
    private FilterChain chain;
    @Mock
    private Claims claims;

    private JwtAuthenticationFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new JwtAuthenticationFilter(tokenProvider, userDetailsService, sesionService);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private UserDetails usuario(boolean habilitado) {
        return new AuthenticatedUser(1L, 2L, "ana@empresa.com", "hash", "ROLE_CLIENTE",
                List.of(new SimpleGrantedAuthority("ROLE_CLIENTE")), habilitado);
    }

    private void tokenDeAccesoValido() {
        request.addHeader("Authorization", "Bearer tok");
        when(tokenProvider.parseClaims("tok")).thenReturn(Optional.of(claims));
        when(tokenProvider.esTokenDeAcceso(claims)).thenReturn(true);
    }

    @Test
    @DisplayName("Sin cabecera Authorization continúa la cadena sin autenticar")
    void sinCabecera() throws Exception {
        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(sesionService);
    }

    @Test
    @DisplayName("Cabecera que no es Bearer se ignora")
    void cabeceraNoBearer() throws Exception {
        request.addHeader("Authorization", "Basic abc");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verifyNoInteractions(tokenProvider, sesionService);
    }

    @Test
    @DisplayName("Token inválido continúa sin autenticar y sin consultar sesiones")
    void tokenInvalido() throws Exception {
        request.addHeader("Authorization", "Bearer malo");
        when(tokenProvider.parseClaims("malo")).thenReturn(Optional.empty());

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(sesionService);
    }

    @Test
    @DisplayName("Un preAuthToken no autentica peticiones")
    void preAuthNoAutentica() throws Exception {
        request.addHeader("Authorization", "Bearer pre");
        when(tokenProvider.parseClaims("pre")).thenReturn(Optional.of(claims));
        when(tokenProvider.esTokenDeAcceso(claims)).thenReturn(false);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(sesionService);
    }

    @Test
    @DisplayName("Token válido con sesión activa autentica al usuario")
    void sesionActivaAutentica() throws Exception {
        tokenDeAccesoValido();
        when(claims.getSubject()).thenReturn("ana@empresa.com");
        when(sesionService.validarSesion(HashUtil.sha256Hex("tok"))).thenReturn(true);
        when(userDetailsService.loadUserByUsername("ana@empresa.com")).thenReturn(usuario(true));

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertEquals("ana@empresa.com", SecurityContextHolder.getContext().getAuthentication().getName());
    }

    @Test
    @DisplayName("Token válido pero usuario deshabilitado no autentica")
    void usuarioDeshabilitado() throws Exception {
        tokenDeAccesoValido();
        when(claims.getSubject()).thenReturn("ana@empresa.com");
        when(sesionService.validarSesion(HashUtil.sha256Hex("tok"))).thenReturn(true);
        when(userDetailsService.loadUserByUsername("ana@empresa.com")).thenReturn(usuario(false));

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    @DisplayName("Token válido sin sesión activa responde 401 SESION_REVOCADA_O_EXPIRADA y corta la cadena")
    void sesionRevocada() throws Exception {
        tokenDeAccesoValido();
        when(sesionService.validarSesion(HashUtil.sha256Hex("tok"))).thenReturn(false);

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("SESION_REVOCADA_O_EXPIRADA"));
        assertTrue(response.getContentType().startsWith("application/json"));
        verify(chain, never()).doFilter(request, response);
        verifyNoInteractions(userDetailsService);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
