package com.proyecto.servicios.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OtpSeguridadUtilTest {

    @Test
    @DisplayName("SHA-256 coincide con el vector de prueba conocido")
    void sha256Conocido() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", HashUtil.sha256Hex("abc"));
    }

    @Test
    @DisplayName("SHA-256 siempre devuelve 64 caracteres hexadecimales")
    void sha256Longitud() {
        assertEquals(64, HashUtil.sha256Hex("cualquier texto largo con acentos áéíóú").length());
    }

    @Test
    @DisplayName("El hash OTP es determinista, de 64 caracteres y distinto del código")
    void hashOtp() {
        OtpHasher hasher = new OtpHasher("secreto-de-pruebas-0123456789");

        String hash = hasher.hash("123456");

        assertEquals(hash, hasher.hash("123456"));
        assertEquals(64, hash.length());
        assertNotEquals("123456", hash);
        assertNotEquals(hash, hasher.hash("123457"));
    }

    @Test
    @DisplayName("El hash depende del secreto del servidor")
    void hashDependeDelSecreto() {
        assertNotEquals(new OtpHasher("secreto-uno").hash("123456"), new OtpHasher("secreto-dos").hash("123456"));
    }

    @Test
    @DisplayName("coincide acepta el código correcto y rechaza el incorrecto")
    void coincide() {
        OtpHasher hasher = new OtpHasher("secreto-de-pruebas-0123456789");
        String almacenado = hasher.hash("123456");

        assertTrue(hasher.coincide("123456", almacenado));
        assertFalse(hasher.coincide("654321", almacenado));
    }

    @Test
    @DisplayName("Un secreto vacío o nulo impide crear el hasher")
    void secretoObligatorio() {
        assertThrows(IllegalStateException.class, () -> new OtpHasher(""));
        assertThrows(IllegalStateException.class, () -> new OtpHasher(null));
    }
}
