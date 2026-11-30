package com.proyecto.servicios.service;

import com.proyecto.servicios.client.GestoPagoAuthClient;
import com.proyecto.servicios.entity.gestopago.GestoPagoToken;
import com.proyecto.servicios.mapper.GestoPagoTokenMapper;
import com.proyecto.servicios.model.gestopago.GestoPagoAuthResponse;
import com.proyecto.servicios.repositorys.gestopago.GestoPagoTokenRepository;
import com.proyecto.servicios.service.Impl.GestoPagoTokenServiceImpl;
import com.proyecto.servicios.util.AesPayloadCipher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GestoPagoTokenServiceImplTest {

    @Mock
    private GestoPagoAuthClient gestoPagoAuthClient;

    @Mock
    private GestoPagoTokenRepository tokenRepository;

    @Mock
    private GestoPagoTokenMapper tokenMapper;

    @Mock
    private AesPayloadCipher cipher;

    @InjectMocks
    private GestoPagoTokenServiceImpl tokenService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(tokenService, "idDistribuidor", 83);
        ReflectionTestUtils.setField(tokenService, "codigoDispositivo", "GPS83-TPV-17");
        ReflectionTestUtils.setField(tokenService, "password", "secreto123");
    }

    @Test
    @DisplayName("Renovar token exitoso actualizando registro existente")
    void testRenovarTokenActualizaExistente() {
        GestoPagoAuthResponse response = new GestoPagoAuthResponse();
        response.setToken("nuevoTokenRaw");
        when(gestoPagoAuthClient.authenticate(any())).thenReturn(response);

        GestoPagoToken existing = new GestoPagoToken();
        existing.setId(1);
        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(existing));

        when(cipher.cifrarJson("nuevoTokenRaw")).thenReturn("tokenCifrado");

        tokenService.renovarToken();

        verify(tokenMapper).updateEntity(response, existing);
        assertEquals("ENC:tokenCifrado", existing.getToken());
        verify(tokenRepository).save(existing);
    }

    @Test
    @DisplayName("Renovar token exitoso creando nuevo registro")
    void testRenovarTokenCreaNuevo() {
        GestoPagoAuthResponse response = new GestoPagoAuthResponse();
        response.setToken("nuevoTokenRaw");
        when(gestoPagoAuthClient.authenticate(any())).thenReturn(response);

        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.empty());

        GestoPagoToken nuevo = new GestoPagoToken();
        when(tokenMapper.toEntity(response)).thenReturn(nuevo);
        when(cipher.cifrarJson("nuevoTokenRaw")).thenReturn("tokenCifrado");

        tokenService.renovarToken();

        verify(tokenRepository).save(nuevo);
        assertEquals(83, nuevo.getIdDistribuidor());
        assertEquals("GPS83-TPV-17", nuevo.getCodigoDispositivo());
        assertTrue(nuevo.getActivo());
    }

    @Test
    @DisplayName("Renovar token no hace nada si la respuesta es nula o sin token")
    void testRenovarTokenRespuestaVacia() {
        when(gestoPagoAuthClient.authenticate(any())).thenReturn(null);
        tokenService.renovarToken();
        verify(tokenRepository, never()).save(any());

        // Respuesta con token nulo
        GestoPagoAuthResponse sinToken = new GestoPagoAuthResponse();
        sinToken.setToken(null);
        when(gestoPagoAuthClient.authenticate(any())).thenReturn(sinToken);
        tokenService.renovarToken();
        verify(tokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("Renovar token maneja excepción de cliente sin propagarla")
    void testRenovarTokenExcepcion() {
        when(gestoPagoAuthClient.authenticate(any())).thenThrow(new RuntimeException("Error en gateway de auth"));
        assertDoesNotThrow(() -> tokenService.renovarToken());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("Token en BD con token nulo dispara renovación y descifra el nuevo token")
    void testObtenerTokenNuloDisparaRenovacion() {
        GestoPagoToken tokenSinString = new GestoPagoToken();
        tokenSinString.setToken(null);

        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(tokenSinString));

        GestoPagoAuthResponse response = new GestoPagoAuthResponse();
        response.setToken("TOKEN_FRESCO");
        when(gestoPagoAuthClient.authenticate(any())).thenReturn(response);
        when(cipher.cifrarJson("TOKEN_FRESCO")).thenReturn("cifradoNuevo");
        when(cipher.descifrarJson("cifradoNuevo")).thenReturn("TOKEN_FRESCO");

        Optional<GestoPagoToken> res = tokenService.obtenerTokenActivo(83, "GPS83-TPV-17");
        assertTrue(res.isPresent());
        assertEquals("TOKEN_FRESCO", res.get().getToken());
    }

    @Test
    @DisplayName("Token en BD sin prefijo ENC: se retorna directamente")
    void testObtenerTokenNoCifradoRetornaDirecto() {
        GestoPagoToken tokenDirecto = new GestoPagoToken();
        tokenDirecto.setToken("TOKEN_DIRECTO_SIN_ENC");
        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(tokenDirecto));

        Optional<GestoPagoToken> res = tokenService.obtenerTokenActivo(83, "GPS83-TPV-17");
        assertTrue(res.isPresent());
        assertEquals("TOKEN_DIRECTO_SIN_ENC", res.get().getToken());
    }

    @Test
    @DisplayName("Obtener token cuando la entidad en BD tiene token nulo incluso tras renovar")
    void testObtenerTokenEntidadConTokenNuloTrasRenovar() {
        GestoPagoToken entityTokenNulo = new GestoPagoToken();
        entityTokenNulo.setToken(null);

        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(entityTokenNulo));
        when(gestoPagoAuthClient.authenticate(any())).thenReturn(null);

        Optional<GestoPagoToken> res = tokenService.obtenerTokenActivo(83, "GPS83-TPV-17");
        assertTrue(res.isPresent());
        assertNull(res.get().getToken());
    }

    @Test
    @DisplayName("Obtener token activo cuando ya existe cifrado en BD lo descifra")
    void testObtenerTokenActivoExistenteCifrado() {
        GestoPagoToken entity = new GestoPagoToken();
        entity.setId(1);
        entity.setIdDistribuidor(83);
        entity.setCodigoDispositivo("GPS83-TPV-17");
        entity.setToken("ENC:payloadCifrado");
        entity.setActivo(true);
        entity.setFechaCreacion(LocalDateTime.now());

        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(entity));
        when(cipher.descifrarJson("payloadCifrado")).thenReturn("tokenPlanoDescifrado");

        Optional<GestoPagoToken> resultado = tokenService.obtenerTokenActivo(83, "GPS83-TPV-17");

        assertTrue(resultado.isPresent());
        assertEquals("tokenPlanoDescifrado", resultado.get().getToken());
    }

    @Test
    @DisplayName("Obtener token activo cuando no existe en BD dispara renovación")
    void testObtenerTokenActivoNoExisteDisparaRenovacion() {
        GestoPagoToken tokenRenovado = new GestoPagoToken();
        tokenRenovado.setId(1);
        tokenRenovado.setToken("rawToken");

        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(tokenRenovado));

        GestoPagoAuthResponse response = new GestoPagoAuthResponse();
        response.setToken("rawToken");
        when(gestoPagoAuthClient.authenticate(any())).thenReturn(response);
        when(tokenMapper.toEntity(any())).thenReturn(new GestoPagoToken());
        when(cipher.cifrarJson(any())).thenReturn("cifrado");

        Optional<GestoPagoToken> resultado = tokenService.obtenerTokenActivo(83, "GPS83-TPV-17");

        assertTrue(resultado.isPresent());
        verify(gestoPagoAuthClient).authenticate(any());
    }
}

