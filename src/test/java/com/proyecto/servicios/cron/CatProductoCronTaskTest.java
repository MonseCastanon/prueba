package com.proyecto.servicios.cron;

import com.proyecto.servicios.service.CatProductoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatProductoCronTaskTest {

    @Mock
    private CatProductoService catProductoService;

    @InjectMocks
    private CatProductoCronTask cronTask;

    @Test
    @DisplayName("Ejecutar sincronización invoca servicio de sincronización exitosamente")
    void testEjecutarSincronizacionExitoso() {
        cronTask.ejecutarSincronizacionCatalogo();
        verify(catProductoService, times(1)).sincronizarCatalogoDesdeGp();
    }

    @Test
    @DisplayName("Ejecutar sincronización maneja excepciones sin propagar error")
    void testEjecutarSincronizacionManejaExcepcion() {
        doThrow(new RuntimeException("Sync error")).when(catProductoService).sincronizarCatalogoDesdeGp();

        assertDoesNotThrow(() -> cronTask.ejecutarSincronizacionCatalogo());
    }
}

