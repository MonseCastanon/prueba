package com.proyecto.servicios.config.security;

import com.proyecto.servicios.enums.Plataforma;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
public class JwtTokenProvider {

    public static final String CLAIM_TIPO = "tipo";
    public static final String CLAIM_SID = "sid";
    public static final String CLAIM_PLATAFORMA = "plataforma";
    public static final String TIPO_ACCESO = "ACCESO";
    public static final String TIPO_PRE_AUTH = "PRE_AUTH";

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration-ms:86400000}")
    private long jwtExpirationMs;

    @Value("${jwt.preauth-expiration-ms:300000}")
    private long preAuthExpirationMs;

    private SecretKey key;

    @PostConstruct
    public void init() {
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("La propiedad jwt.secret es obligatoria y no puede estar vacía");
        }
        this.key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Token definitivo de acceso, ligado a una sesión activa mediante el claim {@code sid}.
     */
    public String generateToken(String correo, String rol, Long clienteId, UUID sesionId, Plataforma plataforma) {
        Date now = new Date();
        return Jwts.builder()
                .subject(correo)
                .claim(CLAIM_TIPO, TIPO_ACCESO)
                .claim(CLAIM_SID, sesionId.toString())
                .claim(CLAIM_PLATAFORMA, plataforma.name())
                .claim("rol", rol)
                .claim("clienteId", clienteId)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + jwtExpirationMs))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Token temporal de alcance restringido (solo sirve para completar el 2FA).
     */
    public String generatePreAuthToken(String correo, Plataforma plataforma) {
        Date now = new Date();
        return Jwts.builder()
                .subject(correo)
                .id(UUID.randomUUID().toString())
                .claim(CLAIM_TIPO, TIPO_PRE_AUTH)
                .claim(CLAIM_PLATAFORMA, plataforma.name())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + preAuthExpirationMs))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Devuelve los claims si la firma y la vigencia son válidas; vacío en caso contrario.
     */
    public Optional<Claims> parseClaims(String token) {
        try {
            return Optional.of(Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Token JWT inválido o expirado: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    public boolean esTokenDeAcceso(Claims claims) {
        return TIPO_ACCESO.equals(claims.get(CLAIM_TIPO, String.class));
    }

    public boolean esTokenPreAuth(Claims claims) {
        return TIPO_PRE_AUTH.equals(claims.get(CLAIM_TIPO, String.class));
    }

    public long getExpirationTime() {
        return jwtExpirationMs;
    }

    public long getPreAuthExpirationTime() {
        return preAuthExpirationMs;
    }
}
