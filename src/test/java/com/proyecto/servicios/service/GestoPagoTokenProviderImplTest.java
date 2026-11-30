package com.proyecto.servicios.service;

import com.proyecto.servicios.client.GestoPagoAuthClient;
import com.proyecto.servicios.config.GestoPagoProperties;
import com.proyecto.servicios.entity.gestopago.GestoPagoToken;
import com.proyecto.servicios.exception.ProviderUnavailableException;
import com.proyecto.servicios.mapper.GestoPagoTokenMapper;
import com.proyecto.servicios.model.gestopago.GestoPagoAuthResponse;
import com.proyecto.servicios.repositorys.gestopago.GestoPagoTokenRepository;
import com.proyecto.servicios.service.Impl.GestoPagoTokenProviderImpl;
import com.proyecto.servicios.util.AesPayloadCipher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GestoPagoTokenProviderImplTest {

    @Mock
    private GestoPagoAuthClient authClient;

    @Mock
    private GestoPagoTokenRepository tokenRepository;

    @Mock
    private GestoPagoTokenMapper tokenMapper;

    @Mock
    private AesPayloadCipher cipher;

    @Mock
    private GestoPagoProperties properties;

    private GestoPagoTokenProviderImpl provider;

    @BeforeEach
    void setUp() {
        GestoPagoProperties.Auth auth = new GestoPagoProperties.Auth(83, "GPS83-TPV-17", "password123");
        lenient().when(properties.auth()).thenReturn(auth);
        provider = new GestoPagoTokenProviderImpl(authClient, tokenRepository, tokenMapper, properties, cipher);
    }

    @Test
    @DisplayName("tokenVigente recupera token válido de la BD sin llamar a la API externa")
    void testTokenVigenteDesdeBd() {
        GestoPagoToken entity = new GestoPagoToken();
        entity.setToken("ENC:cifrado");
        entity.setFechaActualizacion(LocalDateTime.now().minusHours(1));

        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(entity));
        when(cipher.descifrarJson("cifrado")).thenReturn("tokenPlano");

        String token = provider.tokenVigente();

        assertEquals("tokenPlano", token);
        verifyNoInteractions(authClient);

        // Segunda llamada inmediata usa la caché en memoria (Single-flight / AtomicReference)
        String tokenCache = provider.tokenVigente();
        assertEquals("tokenPlano", tokenCache);
    }

    @Test
    @DisplayName("tokenVigente renueva token contra API externa cuando no hay en BD")
    void testTokenVigenteRenovacionExitosa() {
        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.empty());

        GestoPagoAuthResponse response = new GestoPagoAuthResponse();
        response.setToken("nuevoTokenDesdeApi");
        when(authClient.authenticate(any())).thenReturn(response);

        GestoPagoToken nuevo = new GestoPagoToken();
        when(tokenMapper.toEntity(response)).thenReturn(nuevo);
        when(cipher.cifrarJson("nuevoTokenDesdeApi")).thenReturn("cifrado");

        String token = provider.tokenVigente();

        assertEquals("nuevoTokenDesdeApi", token);
        verify(authClient).authenticate(any());
        verify(tokenRepository).save(any(GestoPagoToken.class));
    }

    @Test
    @DisplayName("tokenVigente lanza ProviderUnavailableException si la API retorna respuesta vacía")
    void testTokenVigenteRespuestaVaciaLanzaExcepcion() {
        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.empty());
        when(authClient.authenticate(any())).thenReturn(null);

        assertThrows(ProviderUnavailableException.class, () -> provider.tokenVigente());
    }

    @Test
    @DisplayName("asegurarTokenVigente invoca tokenVigente e invalidarToken limpia la caché")
    void testAsegurarEInvalidarToken() {
        GestoPagoToken entity = new GestoPagoToken();
        entity.setToken("tokenPlanoSinEnc");
        entity.setFechaActualizacion(LocalDateTime.now().minusMinutes(5));

        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(entity));

        provider.asegurarTokenVigente();
        provider.invalidarToken();

        // Tras invalidar, vuelve a consultar la BD
        provider.asegurarTokenVigente();
        verify(tokenRepository, times(2)).findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17");
    }

    @Test
    @DisplayName("tokenVigente renueva token si el de BD ya expiró (más de 23h)")
    void testTokenBdExpiradoRenueva() {
        GestoPagoToken entityExpirada = new GestoPagoToken();
        entityExpirada.setToken("ENC:antiguo");
        entityExpirada.setFechaActualizacion(LocalDateTime.now().minusHours(25));

        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(entityExpirada));

        GestoPagoAuthResponse response = new GestoPagoAuthResponse();
        response.setToken("tokenFrescoDeApi");
        when(authClient.authenticate(any())).thenReturn(response);
        when(cipher.cifrarJson("tokenFrescoDeApi")).thenReturn("cifradoNuevo");

        String token = provider.tokenVigente();
        assertEquals("tokenFrescoDeApi", token);
        verify(authClient).authenticate(any());
    }

    @Test
    @DisplayName("tokenVigente con token de BD sin fecha de actualización asume 1 hora de vigencia")
    void testTokenBdSinFechaActualizacion() {
        GestoPagoToken sinFecha = new GestoPagoToken();
        sinFecha.setToken("tokenPlano");
        sinFecha.setFechaActualizacion(null);
        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(sinFecha));

        assertEquals("tokenPlano", provider.tokenVigente());
    }

    @Test
    @DisplayName("tokenVigente con token nulo en BD renueva contra la API externa")
    void testTokenBdConTokenNuloRenueva() {
        GestoPagoToken conTokenNulo = new GestoPagoToken();
        conTokenNulo.setToken(null);
        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(conTokenNulo));

        GestoPagoAuthResponse response = new GestoPagoAuthResponse();
        response.setToken("tokenApi");
        when(authClient.authenticate(any())).thenReturn(response);
        when(cipher.cifrarJson("tokenApi")).thenReturn("cifrado");

        assertEquals("tokenApi", provider.tokenVigente());
        verify(authClient).authenticate(any());
    }

    @Test
    @DisplayName("tokenVigente falla si la respuesta de API contiene token en blanco")
    void testTokenApiEnBlancoFalla() {
        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.empty());

        GestoPagoAuthResponse respEnBlanco = new GestoPagoAuthResponse();
        respEnBlanco.setToken("   ");
        when(authClient.authenticate(any())).thenReturn(respEnBlanco);

        assertThrows(ProviderUnavailableException.class, () -> provider.tokenVigente());
    }

    @Test
    @DisplayName("tokenVigente falla si la respuesta de API contiene token nulo")
    void testTokenApiNuloFalla() {
        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.empty());

        GestoPagoAuthResponse respConTokenNulo = new GestoPagoAuthResponse();
        respConTokenNulo.setToken(null);
        when(authClient.authenticate(any())).thenReturn(respConTokenNulo);

        assertThrows(ProviderUnavailableException.class, () -> provider.tokenVigente());
    }

    @Test
    @DisplayName("tokenVigente cuando la caché en memoria contiene un token expirado procede a renovar")
    void testTokenVigenteConCacheExpirado() throws Exception {
        java.lang.reflect.Field cacheField = GestoPagoTokenProviderImpl.class.getDeclaredField("tokenCache");
        cacheField.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.concurrent.atomic.AtomicReference<Object> cacheRef = (java.util.concurrent.atomic.AtomicReference<Object>) cacheField.get(provider);

        Class<?> cachedTokenClass = Class.forName("com.proyecto.servicios.service.Impl.GestoPagoTokenProviderImpl$CachedToken");
        java.lang.reflect.Constructor<?> ctor = cachedTokenClass.getDeclaredConstructor(String.class, java.time.OffsetDateTime.class);
        ctor.setAccessible(true);
        Object expiredToken = ctor.newInstance("tokenEnCacheExpirado", java.time.OffsetDateTime.now().minusHours(1));
        cacheRef.set(expiredToken);

        GestoPagoToken entityBd = new GestoPagoToken();
        entityBd.setToken("tokenNuevoDeBd");
        entityBd.setFechaActualizacion(java.time.LocalDateTime.now().minusMinutes(10));
        when(tokenRepository.findByIdDistribuidorAndCodigoDispositivo(83, "GPS83-TPV-17"))
                .thenReturn(Optional.of(entityBd));

        String token = provider.tokenVigente();
        assertEquals("tokenNuevoDeBd", token);
    }

    @Test
    @DisplayName("Single-flight: si otro hilo renovó el token mientras se esperaba el lock, retorna el token del cache")
    void testSingleFlightDobleVerificacion() throws Exception {
        java.lang.reflect.Field lockField = GestoPagoTokenProviderImpl.class.getDeclaredField("renewalLock");
        lockField.setAccessible(true);
        java.util.concurrent.locks.ReentrantLock lock = (java.util.concurrent.locks.ReentrantLock) lockField.get(provider);

        java.lang.reflect.Field cacheField = GestoPagoTokenProviderImpl.class.getDeclaredField("tokenCache");
        cacheField.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.concurrent.atomic.AtomicReference<Object> cacheRef = (java.util.concurrent.atomic.AtomicReference<Object>) cacheField.get(provider);

        lock.lock();

        java.util.concurrent.CompletableFuture<String> future = java.util.concurrent.CompletableFuture.supplyAsync(() -> provider.tokenVigente());

        while (!lock.hasQueuedThreads()) {
            Thread.onSpinWait();
        }

        Class<?> cachedTokenClass = Class.forName("com.proyecto.servicios.service.Impl.GestoPagoTokenProviderImpl$CachedToken");
        java.lang.reflect.Constructor<?> ctor = cachedTokenClass.getDeclaredConstructor(String.class, java.time.OffsetDateTime.class);
        ctor.setAccessible(true);
        Object validCachedToken = ctor.newInstance("tokenRenovadoPorOtroHilo", java.time.OffsetDateTime.now().plusHours(2));
        cacheRef.set(validCachedToken);

        lock.unlock();

        String resultado = future.get(5, java.util.concurrent.TimeUnit.SECONDS);
        assertEquals("tokenRenovadoPorOtroHilo", resultado);
    }

    @Test
    @DisplayName("desencriptarSiAplica con valor nulo retorna nulo")
    void testDesencriptarSiAplicaNulo() throws Exception {
        java.lang.reflect.Method method = GestoPagoTokenProviderImpl.class.getDeclaredMethod("desencriptarSiAplica", String.class);
        method.setAccessible(true);
        assertNull(method.invoke(provider, (String) null));
    }

    @Test
    @DisplayName("CachedToken esValido con varios estados")
    void testCachedTokenEsValido() throws Exception {
        Class<?> cachedTokenClass = Class.forName("com.proyecto.servicios.service.Impl.GestoPagoTokenProviderImpl$CachedToken");
        java.lang.reflect.Constructor<?> ctor = cachedTokenClass.getDeclaredConstructor(String.class, java.time.OffsetDateTime.class);
        ctor.setAccessible(true);
        java.lang.reflect.Method esValidoMethod = cachedTokenClass.getDeclaredMethod("esValido");
        esValidoMethod.setAccessible(true);

        Object c1 = ctor.newInstance(null, java.time.OffsetDateTime.now().plusHours(1));
        assertFalse((Boolean) esValidoMethod.invoke(c1));

        Object c2 = ctor.newInstance("   ", java.time.OffsetDateTime.now().plusHours(1));
        assertFalse((Boolean) esValidoMethod.invoke(c2));

        Object c3 = ctor.newInstance("tok", null);
        assertFalse((Boolean) esValidoMethod.invoke(c3));

        Object c4 = ctor.newInstance("tok", java.time.OffsetDateTime.now().minusMinutes(5));
        assertFalse((Boolean) esValidoMethod.invoke(c4));

        Object c5 = ctor.newInstance("tok", java.time.OffsetDateTime.now().plusHours(1));
        assertTrue((Boolean) esValidoMethod.invoke(c5));
    }
}

