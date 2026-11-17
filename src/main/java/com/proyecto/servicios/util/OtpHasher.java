package com.proyecto.servicios.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Hash HMAC-SHA256 con secreto de servidor para los códigos OTP.
 * Un hash simple de 6 dígitos sería trivialmente reversible; el secreto lo evita.
 */
@Component
public class OtpHasher {

    private static final String ALGORITMO = "HmacSHA256";

    private final SecretKeySpec clave;

    public OtpHasher(@Value("${otp.secret:${jwt.secret}}") String secreto) {
        if (secreto == null || secreto.isBlank()) {
            throw new IllegalStateException("El secreto OTP (otp.secret o jwt.secret) es obligatorio");
        }
        this.clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), ALGORITMO);
    }

    public String hash(String codigo) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(clave);
            return HexFormat.of().formatHex(mac.doFinal(codigo.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No fue posible calcular el hash del OTP", e);
        }
    }

    /**
     * Comparación en tiempo constante.
     */
    public boolean coincide(String codigo, String hashAlmacenado) {
        return MessageDigest.isEqual(
                hash(codigo).getBytes(StandardCharsets.UTF_8),
                hashAlmacenado.getBytes(StandardCharsets.UTF_8));
    }
}
