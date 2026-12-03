package com.proyecto.servicios.service;

import com.proyecto.servicios.entity.sf.Transaccion;
import com.proyecto.servicios.enums.EstadoTransaccion;
import com.proyecto.servicios.exception.DuplicateRequestException;
import com.proyecto.servicios.repositorys.sf.TransaccionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdempotenciaServiceTest {

    @Mock
    private TransaccionRepository transaccionRepository;

    @InjectMocks
    private IdempotenciaService idempotenciaService;

    private String hashOriginal;

    @BeforeEach
    void setUp() {
        hashOriginal = idempotenciaService.calcularRequestHash(
                "9080512384", 101, 5, "CONTRATO-12345", new BigDecimal("150.00"));
    }

    @Test
    @DisplayName("Cálculo de hash SHA-256 es determinista y no depende del formato de escala del BigDecimal")
    void testCalculoHashDeterminista() {
        String hash2 = idempotenciaService.calcularRequestHash(
                "9080512384", 101, 5, "CONTRATO-12345", new BigDecimal("150.0"));

        assertEquals(hashOriginal, hash2);
        assertNotNull(hashOriginal);
        assertEquals(64, hashOriginal.length());
    }

    @Test
    @DisplayName("IdDocumento existente con el mismo hash retorna la transacción previa sin error")
    void testValidarPreviaMismoHash() {
        Transaccion txMock = Transaccion.builder()
                .idDocumento("DOC-12345678")
                .requestHash(hashOriginal)
                .estado(EstadoTransaccion.EXITOSA)
                .build();

        when(transaccionRepository.findByIdDocumento("DOC-12345678")).thenReturn(Optional.of(txMock));

        Optional<Transaccion> resultado = idempotenciaService.validarYObtenerPrevia("DOC-12345678", null, hashOriginal);

        assertTrue(resultado.isPresent());
        assertEquals("DOC-12345678", resultado.get().getIdDocumento());
    }

    @Test
    @DisplayName("IdDocumento reutilizado con datos distintos (distinto hash) lanza DuplicateRequestException (HTTP 409)")
    void testValidarPreviaDistintoHash() {
        Transaccion txMock = Transaccion.builder()
                .idDocumento("DOC-12345678")
                .requestHash("hash_completamente_distinto_a_la_solicitud_actual")
                .estado(EstadoTransaccion.EXITOSA)
                .build();

        when(transaccionRepository.findByIdDocumento("DOC-12345678")).thenReturn(Optional.of(txMock));

        assertThrows(DuplicateRequestException.class, () ->
                idempotenciaService.validarYObtenerPrevia("DOC-12345678", null, hashOriginal));
    }

    @Test
    @DisplayName("IdDocumento nulo o vacío retorna Optional.empty()")
    void testValidarPreviaIdDocumentoVacio() {
        assertTrue(idempotenciaService.validarYObtenerPrevia(null, 1L, hashOriginal).isEmpty());
        assertTrue(idempotenciaService.validarYObtenerPrevia("   ", 1L, hashOriginal).isEmpty());
    }

    @Test
    @DisplayName("Validar previa con cuentaId especificado busca por cuenta e idDocumento")
    void testValidarPreviaConCuentaId() {
        Transaccion txMock = Transaccion.builder()
                .idDocumento("DOC-999")
                .requestHash(hashOriginal)
                .build();
        when(transaccionRepository.findByCuentaIdAndIdDocumento(5L, "DOC-999")).thenReturn(Optional.of(txMock));

        Optional<Transaccion> res = idempotenciaService.validarYObtenerPrevia("DOC-999", 5L, hashOriginal);
        assertTrue(res.isPresent());
    }

    @Test
    @DisplayName("Calcular hash con parámetros nulos")
    void testCalcularHashParametrosNulos() {
        String hash = idempotenciaService.calcularRequestHash(null, 1, 2, null, null);
        assertNotNull(hash);
        assertEquals(64, hash.length());
    }

    @Test
    @DisplayName("Validar previa cuando no existe en repositorio retorna Optional.empty()")
    void testValidarPreviaNoExisteEnBD() {
        when(transaccionRepository.findByIdDocumento("DOC-NUEVO")).thenReturn(Optional.empty());
        Optional<Transaccion> res = idempotenciaService.validarYObtenerPrevia("DOC-NUEVO", null, hashOriginal);
        assertTrue(res.isEmpty());
    }

    @Test
    @DisplayName("NoSuchAlgorithmException en calcularRequestHash")
    void testCalcularHashNoSuchAlgorithm() {
        try (org.mockito.MockedStatic<java.security.MessageDigest> mdMock = org.mockito.Mockito.mockStatic(java.security.MessageDigest.class)) {
            mdMock.when(() -> java.security.MessageDigest.getInstance("SHA-256"))
                    .thenThrow(new java.security.NoSuchAlgorithmException("No SHA-256"));
            assertThrows(IllegalStateException.class, () ->
                    idempotenciaService.calcularRequestHash("123", 1, 2, "REF", BigDecimal.TEN));
        }
    }
}

