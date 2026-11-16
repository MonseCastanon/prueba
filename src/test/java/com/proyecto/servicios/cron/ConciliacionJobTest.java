package com.proyecto.servicios.cron;

import com.proyecto.servicios.entity.sf.Transaccion;
import com.proyecto.servicios.enums.EstadoTransaccion;
import com.proyecto.servicios.repositorys.sf.TransaccionRepository;
import com.proyecto.servicios.service.ConciliacionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConciliacionJobTest {

    @Mock
    private TransaccionRepository transaccionRepository;

    @Mock
    private ConciliacionService conciliacionService;

    @InjectMocks
    private ConciliacionJob conciliacionJob;

    @Test
    @DisplayName("Procesar transacciones inciertas ejecuta conciliación para transacciones elegibles")
    void testProcesarTransaccionesInciertasExitoso() {
        Transaccion tx1 = new Transaccion();
        tx1.setId(UUID.randomUUID());
        tx1.setEstado(EstadoTransaccion.INCIERTA);
        tx1.setProximoIntentoEn(OffsetDateTime.now().minusMinutes(1));

        Transaccion txFutura = new Transaccion();
        txFutura.setId(UUID.randomUUID());
        txFutura.setEstado(EstadoTransaccion.ENVIADA);
        txFutura.setProximoIntentoEn(OffsetDateTime.now().plusMinutes(5));

        when(transaccionRepository.findTop50ByEstadoInAndFechaEnvioBetweenOrderByFechaEnvioAsc(
                any(), any(), any())).thenReturn(List.of(tx1, txFutura));
        when(transaccionRepository.expirarTransaccionesMayoresA24Horas(any())).thenReturn(2);

        conciliacionJob.procesarTransaccionesInciertas();

        // Solo tx1 es elegible (txFutura tiene backoff en el futuro)
        verify(conciliacionService, times(1)).conciliarTransaccion(tx1);
        verify(conciliacionService, never()).conciliarTransaccion(txFutura);
        verify(transaccionRepository).expirarTransaccionesMayoresA24Horas(any());
    }

    @Test
    @DisplayName("Procesar transacciones maneja excepciones individuales de conciliación sin abortar")
    void testProcesarTransaccionesManejaExcepcion() {
        Transaccion tx = new Transaccion();
        tx.setId(UUID.randomUUID());
        tx.setProximoIntentoEn(null);

        when(transaccionRepository.findTop50ByEstadoInAndFechaEnvioBetweenOrderByFechaEnvioAsc(
                any(), any(), any())).thenReturn(List.of(tx));
        doThrow(new RuntimeException("Error simulado")).when(conciliacionService).conciliarTransaccion(tx);
        when(transaccionRepository.expirarTransaccionesMayoresA24Horas(any())).thenThrow(new RuntimeException("DB lock error"));

        // No debe lanzar excepción hacia arriba
        conciliacionJob.procesarTransaccionesInciertas();

        verify(conciliacionService).conciliarTransaccion(tx);
    }

    @Test
    @DisplayName("Procesar transacciones cuando no hay transacciones pendientes")
    void testProcesarTransaccionesVacio() {
        when(transaccionRepository.findTop50ByEstadoInAndFechaEnvioBetweenOrderByFechaEnvioAsc(
                any(), any(), any())).thenReturn(Collections.emptyList());

        conciliacionJob.procesarTransaccionesInciertas();

        verifyNoInteractions(conciliacionService);
        verify(transaccionRepository).expirarTransaccionesMayoresA24Horas(any());
    }
}

