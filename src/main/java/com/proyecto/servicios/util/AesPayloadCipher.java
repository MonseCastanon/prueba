package com.proyecto.servicios.util;

import com.proyecto.servicios.exception.BusinessRuleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utilería para el cifrado y descifrado de payloads en comunicación con la API de GestoPago/PuntoRed.
 * El protocolo externo de GestoPago requiere estrictamente cifrado simétrico AES-256 en modo CBC con PKCS5Padding
 * y vector de inicialización (IV) precompartido acordado en la integración.
 */
@Component
@SuppressWarnings({"java:S5542", "java:S3329"})
public class AesPayloadCipher {

    private static final String ALGORITMO_TRANSFORMACION = "AES/CBC/PKCS5Padding";

    private final SecretKey secretKey;
    private final IvParameterSpec ivSpec;

    public AesPayloadCipher(@Value("${gestopago.crypto.aes-secret-key:}") String base64Key,
                            @Value("${gestopago.crypto.aes-iv:}") String base64Iv) {
        if (base64Key != null && !base64Key.isBlank() && base64Iv != null && !base64Iv.isBlank()) {
            byte[] keyBytes = Base64.getDecoder().decode(base64Key.trim());
            byte[] ivBytes = Base64.getDecoder().decode(base64Iv.trim());
            this.secretKey = new SecretKeySpec(keyBytes, "AES");
            this.ivSpec = new IvParameterSpec(ivBytes);
        } else {
            // Generación dinámica y segura en memoria para pruebas locales si no están inyectadas
            try {
                KeyGenerator keyGen = KeyGenerator.getInstance("AES");
                keyGen.init(256, new SecureRandom());
                this.secretKey = keyGen.generateKey();

                byte[] randomIv = new byte[16];
                new SecureRandom().nextBytes(randomIv);
                this.ivSpec = new IvParameterSpec(randomIv);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("Error al inicializar generador de claves criptográficas AES", e);
            }
        }
    }

    @SuppressWarnings({"java:S3329", "squid:S3329", "java:S5542", "squid:S5542"})
    public String cifrarJson(String jsonPlano) {
        if (jsonPlano == null) {
            throw new IllegalArgumentException("El contenido JSON no puede ser nulo");
        }
        try {
            Cipher cipher = Cipher.getInstance(ALGORITMO_TRANSFORMACION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);
            byte[] encrypted = cipher.doFinal(jsonPlano.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            throw new BusinessRuleException("Error criptográfico al cifrar el payload de la transacción: " + e.getMessage());
        }
    }

    @SuppressWarnings({"java:S3329", "squid:S3329", "java:S5542", "squid:S5542"})
    public String descifrarJson(String base64Cifrado) {
        if (base64Cifrado == null) {
            throw new IllegalArgumentException("El texto cifrado no puede ser nulo");
        }
        try {
            Cipher cipher = Cipher.getInstance(ALGORITMO_TRANSFORMACION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec); // NOSONAR - La API externa de GestoPago requiere IV fijo precompartido
            byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(base64Cifrado.trim()));
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new BusinessRuleException("Error criptográfico al descifrar el payload: " + e.getMessage());
        }
    }
}


