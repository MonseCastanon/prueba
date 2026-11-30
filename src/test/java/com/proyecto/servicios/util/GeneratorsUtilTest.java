package com.proyecto.servicios.util;

import com.proyecto.servicios.repositorys.sf.TransaccionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GeneratorsUtilTest {

    @Mock
    private TransaccionRepository transaccionRepository;

    @InjectMocks
    private UpcGenerator upcGenerator;

    @Test
    @DisplayName("UpcGenerator genera UPC desde secuencia de base de datos")
    void testUpcDesdeSecuencia() {
        when(transaccionRepository.obtenerSiguienteValorSecuenciaUpc()).thenReturn(12345L);

        String upc = upcGenerator.generarUpc();

        assertNotNull(upc);
        assertTrue(upc.startsWith("U"));
        assertEquals(13, upc.length());
        assertEquals("U000000012345", upc);
    }

    @Test
    @DisplayName("UpcGenerator genera UPC de respaldo si la base de datos lanza excepción")
    void testUpcFallbackExcepcion() {
        when(transaccionRepository.obtenerSiguienteValorSecuenciaUpc()).thenThrow(new RuntimeException("DB down"));

        String upc = upcGenerator.generarUpc();

        assertNotNull(upc);
        assertTrue(upc.startsWith("U"));
        assertEquals(13, upc.length());
    }

    @Test
    @DisplayName("UpcGenerator genera UPC de respaldo si la base de datos retorna nulo")
    void testUpcFallbackRetornaNulo() {
        when(transaccionRepository.obtenerSiguienteValorSecuenciaUpc()).thenReturn(null);

        String upc = upcGenerator.generarUpc();

        assertNotNull(upc);
        assertTrue(upc.startsWith("U"));
        assertEquals(13, upc.length());
    }

    @Test
    @DisplayName("GeneradorCuentaUtil genera número de cuenta de 10 dígitos con prefijo")
    void testGeneradorCuentaUtil() {
        GeneradorCuentaUtil util = new GeneradorCuentaUtil();
        String num = util.generarNumeroCuenta("9080");

        assertNotNull(num);
        assertTrue(num.startsWith("9080"));
        assertEquals(10, num.length());
    }
}

