package com.proyecto.servicios.client;

import com.proyecto.servicios.service.GestoPagoTokenProvider;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import feign.Retryer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BearerTokenInterceptorTest {

    @Mock
    private GestoPagoTokenProvider tokenProvider;

    @Test
    @DisplayName("Interceptor agrega Authorization y X-API-Key en peticiones normales")
    void testApplyConTokenYApiKey() {
        when(tokenProvider.tokenVigente()).thenReturn("token123");
        BearerTokenInterceptor interceptor = new BearerTokenInterceptor(tokenProvider, "secret-key");

        RequestTemplate template = new RequestTemplate();
        template.uri("/sendTx.do");
        template.target("https://api.gestopago.com");

        interceptor.apply(template);

        assertTrue(template.headers().containsKey(HttpHeaders.AUTHORIZATION));
        assertTrue(template.headers().get(HttpHeaders.AUTHORIZATION).contains("Bearer token123"));
        assertTrue(template.headers().containsKey("X-API-Key"));
        assertTrue(template.headers().get("X-API-Key").contains("secret-key"));
    }

    @Test
    @DisplayName("Interceptor ignora endpoints que contienen /authenticate")
    void testApplyIgnoraAuthenticate() {
        BearerTokenInterceptor interceptor = new BearerTokenInterceptor(tokenProvider, "key");

        RequestTemplate template = new RequestTemplate();
        template.uri("/sistema/app/jwt-gp/authenticate/");
        template.target("https://api.gestopago.com");

        interceptor.apply(template);

        verifyNoInteractions(tokenProvider);
        assertFalse(template.headers().containsKey(HttpHeaders.AUTHORIZATION));
    }

    @Test
    @DisplayName("Interceptor maneja url nula, token nulo o en blanco y apiKey nula o en blanco")
    void testApplyCasosBorde() {
        // Caso 1: template con url nula, token en blanco, apiKey en blanco
        when(tokenProvider.tokenVigente()).thenReturn("   ");
        BearerTokenInterceptor interceptorBlank = new BearerTokenInterceptor(tokenProvider, "   ");

        RequestTemplate templateSinUrl = new RequestTemplate();
        interceptorBlank.apply(templateSinUrl);

        assertFalse(templateSinUrl.headers().containsKey(HttpHeaders.AUTHORIZATION));
        assertFalse(templateSinUrl.headers().containsKey("X-API-Key"));

        // Caso 2: token nulo, apiKey nula
        when(tokenProvider.tokenVigente()).thenReturn(null);
        BearerTokenInterceptor interceptorNull = new BearerTokenInterceptor(tokenProvider, null);

        RequestTemplate templateNormal = new RequestTemplate();
        templateNormal.uri("/other");
        templateNormal.target("https://api.gestopago.com");
        interceptorNull.apply(templateNormal);

        assertFalse(templateNormal.headers().containsKey(HttpHeaders.AUTHORIZATION));
        assertFalse(templateNormal.headers().containsKey("X-API-Key"));
    }

    @Test
    @DisplayName("GestoPagoFeignConfig configura Retryer.NEVER_RETRY e interceptor")
    void testFeignConfig() {
        GestoPagoFeignConfig config = new GestoPagoFeignConfig();
        assertEquals(Retryer.NEVER_RETRY, config.retryer());

        RequestInterceptor interceptor = config.gestoPagoBearerTokenInterceptor(tokenProvider, "my-api-key");
        assertNotNull(interceptor);
        assertInstanceOf(BearerTokenInterceptor.class, interceptor);
    }
}

