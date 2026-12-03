package com.proyecto.servicios.controller;

import com.proyecto.servicios.config.security.AuthenticatedUser;
import com.proyecto.servicios.config.security.SecurityUtils;
import com.proyecto.servicios.exception.GlobalExceptionHandler;
import com.proyecto.servicios.exception.InvalidCredentialsException;
import com.proyecto.servicios.model.response.HistorialCompraResponse;
import com.proyecto.servicios.model.response.HistorialPaginaResponse;
import com.proyecto.servicios.service.HistorialService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class HistorialControllerTest {

    @Mock
    private HistorialService historialService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        mockMvc = MockMvcBuilders.standaloneSetup(new HistorialController(historialService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
                .build();
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private void autenticar(Long usuarioId) {
        AuthenticatedUser user = new AuthenticatedUser(usuarioId, 3L, "ana@empresa.com", "h", "ROLE_CLIENTE",
                List.of(new SimpleGrantedAuthority("ROLE_CLIENTE")), true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    @Test
    @DisplayName("GET /api/v1/historial/compras usa el usuario del contexto de seguridad y valores por defecto")
    void usaUsuarioDelContexto() throws Exception {
        autenticar(42L);
        HistorialCompraResponse item = new HistorialCompraResponse(UUID.randomUUID(), "****1234",
                new BigDecimal("150.00"), OffsetDateTime.parse("2026-01-01T10:00:00Z"), "AUT-1", 101, "Telcel");
        when(historialService.obtenerComprasExitosas(42L, 0, 10))
                .thenReturn(new HistorialPaginaResponse(List.of(item), 0, 10, 1, 1));

        mockMvc.perform(get("/api/v1/historial/compras"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.datos.contenido[0].referenciaEnmascarada").value("****1234"))
                .andExpect(jsonPath("$.datos.contenido[0].descripcionProducto").value("Telcel"))
                .andExpect(jsonPath("$.datos.totalElementos").value(1));
    }

    @Test
    @DisplayName("Un parámetro usuarioId en la petición se ignora: siempre se usa el del token (BOLA)")
    void ignoraUsuarioIdDeLaPeticion() throws Exception {
        autenticar(42L);
        when(historialService.obtenerComprasExitosas(42L, 1, 5))
                .thenReturn(new HistorialPaginaResponse(List.of(), 1, 5, 0, 0));

        mockMvc.perform(get("/api/v1/historial/compras").param("usuarioId", "999").param("page", "1").param("size", "5"))
                .andExpect(status().isOk());

        verify(historialService).obtenerComprasExitosas(42L, 1, 5);
        verifyNoMoreInteractions(historialService);
    }

    @Test
    @DisplayName("Sin usuario autenticado responde 401")
    void sinAutenticar() throws Exception {
        mockMvc.perform(get("/api/v1/historial/compras")).andExpect(status().isUnauthorized());

        verifyNoInteractions(historialService);
    }

    @Test
    @DisplayName("SecurityUtils devuelve el id del usuario autenticado")
    void securityUtilsConUsuario() {
        autenticar(7L);

        assertEquals(7L, SecurityUtils.getAuthenticatedUserId());
    }

    @Test
    @DisplayName("SecurityUtils rechaza contextos sin usuario o con principal desconocido")
    void securityUtilsSinUsuario() {
        assertThrows(InvalidCredentialsException.class, SecurityUtils::getAuthenticatedUserId);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("anonimo", null, List.of()));

        assertThrows(InvalidCredentialsException.class, SecurityUtils::getAuthenticatedUserId);
    }
}
