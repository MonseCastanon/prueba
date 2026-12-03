package com.proyecto.servicios.config.security;

import com.proyecto.servicios.enums.Plataforma;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private static final String SECRET = "5367566B59703373367639792F423F4528482B4D6251655468576D5A71347437";

    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        provider = proveedor(SECRET, 60_000L, 5_000L);
    }

    private JwtTokenProvider proveedor(String secreto, long expiracion, long preAuth) {
        JwtTokenProvider p = new JwtTokenProvider();
        ReflectionTestUtils.setField(p, "jwtSecret", secreto);
        ReflectionTestUtils.setField(p, "jwtExpirationMs", expiracion);
        ReflectionTestUtils.setField(p, "preAuthExpirationMs", preAuth);
        p.init();
        return p;
    }

    @Test
    @DisplayName("El token de acceso incluye sid, plataforma, rol y cliente")
    void tokenDeAcceso() {
        UUID sid = UUID.randomUUID();

        String token = provider.generateToken("ana@empresa.com", "ROLE_CLIENTE", 9L, sid, Plataforma.MOBILE);

        Claims claims = provider.parseClaims(token).orElseThrow();
        assertEquals("ana@empresa.com", claims.getSubject());
        assertEquals(sid.toString(), claims.get(JwtTokenProvider.CLAIM_SID, String.class));
        assertEquals("MOBILE", claims.get(JwtTokenProvider.CLAIM_PLATAFORMA, String.class));
        assertEquals("ROLE_CLIENTE", claims.get("rol", String.class));
        assertEquals(9, claims.get("clienteId", Integer.class));
        assertTrue(provider.esTokenDeAcceso(claims));
        assertFalse(provider.esTokenPreAuth(claims));
    }

    @Test
    @DisplayName("El token de preautenticación es de tipo PRE_AUTH y no lleva sid")
    void tokenPreAuth() {
        String token = provider.generatePreAuthToken("ana@empresa.com", Plataforma.WEB);

        Claims claims = provider.parseClaims(token).orElseThrow();
        assertTrue(provider.esTokenPreAuth(claims));
        assertFalse(provider.esTokenDeAcceso(claims));
        assertNull(claims.get(JwtTokenProvider.CLAIM_SID));
        assertEquals("WEB", claims.get(JwtTokenProvider.CLAIM_PLATAFORMA, String.class));
        assertTrue(claims.getExpiration().getTime() - claims.getIssuedAt().getTime() <= 5_000L + 1_000L);
    }

    @Test
    @DisplayName("Dos tokens del mismo usuario y plataforma nunca son iguales")
    void tokensUnicos() {
        String a = provider.generatePreAuthToken("ana@empresa.com", Plataforma.WEB);
        String b = provider.generatePreAuthToken("ana@empresa.com", Plataforma.WEB);

        assertNotEquals(a, b);
    }

    @Test
    @DisplayName("parseClaims rechaza tokens manipulados, de otra clave, expirados y vacíos")
    void tokensInvalidos() {
        String valido = provider.generatePreAuthToken("ana@empresa.com", Plataforma.WEB);
        SecretKey otraClave = Keys.hmacShaKeyFor("otra-clave-de-al-menos-32-caracteres-0123456789".getBytes(StandardCharsets.UTF_8));
        String deOtraClave = Jwts.builder().subject("x").signWith(otraClave).compact();
        String expirado = Jwts.builder().subject("x")
                .expiration(new Date(System.currentTimeMillis() - 1000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8))).compact();

        assertEquals(Optional.empty(), provider.parseClaims(valido + "x"));
        assertEquals(Optional.empty(), provider.parseClaims(deOtraClave));
        assertEquals(Optional.empty(), provider.parseClaims(expirado));
        assertEquals(Optional.empty(), provider.parseClaims(""));
        assertEquals(Optional.empty(), provider.parseClaims("no-es-jwt"));
    }

    @Test
    @DisplayName("Expone las vigencias configuradas")
    void vigencias() {
        assertEquals(60_000L, provider.getExpirationTime());
        assertEquals(5_000L, provider.getPreAuthExpirationTime());
    }

    @Test
    @DisplayName("Sin secreto configurado el componente no inicia")
    void sinSecreto() {
        assertThrows(IllegalStateException.class, () -> proveedor(" ", 1L, 1L));
    }
}
